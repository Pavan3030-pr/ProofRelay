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
}
