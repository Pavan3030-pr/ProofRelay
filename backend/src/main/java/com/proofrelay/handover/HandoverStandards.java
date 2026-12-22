package com.proofrelay.handover;

import com.proofrelay.organization.MembershipService;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Tenant-owned immutable evidence standards; archive rather than editing historical policy. */
@Service
public class HandoverStandards {
    private final JdbcTemplate jdbc;
    private final MembershipService memberships;

    public HandoverStandards(JdbcTemplate jdbc,MembershipService memberships) {
        this.jdbc=jdbc;this.memberships=memberships;
    }

    public record Standard(UUID id,String name,String description,List<String> requirements,OffsetDateTime createdAt,OffsetDateTime archivedAt) {}

    private static final String SELECT="""
        select t.id,t.name,t.description,
          array(select r.description from handover_template_requirement r where r.template_id=t.id order by r.position),
          t.created_at,t.archived_at
        from handover_template t where t.organization_id=?
        """;

    private Standard read(ResultSet rs,int row) throws SQLException {
        var array=rs.getArray(4);
        try {
            return new Standard(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),
                List.of((String[])array.getArray()),rs.getObject(5,OffsetDateTime.class),rs.getObject(6,OffsetDateTime.class));
        } finally {array.free();}
    }

    @Transactional(readOnly=true)
    public List<Standard> list(UUID org,String actor,boolean includeArchived) {
        if(includeArchived)memberships.requireAnyRole(org,actor,"ADMIN");
        else memberships.requireRole(org,actor);
        return jdbc.query(SELECT+(includeArchived?"":" and t.archived_at is null")+" order by t.archived_at nulls first,lower(t.name),t.id",this::read,org);
    }

    /** The draft service calls this under the organization lock, so archival cannot race creation. */
    Standard active(UUID org,String actor,UUID id) {
        memberships.requireRole(org,actor);
        return jdbc.query(SELECT+" and t.id=? and t.archived_at is null",this::read,org,id).stream().findFirst()
            .orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"This evidence standard is unavailable or archived. Choose an active standard."));
    }

    @Transactional
    public Standard create(UUID org,String actor,String name,String description,List<String> requirements) {
        lockAdmin(org,actor);
        if(name==null||name.isBlank()||name.length()>100||description==null||description.length()>500)
            throw new IllegalArgumentException("Invalid evidence standard");
        List<String> normalized=validate(requirements);
        Long count=jdbc.queryForObject("select count(*) from handover_template where organization_id=?",Long.class,org);
        if(count!=null&&count>=200)throw new ResponseStatusException(HttpStatus.CONFLICT,"The organization standard limit (200 including archived) has been reached.");
        UUID id=UUID.randomUUID(),createdBy=account(actor);
        jdbc.update("insert into handover_template(id,organization_id,name,description,created_by) values(?,?,?,?,?)",id,org,name.strip(),description.strip(),createdBy);
        for(int i=0;i<normalized.size();i++)jdbc.update("insert into handover_template_requirement(template_id,position,description) values(?,?,?)",id,i,normalized.get(i));
        return active(org,actor,id);
    }

    @Transactional
    public void archive(UUID org,String actor,UUID id) {
        lockAdmin(org,actor);
        int changed=jdbc.update("update handover_template set archived_at=now(),archived_by=? where organization_id=? and id=? and archived_at is null",account(actor),org,id);
        if(changed!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Active evidence standard not found.");
    }

    private void lockAdmin(UUID org,String actor) {
        memberships.requireAnyRole(org,actor,"ADMIN");
        jdbc.queryForObject("select id from organization where id=? for update",UUID.class,org);
        memberships.requireAnyRole(org,actor,"ADMIN");
    }
    private UUID account(String actor) {
        return jdbc.queryForObject("select id from account where email=?",UUID.class,actor);
    }

    static List<String> validate(List<String> requirements) {
        if(requirements==null||requirements.isEmpty()||requirements.size()>20||requirements.stream().anyMatch(r->r==null||r.isBlank()||r.length()>300))
            throw new IllegalArgumentException("Invalid evidence requirements");
        List<String> normalized=requirements.stream().map(String::strip).toList();
        if(normalized.stream().map(s->s.toLowerCase(Locale.ROOT)).distinct().count()!=normalized.size())
            throw new IllegalArgumentException("Evidence requirements must be distinct");
        return normalized;
    }
}
