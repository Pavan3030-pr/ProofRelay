package com.proofrelay.handover;

import com.proofrelay.core.Handover;
import com.proofrelay.organization.MembershipService;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class HandoverWorkflowService {
    private final JdbcTemplate jdbc;
    private final MembershipService memberships;

    public HandoverWorkflowService(JdbcTemplate jdbc, MembershipService memberships) {
        this.jdbc = jdbc;
        this.memberships = memberships;
    }

    public record Evidence(UUID id, String filename, String digest, int bytes, OffsetDateTime uploadedAt) {}
    public record Requirement(UUID id, String description, Evidence evidence) {}
    public record Event(long sequence, String actor, String action, String detail, OffsetDateTime at, UUID evidenceId) {}
    public record Detail(UUID id, String title, String sender, String receiver, String status, String owner,
                         long version, OffsetDateTime updatedAt, OffsetDateTime acceptanceTarget, String deadlineState, String site, String workContext, String standardName, UUID standardId, List<Requirement> requirements, List<Event> events) {}
    public record Download(String filename, byte[] content, String digest) {}
    private record Row(UUID id, String title, UUID senderId, UUID receiverId, String sender, String receiver,
                       Handover.Status status, long version, OffsetDateTime updatedAt, OffsetDateTime acceptanceTarget, String site, String workContext, String standardName, UUID standardId) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Detail detail(UUID org, UUID id, String actor) {
        String role = memberships.requireRole(org, actor);
        return detail(load(org, id, actor, role, false));
    }

    @Transactional
    public Detail attach(UUID org, UUID id, UUID requirement, String actor, long version, String filename, byte[] content) {
        Row row = locked(org, id, actor, version);
        List<Requirement> requirements = requirements(id);
        Requirement target = requirements.stream().filter(r -> r.id().equals(requirement)).findFirst()
                .orElseThrow(() -> problem(HttpStatus.NOT_FOUND, "Evidence requirement not found."));
        if (content == null || content.length == 0 || content.length > 1048576)
            throw problem(HttpStatus.BAD_REQUEST, "Choose a non-empty file no larger than 1 MiB.");
        filename = safeName(filename);
        String digest = digest(content);
        Handover next = transition(() -> domain(row, requirements).attach(actor, requirement.toString(), digest));
        Long uploads = jdbc.queryForObject("select count(*) from handover_evidence where handover_id=?", Long.class, id);
        if (uploads != null && uploads >= 60) throw problem(HttpStatus.CONFLICT, "Evidence revision limit reached (60 per handover).");
        Long storage = jdbc.queryForObject("select coalesce(sum(octet_length(e.content)),0) from handover_evidence e join handover_record h on h.id=e.handover_id where h.organization_id=?",Long.class,org);
        if (storage != null && storage + content.length > 104857600L) throw problem(HttpStatus.CONFLICT,"Organization evidence storage limit reached (100 MiB).");
        UUID evidence = UUID.randomUUID();
        jdbc.update("insert into handover_evidence(id,handover_id,requirement_id,filename,content,digest,uploader_id) values(?,?,?,?,?,?,?)",
                evidence, id, requirement, filename, content, digest, row.senderId());
        jdbc.update("update handover_requirement set evidence_id=?,evidence_digest=? where handover_id=? and id=?", evidence,digest,id,requirement);
        update(row, next, row.senderId(), "EVIDENCE_ATTACHED", target.description() + " — " + filename + " — SHA-256 " + digest, evidence);
        return detail(load(org,id,actor,memberships.requireRole(org,actor),false));
    }

    @Transactional
    public Detail act(UUID org, UUID id, String actor, long version, String action, String reason) {
        Row row = locked(org, id, actor, version);
        Handover current = domain(row, requirements(id));
        Handover next;
        UUID actorId;
        String event, description = "";
        switch (action == null ? "" : action) {
            case "offer" -> {
                next = transition(() -> current.offer(actor));
                memberships.requireRole(org, row.receiver());
                actorId = row.senderId(); event = "OFFERED";
            }
            case "accept" -> {
                next = transition(() -> current.accept(actor));
                actorId = row.receiverId(); event = "ACCEPTED";
            }
            case "return" -> {
                if (reason == null || reason.isBlank() || reason.trim().length() > 500)
                    throw problem(HttpStatus.BAD_REQUEST, "Provide a correction reason (1–500 characters).");
                next = transition(() -> current.returnForChanges(actor));
                actorId = row.receiverId(); event = "RETURNED"; description = reason.trim();
                // Preserve immutable revision bytes and history; require fresh proof before re-offering.
                jdbc.update("update handover_requirement set evidence_id=null,evidence_digest=null where handover_id=?", id);
            }
            case "cancel" -> {
                if (reason == null || reason.isBlank() || reason.trim().length()>500)
                    throw problem(HttpStatus.BAD_REQUEST,"Provide a cancellation reason (1–500 characters).");
                next=transition(() -> current.cancel(actor));
                actorId=row.senderId();event="CANCELLED";description=reason.trim();
            }
            default -> throw problem(HttpStatus.BAD_REQUEST, "Unknown handover action.");
        }
        update(row,next,actorId,event,description,null);
        return detail(load(org,id,actor,memberships.requireRole(org,actor),false));
    }

    /** A human-readable acceptance record built from a consistent authorized database snapshot. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public String receipt(UUID org, UUID id, String actor) {
        Detail record = detail(load(org,id,actor,memberships.requireRole(org,actor),false));
        if (!record.status().equals("ACCEPTED"))
            throw problem(HttpStatus.CONFLICT,"An acceptance receipt is available after the receiver accepts.");
        Event acceptance = record.events().stream().filter(e -> e.action().equals("ACCEPTED"))
                .findFirst().orElseThrow(() -> problem(HttpStatus.CONFLICT,"Acceptance event not found."));
        StringBuilder out = new StringBuilder("PROOFRELAY | ACCEPTANCE RECEIPT\n");
        out.append("Record ID: ").append(record.id()).append("\nRevision: ").append(record.version())
                .append("\nTitle: ").append(oneLine(record.title()))
                .append("\nStatus: ACCEPTED\nPrevious owner: ").append(oneLine(record.sender()))
                .append("\nCurrent owner: ").append(oneLine(record.owner()))
                .append("\nAccepted by: ").append(oneLine(acceptance.actor()))
                .append("\nAccepted at: ").append(acceptance.at());
        if(record.acceptanceTarget()!=null)out.append("\nAcceptance target: ").append(record.acceptanceTarget()).append("\nTarget outcome: ").append(record.deadlineState());
        if(!record.site().isBlank())out.append("\nSite or asset: ").append(oneLine(record.site()));
        if(!record.workContext().isBlank())out.append("\nWork context: ").append(oneLine(record.workContext()));
        if(record.standardId()!=null)out.append("\nEvidence standard: ").append(oneLine(record.standardName())).append(" (").append(record.standardId()).append(")");
        out.append("\n\nACCEPTED EVIDENCE\n");
        int number=0;
        for (Requirement requirement : record.requirements()) {
            Evidence evidence=requirement.evidence();
            if(evidence==null) throw problem(HttpStatus.CONFLICT,"Accepted evidence is missing.");
            out.append(++number).append(". ").append(oneLine(requirement.description())).append("\n   ")
                    .append(oneLine(evidence.filename())).append(" | ").append(evidence.bytes()).append(" bytes\n   SHA-256: ")
                    .append(evidence.digest()).append("\n   Evidence ID: ").append(evidence.id()).append("\n");
        }
        out.append("\nRECORDED DECISIONS AND REVISIONS (oldest first)\n");
        record.events().stream().sorted(Comparator.comparingLong(Event::sequence)).forEach(e -> {
            out.append(e.sequence()).append(" | ").append(e.at()).append(" | ").append(e.action())
                    .append(" | ").append(oneLine(e.actor()));
            if(!e.detail().isBlank())out.append(" | ").append(oneLine(e.detail()));
            if(e.evidenceId()!=null)out.append(" | evidence ").append(e.evidenceId());
            out.append("\n");
        });
        return out.append("\nThis record reflects the application audit trail. SHA-256 identifies stored bytes, not factual accuracy. This is not a digitally signed certificate.\n").toString();
    }

    private static String oneLine(String text) {
        return text.replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]", " ");
    }

    @Transactional(readOnly = true)
    public Download download(UUID org, UUID id, UUID evidence, String actor) {
        load(org,id,actor,memberships.requireRole(org,actor),false);
        Download data = jdbc.query("select filename,content,digest from handover_evidence where handover_id=? and id=?",
            (rs,n)->new Download(rs.getString(1),rs.getBytes(2),rs.getString(3)), id,evidence)
            .stream().findFirst().orElseThrow(() -> problem(HttpStatus.NOT_FOUND,"Evidence not found."));
        if (!digest(data.content()).equals(data.digest())) throw problem(HttpStatus.CONFLICT,"Evidence integrity verification failed.");
        return data;
    }

    private Row locked(UUID org, UUID id, String actor, long version) {
        memberships.requireRole(org,actor);
        // Serialize with draft creation and removals so a pending transfer cannot lose a participant.
        jdbc.queryForObject("select id from organization where id=? for update", UUID.class,org);
        Row row = load(org,id,actor,memberships.requireRole(org,actor),true);
        if (row.version() != version) throw problem(HttpStatus.CONFLICT,"This handover changed. Refresh before trying again.");
        return row;
    }

    private Row load(UUID org, UUID id, String actor, String role, boolean lock) {
        String sql = """
            select h.id,h.title,h.sender_id,h.receiver_id,s.email,r.email,h.status,h.version,h.updated_at,h.acceptance_target,h.site,h.work_context,coalesce(t.name,''),h.template_id
            from handover_record h join account s on s.id=h.sender_id join account r on r.id=h.receiver_id
            left join handover_template t on t.id=h.template_id and t.organization_id=h.organization_id
            where h.organization_id=? and h.id=? and (?='ADMIN' or s.email=? or r.email=?)
            """ + (lock ? " for update of h" : "");
        return jdbc.query(sql,(rs,n)->new Row(rs.getObject(1,UUID.class),rs.getString(2),rs.getObject(3,UUID.class),
                rs.getObject(4,UUID.class),rs.getString(5),rs.getString(6),Handover.Status.valueOf(rs.getString(7)),
                rs.getLong(8),rs.getObject(9,OffsetDateTime.class),rs.getObject(10,OffsetDateTime.class),rs.getString(11),rs.getString(12),rs.getString(13),rs.getObject(14,UUID.class)),org,id,role,actor,actor)
            .stream().findFirst().orElseThrow(() -> problem(HttpStatus.NOT_FOUND,"Handover not found."));
    }

    private List<Requirement> requirements(UUID id) {
        return jdbc.query("""
            select q.id,q.description,e.id,e.filename,e.digest,octet_length(e.content),e.created_at
            from handover_requirement q left join handover_evidence e on e.id=q.evidence_id
            where q.handover_id=? order by q.position
            """,(rs,n)->new Requirement(rs.getObject(1,UUID.class),rs.getString(2),
                rs.getObject(3)==null?null:new Evidence(rs.getObject(3,UUID.class),rs.getString(4),rs.getString(5),
                    rs.getInt(6),rs.getObject(7,OffsetDateTime.class))),id);
    }

    private Detail detail(Row row) {
        List<Requirement> requirements = requirements(row.id());
        List<Event> events = jdbc.query("""
            select e.seq,a.email,e.action,e.detail,e.created_at,e.evidence_id from handover_event e
            join account a on a.id=e.actor_id where e.handover_id=? order by e.seq desc
            """,(rs,n)->new Event(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getObject(5,OffsetDateTime.class),rs.getObject(6,UUID.class)),row.id());
        return new Detail(row.id(),row.title(),row.sender(),row.receiver(),row.status().name(),
                row.status()==Handover.Status.ACCEPTED?row.receiver():row.sender(),row.version(),row.updatedAt(),row.acceptanceTarget(),deadlineState(row),row.site(),row.workContext(),row.standardName(),row.standardId(),requirements,events);
    }

    private static String deadlineState(Row row) {
        var target=row.acceptanceTarget();
        if(target==null)return "NONE";
        if(row.status()==Handover.Status.CANCELLED)return "CANCELLED";
        if(row.status()==Handover.Status.ACCEPTED)return row.updatedAt().isAfter(target)?"MISSED":"MET";
        var now=OffsetDateTime.now();
        return target.isBefore(now)?"OVERDUE":target.isAfter(now.plusHours(24))?"ON_TRACK":"DUE_SOON";
    }

    private Handover domain(Row row, List<Requirement> requirements) {
        var specs = requirements.stream().map(r->new Handover.Requirement(r.id().toString(),r.description())).toList();
        Map<String,String> evidence = new HashMap<>();
        requirements.forEach(r->{if(r.evidence()!=null)evidence.put(r.id().toString(),r.evidence().digest());});
        return new Handover(row.sender(),row.receiver(),specs,evidence,row.status());
    }

    private Handover transition(java.util.function.Supplier<Handover> operation) {
        try { return operation.get(); }
        catch (SecurityException ex) { throw new AccessDeniedException("Only the designated participant may perform this action."); }
        catch (IllegalStateException ex) { throw problem(HttpStatus.CONFLICT,ex.getMessage()); }
    }

    private void update(Row row, Handover next, UUID actor, String action, String detail, UUID evidence) {
        jdbc.update("update handover_record set status=?,version=version+1,updated_at=now() where id=?",next.status().name(),row.id());
        jdbc.update("insert into handover_event(handover_id,actor_id,action,detail,evidence_id) values(?,?,?,?,?)",row.id(),actor,action,detail,evidence);
    }

    private static String safeName(String filename) {
        if (filename == null) throw problem(HttpStatus.BAD_REQUEST,"Filename is required.");
        String name = filename.replace('\\','/'); name=name.substring(name.lastIndexOf('/')+1).replaceAll("[^a-zA-Z0-9._ -]","_").trim();
        if (name.isBlank() || name.equals(".") || name.equals("..") || name.length()>160)
            throw problem(HttpStatus.BAD_REQUEST,"Filename is invalid or too long.");
        // Only download as opaque bytes; no inline preview or execution.
        if (!name.toLowerCase(Locale.ROOT).matches(".*\\.(pdf|png|jpg|jpeg|txt|csv)$"))
            throw problem(HttpStatus.BAD_REQUEST,"Supported files: PDF, PNG, JPG, TXT or CSV.");
        return name;
    }
    private static String digest(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch(java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 unavailable",ex); }
    }
    private static ResponseStatusException problem(HttpStatus status, String message) {
        return new ResponseStatusException(status,message);
    }
}
