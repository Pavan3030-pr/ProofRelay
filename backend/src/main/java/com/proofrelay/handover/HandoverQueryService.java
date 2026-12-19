package com.proofrelay.handover;
import com.proofrelay.organization.MembershipService;
import java.util.*;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
@Service
public class HandoverQueryService {
 private final JdbcTemplate jdbc;
 private final MembershipService memberships;
 public HandoverQueryService(JdbcTemplate jdbc,MembershipService memberships){this.jdbc=jdbc;this.memberships=memberships;}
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
}
