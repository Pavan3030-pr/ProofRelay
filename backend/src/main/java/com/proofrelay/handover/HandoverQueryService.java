package com.proofrelay.handover;
import com.proofrelay.organization.MembershipService;
import java.util.*;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
@Service
public class HandoverQueryService {
 private final JdbcTemplate jdbc;
 private final MembershipService memberships;
 private final HandoverStandards standards;
 public HandoverQueryService(JdbcTemplate jdbc,MembershipService memberships,HandoverStandards standards){this.jdbc=jdbc;this.memberships=memberships;this.standards=standards;}
 @Transactional
 public UUID create(UUID org,String actor,String title,String receiver,List<String> requirements){
 return create(org,actor,title,receiver,requirements,null);
 }
 @Transactional
 public UUID create(UUID org,String actor,String title,String receiver,List<String> requirements,OffsetDateTime acceptanceTarget){
 return create(org,actor,title,receiver,requirements,acceptanceTarget,null,null,null);
 }
 @Transactional
 public UUID create(UUID org,String actor,String title,String receiver,List<String> requirements,OffsetDateTime acceptanceTarget,UUID standardId,String site,String context){
 if(acceptanceTarget!=null && !acceptanceTarget.isAfter(OffsetDateTime.now()))throw new IllegalArgumentException("Acceptance target must be in the future");
 memberships.requireRole(org,actor);
 jdbc.queryForObject("select id from organization where id=? for update",UUID.class,org);
 memberships.requireRole(org,actor);
 if(title==null||title.isBlank()||title.length()>160||receiver==null||receiver.length()>254||requirements==null||requirements.size()>20
    ||(site!=null&&site.length()>160)||(context!=null&&context.length()>1200))throw new IllegalArgumentException("Invalid handover draft");
 HandoverStandards.Standard standard=standardId==null?null:standards.active(org,actor,standardId);
 var combined=new ArrayList<String>();
 if(standard!=null)combined.addAll(standard.requirements());
 combined.addAll(requirements);
 List<String> normalized=HandoverStandards.validate(combined);
 UUID sender=participant(org,actor),recipient=participant(org,receiver.trim().toLowerCase(Locale.ROOT));
 if(sender.equals(recipient))throw new IllegalArgumentException("Choose a different receiver");
 UUID id=UUID.randomUUID();
 jdbc.update("insert into handover_record(id,organization_id,title,sender_id,receiver_id,acceptance_target,template_id,site,work_context) values(?,?,?,?,?,?,?,?,?)",id,org,title.trim(),sender,recipient,acceptanceTarget,standardId,site==null?"":site.strip(),context==null?"":context.strip());
 for(int i=0;i<normalized.size();i++)jdbc.update("insert into handover_requirement(handover_id,id,description,position) values(?,?,?,?)",id,UUID.randomUUID(),normalized.get(i),i);
 jdbc.update("insert into handover_event(handover_id,actor_id,action,detail) values(?,?,?,?)",id,sender,"CREATED",standard==null?"":"Evidence standard: "+standard.name()+" ("+standard.id()+")");
 return id;
 }
 private UUID participant(UUID org,String email){
 return jdbc.query("select a.id from account a join membership m on m.account_id=a.id where m.organization_id=? and a.email=? and a.enabled",(rs,n)->rs.getObject(1,UUID.class),org,email).stream().findFirst().orElseThrow(()->new IllegalArgumentException("Participant must be an active organization member"));
 }
 public record Summary(UUID id,String title,String sender,String receiver,String status,String owner,OffsetDateTime createdAt,long required,long attached){}
 public List<Summary> list(UUID org,String actor){
 String role=memberships.requireRole(org,actor);
 return jdbc.query("""
 select h.id,h.title,s.email,r.email,h.status,case when h.status='ACCEPTED' then r.email else s.email end,h.created_at,
 (select count(*) from handover_requirement q where q.handover_id=h.id),
 (select count(*) from handover_requirement q where q.handover_id=h.id and q.evidence_digest is not null)
 from handover_record h join account s on s.id=h.sender_id join account r on r.id=h.receiver_id
 where h.organization_id=? and (?='ADMIN' or s.email=? or r.email=?)
 order by h.created_at desc,h.id limit 100
 """,(rs,n)->new Summary(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getObject(7,OffsetDateTime.class),rs.getLong(8),rs.getLong(9)),org,role,actor,actor);
 }

