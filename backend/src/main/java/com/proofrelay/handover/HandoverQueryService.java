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

 public record QueueCounts(long all,long action,long waiting,long closed){}
 public record RegisterRow(UUID id,String title,String sender,String receiver,String status,String owner,OffsetDateTime updatedAt,long required,long attached,String queue){}
 public record RegisterPage(List<RegisterRow> records,QueueCounts counts,long totalMatches,int page,int size){}
 private static final String REGISTER_SCOPE="""
 with scoped as (
  select h.id,h.title,s.email as sender,r.email as receiver,h.status,
   case when h.status='ACCEPTED' then r.email else s.email end as owner,h.updated_at,
   case when h.status in ('ACCEPTED','CANCELLED') then 'closed'
        when (s.email=? and h.status in ('DRAFT','RETURNED')) or (r.email=? and h.status='OFFERED') then 'action'
        else 'waiting' end as work_queue
  from handover_record h join account s on s.id=h.sender_id join account r on r.id=h.receiver_id
  where h.organization_id=? and (?='ADMIN' or s.email=? or r.email=?)
 )
 """;
 private static final String REGISTER_FILTER="""
 (?='all' or work_queue=?) and (?='ALL' or status=?)
 and (?='' or strpos(lower(title),lower(?))>0 or strpos(lower(sender),lower(?))>0 or strpos(lower(receiver),lower(?))>0)
 """;
 @org.springframework.transaction.annotation.Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
 public RegisterPage register(UUID org,String actor,String queue,String status,String search,int page,int size){
  String role=memberships.requireRole(org,actor);
  if(!Set.of("all","action","waiting","closed").contains(queue)
    ||!Set.of("ALL","DRAFT","OFFERED","RETURNED","ACCEPTED","CANCELLED").contains(status)
    ||search==null||search.length()>160||page<0||size<1||size>50)throw new IllegalArgumentException("Invalid register query");
  search=search.strip();
  Object[] params={actor,actor,org,role,actor,actor,queue,queue,status,status,search,search,search,search};
  long[] stats=jdbc.queryForObject(REGISTER_SCOPE+"""
   select count(*),count(*) filter(where work_queue='action'),count(*) filter(where work_queue='waiting'),
   count(*) filter(where work_queue='closed'),count(*) filter(where
   """+REGISTER_FILTER+") from scoped",(rs,n)->new long[]{rs.getLong(1),rs.getLong(2),rs.getLong(3),rs.getLong(4),rs.getLong(5)},params);
  QueueCounts counts=new QueueCounts(stats[0],stats[1],stats[2],stats[3]);
  long total=stats[4];int actualPage=(int)Math.min(page,Math.max(0,(total-1)/size));
  var args=new ArrayList<Object>(Arrays.asList(params));args.add(size);args.add((long)actualPage*size);
  List<RegisterRow> rows=jdbc.query(REGISTER_SCOPE+"""
   , paged as (select * from scoped where
   """+REGISTER_FILTER+"""
   order by updated_at desc,id limit ? offset ?)
   select p.id,p.title,p.sender,p.receiver,p.status,p.owner,p.updated_at,
        (select count(*) from handover_requirement q where q.handover_id=p.id),
        (select count(*) from handover_requirement q where q.handover_id=p.id and q.evidence_id is not null),
        p.work_queue
   from paged p order by p.updated_at desc,p.id
   """,(rs,n)->new RegisterRow(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getString(4),
          rs.getString(5),rs.getString(6),rs.getObject(7,OffsetDateTime.class),rs.getLong(8),rs.getLong(9),rs.getString(10)),args.toArray());
  return new RegisterPage(rows,counts,total,actualPage,size);
 }
}
