package com.proofrelay.organization;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
@Service
public class MemberAdministration {
 private final JdbcTemplate jdbc;
 private final MembershipService memberships;
 private final PasswordEncoder encoder;
 public MemberAdministration(JdbcTemplate jdbc,MembershipService memberships,PasswordEncoder encoder){
 this.jdbc=jdbc;this.memberships=memberships;this.encoder=encoder;
 }
 @Transactional
 public UUID createMember(UUID org,String actor,String email,String password,String role){
 memberships.requireAnyRole(org,actor,"ADMIN");
 if(email==null||email.length()>254||!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")||password==null||password.length()<12||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72||role==null||!Set.of("SUPERVISOR","TECHNICIAN").contains(role))throw new IllegalArgumentException("Invalid member");
 UUID id=UUID.randomUUID();
 jdbc.update("insert into account(id,email,password_hash) values (?,?,?)",id,email.toLowerCase(Locale.ROOT),encoder.encode(password));
 jdbc.update("insert into membership(organization_id,account_id,role) values (?,?,?)",org,id,role);
 return id;
 }
 @Transactional
 public void removeMember(UUID org,String actor,UUID account){
 memberships.requireAnyRole(org,actor,"ADMIN");
 jdbc.queryForObject("select id from organization where id=? for update",UUID.class,org);
 memberships.requireAnyRole(org,actor,"ADMIN");
 Boolean pending=jdbc.queryForObject("select exists(select 1 from handover_record where organization_id=? and status not in ('ACCEPTED','CANCELLED') and (sender_id=? or receiver_id=?))",Boolean.class,org,account,account);
 if(Boolean.TRUE.equals(pending))throw new ResponseStatusException(HttpStatus.CONFLICT,"Complete active handovers before removing this member.");
 int removed=jdbc.update("delete from membership where organization_id=? and account_id=? and role<>'ADMIN'",org,account);
 if(removed==0)throw new IllegalArgumentException("Member cannot be removed");
 }

 /** Admin-assisted recovery: own password verification; no shared or admin accounts. */
 @Transactional
 public void resetMemberPassword(UUID org,String actor,UUID target,String currentPassword,String temporaryPassword){
  memberships.requireAnyRole(org,actor,"ADMIN");
  if(currentPassword==null || currentPassword.isEmpty() || currentPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72
     ||temporaryPassword==null ||temporaryPassword.length()<16 || temporaryPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use a temporary password of at least 16 characters and at most 72 UTF-8 bytes.");
  jdbc.queryForObject("select id from organization where id=? for update",UUID.class,org);
  memberships.requireAnyRole(org,actor,"ADMIN");
  var administrator=jdbc.query("select id,password_hash from account where email=? and enabled for update",
       (rs,n)->new Object[]{rs.getObject(1,UUID.class),rs.getString(2)},actor);
  if(administrator.size()!=1 || !encoder.matches(currentPassword,(String)administrator.getFirst()[1]))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Your current password is incorrect.");
  UUID actorId=(UUID)administrator.getFirst()[0];
  if(actorId.equals(target))throw new org.springframework.security.access.AccessDeniedException("Cannot recover your own account through member administration.");
  var targets=jdbc.query("""
       select a.password_hash from account a join membership m on m.account_id=a.id
       where a.id=? and a.enabled and m.organization_id=? and m.role<>'ADMIN'
       and (select count(*) from membership all_memberships where all_memberships.account_id=a.id)=1
       for update of a
       """,(rs,n)->rs.getString(1),target,org);
  if(targets.size()!=1)throw new org.springframework.security.access.AccessDeniedException("Member is not eligible for this recovery operation.");
  if(encoder.matches(temporaryPassword,targets.getFirst()) || encoder.matches(temporaryPassword,(String)administrator.getFirst()[1]))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose a distinct temporary password.");
  jdbc.update("update account set password_hash=?,credential_version=credential_version+1,password_change_required=true,temporary_password_expires_at=now()+interval '24 hours',recovery_code_hash=null,recovery_code_created_at=null where id=?",
      encoder.encode(temporaryPassword),target);
  jdbc.update("insert into account_recovery_event(id,organization_id,actor_id,target_id) values(?,?,?,?)",UUID.randomUUID(),org,actorId,target);
 }
 public record RecoveryEvent(String actor,String member,java.time.OffsetDateTime createdAt){}
 @Transactional(readOnly=true)
 public List<RecoveryEvent> recentRecoveries(UUID org,String actor){
  memberships.requireAnyRole(org,actor,"ADMIN");
  return jdbc.query("""
   select a.email,t.email,e.created_at from account_recovery_event e
   join account a on a.id=e.actor_id join account t on t.id=e.target_id
   where e.organization_id=? order by e.created_at desc,e.id limit 20
   """,(rs,n)->new RecoveryEvent(rs.getString(1),rs.getString(2),rs.getObject(3,java.time.OffsetDateTime.class)),org);
 }
}
