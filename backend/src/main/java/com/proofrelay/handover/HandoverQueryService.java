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
 @org.springframework.transaction.annotation.Transactional
 public UUID create(UUID org,String actor,String title,String receiver,List<String> requirements){
 memberships.requireRole(org,actor);
 jdbc.queryForObject("select id from organization where id=? for update",UUID.class,org);
 memberships.requireRole(org,actor);
 if(title==null||title.isBlank()||title.length()>160||receiver==null||receiver.length()>254||requirements==null||requirements.isEmpty()||requirements.size()>20||requirements.stream().anyMatch(r->r==null||r.isBlank()||r.length()>300))throw new IllegalArgumentException("Invalid handover draft");
 if(requirements.stream().map(r->r.strip().toLowerCase(Locale.ROOT)).distinct().count()!=requirements.size())throw new IllegalArgumentException("Evidence requirements must be distinct");
 UUID sender=participant(org,actor),recipient=participant(org,receiver.trim().toLowerCase(Locale.ROOT));
 if(sender.equals(recipient))throw new IllegalArgumentException("Choose a different receiver");
 UUID id=UUID.randomUUID();
 jdbc.update("insert into handover_record(id,organization_id,title,sender_id,receiver_id) values(?,?,?,?,?)",id,org,title.trim(),sender,recipient);
 for(int i=0;i<requirements.size();i++)jdbc.update("insert into handover_requirement(handover_id,id,description,position) values(?,?,?,?)",id,UUID.randomUUID(),requirements.get(i).trim(),i);
 jdbc.update("insert into handover_event(handover_id,actor_id,action) values(?,?,?)",id,sender,"CREATED");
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
}