 public record QueueCounts(long all,long action,long waiting,long closed,long overdue){}
 public record RegisterRow(UUID id,String title,String sender,String receiver,String status,String owner,OffsetDateTime updatedAt,long required,long attached,String queue,OffsetDateTime acceptanceTarget,String deadlineState,String site,String standardName){}
 public record RegisterPage(List<RegisterRow> records,QueueCounts counts,long totalMatches,int page,int size){}
 private static final String REGISTER_SCOPE="""
 with scoped as (
  select h.id,h.title,s.email as sender,r.email as receiver,h.status,
   case when h.status='ACCEPTED' then r.email else s.email end as owner,h.updated_at,h.acceptance_target,h.site,coalesce(t.name,'') as standard_name,
   case when h.acceptance_target is null then 'NONE'
        when h.status='CANCELLED' then 'CANCELLED'
        when h.status='ACCEPTED' then case when h.updated_at<=h.acceptance_target then 'MET' else 'MISSED' end
        when h.acceptance_target<now() then 'OVERDUE'
        when h.acceptance_target<=now()+interval '24 hours' then 'DUE_SOON'
        else 'ON_TRACK' end as deadline_state,
   case when h.status in ('ACCEPTED','CANCELLED') then 'closed'
        when (s.email=? and h.status in ('DRAFT','RETURNED')) or (r.email=? and h.status='OFFERED') then 'action'
        else 'waiting' end as work_queue
  from handover_record h join account s on s.id=h.sender_id join account r on r.id=h.receiver_id
  left join handover_template t on t.id=h.template_id and t.organization_id=h.organization_id
  where h.organization_id=? and (?='ADMIN' or s.email=? or r.email=?)
 )
 """;
 private static final String REGISTER_FILTER="""
 (?='all' or work_queue=?) and (?='ALL' or status=?) and (?='ALL' or deadline_state=?)
 and (?='' or strpos(lower(title),lower(?))>0 or strpos(lower(sender),lower(?))>0 or strpos(lower(receiver),lower(?))>0 or strpos(lower(site),lower(?))>0 or strpos(lower(standard_name),lower(?))>0)
 """;
 @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
 public RegisterPage register(UUID org,String actor,String queue,String status,String search,int page,int size){
   return register(org,actor,queue,status,search,page,size,"ALL");
 }
 @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
 public RegisterPage register(UUID org,String actor,String queue,String status,String search,int page,int size,String deadline){
  if(page<0||size<1||size>50)throw new IllegalArgumentException("Invalid register query");
  Object[] params=registerParams(org,actor,queue,status,search,deadline);
  long[] stats=jdbc.queryForObject(REGISTER_SCOPE+"""
   select count(*),count(*) filter(where work_queue='action'),count(*) filter(where work_queue='waiting'),
   count(*) filter(where work_queue='closed'),count(*) filter(where deadline_state='OVERDUE'),count(*) filter(where
   """+REGISTER_FILTER+") from scoped",(rs,n)->new long[]{rs.getLong(1),rs.getLong(2),rs.getLong(3),rs.getLong(4),rs.getLong(5),rs.getLong(6)},params);
  QueueCounts counts=new QueueCounts(stats[0],stats[1],stats[2],stats[3],stats[4]);
  long total=stats[5];int actualPage=(int)Math.min(page,Math.max(0,(total-1)/size));
  return new RegisterPage(registerRows(params,size,(long)actualPage*size),counts,total,actualPage,size);
 }
 private Object[] registerParams(UUID org,String actor,String queue,String status,String search,String deadline){
  String role=memberships.requireRole(org,actor);
  if(!Set.of("all","action","waiting","closed").contains(queue)
    ||!Set.of("ALL","DRAFT","OFFERED","RETURNED","ACCEPTED","CANCELLED").contains(status)
    ||!Set.of("ALL","OVERDUE","DUE_SOON","ON_TRACK","NONE","MET","MISSED","CANCELLED").contains(deadline)
    ||search==null||search.length()>160)throw new IllegalArgumentException("Invalid register query");
  search=search.strip();
  return new Object[]{actor,actor,org,role,actor,actor,queue,queue,status,status,deadline,deadline,search,search,search,search,search,search};
 }
 private List<RegisterRow> registerRows(Object[] params,int limit,long offset){
  var args=new ArrayList<Object>(Arrays.asList(params));args.add(limit);args.add(offset);
  return jdbc.query(REGISTER_SCOPE+"""
   , paged as (select * from scoped where
   """+REGISTER_FILTER+"""
   order by updated_at desc,id limit ? offset ?)
   select p.id,p.title,p.sender,p.receiver,p.status,p.owner,p.updated_at,
        (select count(*) from handover_requirement q where q.handover_id=p.id),
        (select count(*) from handover_requirement q where q.handover_id=p.id and q.evidence_id is not null),
        p.work_queue,p.acceptance_target,p.deadline_state,p.site,p.standard_name
   from paged p order by p.updated_at desc,p.id
   """,(rs,n)->new RegisterRow(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getString(4),
          rs.getString(5),rs.getString(6),rs.getObject(7,OffsetDateTime.class),rs.getLong(8),rs.getLong(9),rs.getString(10),rs.getObject(11,OffsetDateTime.class),rs.getString(12),rs.getString(13),rs.getString(14)),args.toArray());
 }
 /** Export the entire filtered, authorized result set, never merely the visible page. */
 @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
 public String exportRegister(UUID org,String actor,String queue,String status,String search,String deadline){
  List<RegisterRow> rows=registerRows(registerParams(org,actor,queue,status,search,deadline),5001,0);
  if(rows.size()>5000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"More than 5,000 matches. Narrow the filters before exporting.");
  StringBuilder csv=new StringBuilder("Record ID,Title,Sender,Receiver,Status,Current owner,Updated at,Required evidence,Attached evidence,Queue,Acceptance target,Deadline state,Site or asset,Evidence standard\r\n");
  for(RegisterRow row:rows){
   Object[] values={row.id(),row.title(),row.sender(),row.receiver(),row.status(),row.owner(),row.updatedAt(),row.required(),row.attached(),row.queue(),row.acceptanceTarget(),row.deadlineState(),row.site(),row.standardName()};
   for(int i=0;i<values.length;i++){if(i>0)csv.append(',');csv.append(csvCell(values[i]));}
   csv.append("\r\n");
  }
  return csv.toString();
 }
 static String csvCell(Object value){
  String cell=value==null?"":value.toString().replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]"," ");
  // Quoting alone does not neutralize spreadsheet formulas.
  String significant=cell.stripLeading().replaceFirst("^[\\p{Z}\\p{Cf}\\s]*","");
  if(!significant.isEmpty() && "=+-@".indexOf(significant.charAt(0))>=0)cell="'"+cell;
  return "\""+cell.replace("\"","\"\"")+"\"";
 }
}
