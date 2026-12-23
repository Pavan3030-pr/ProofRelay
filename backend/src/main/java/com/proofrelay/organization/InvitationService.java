package com.proofrelay.organization;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvitationService {
 public record Invitation(UUID id,String email,String role,OffsetDateTime expiresAt){}
 public record Issued(Invitation invitation,String code){}
 private record Target(UUID id,UUID organization,String email,String role){}
 private final JdbcTemplate jdbc;
 private final MembershipService memberships;
 private final PasswordEncoder encoder;
 private final SecureRandom random=new SecureRandom();
 public InvitationService(JdbcTemplate jdbc,MembershipService memberships,PasswordEncoder encoder){this.jdbc=jdbc;this.memberships=memberships;this.encoder=encoder;}
 @Transactional
 public Issued issue(UUID organization,String actor,String suppliedEmail,String role){
  memberships.requireAnyRole(organization,actor,"ADMIN");
  String email=normalize(suppliedEmail);
  if(email==null||role==null||!Set.of("TECHNICIAN","SUPERVISOR").contains(role))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter a valid email and member role.");
  // Serialize issuance, replacement and acceptance within the tenant.
  jdbc.queryForObject("select id from organization where id=? for update",UUID.class,organization);
  memberships.requireAnyRole(organization,actor,"ADMIN");
  if(Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from account where email=?)",Boolean.class,email)))throw unavailable();
  jdbc.update("delete from workspace_invitation where organization_id=? and (expires_at<=now() or email=?)",organization,email);
  if(jdbc.queryForObject("select count(*) from workspace_invitation where organization_id=?",Integer.class,organization)>=25)
   throw new ResponseStatusException(HttpStatus.CONFLICT,"Revoke an existing invitation before creating another. Up to 25 invitations may be active.");
  UUID id=UUID.randomUUID();
  byte[] bytes=new byte[32];random.nextBytes(bytes);
  String code=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  jdbc.update("insert into workspace_invitation(id,organization_id,email,role,code_hash,expires_at) values(?,?,?,?,?,now()+interval '48 hours')",id,organization,email,role,digest(code));
  var invitation=jdbc.queryForObject("select id,email,role,expires_at from workspace_invitation where id=?", (rs,n)->new Invitation(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getObject(4,OffsetDateTime.class)),id);
  return new Issued(invitation,code);
 }
 @Transactional(readOnly=true)
 public List<Invitation> list(UUID organization,String actor){
  memberships.requireAnyRole(organization,actor,"ADMIN");
  return jdbc.query("select id,email,role,expires_at from workspace_invitation where organization_id=? and expires_at>now() order by created_at desc,id",
   (rs,n)->new Invitation(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getObject(4,OffsetDateTime.class)),organization);
 }
 @Transactional
 public void revoke(UUID organization,String actor,UUID id){
  memberships.requireAnyRole(organization,actor,"ADMIN");
  jdbc.queryForObject("select id from organization where id=? for update",UUID.class,organization);
  memberships.requireAnyRole(organization,actor,"ADMIN");
  if(jdbc.update("delete from workspace_invitation where organization_id=? and id=?",organization,id)==0)
   throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Invitation is no longer available.");
 }
 @Transactional
 public void accept(String suppliedEmail,String code,String password,String confirmation){
  String email=normalize(suppliedEmail);
  if(password==null||password.length()<12||password.getBytes(StandardCharsets.UTF_8).length>72||!password.equals(confirmation))
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Passwords must match and contain at least 12 characters and at most 72 UTF-8 bytes.");
  if(email==null||code==null||!code.strip().matches("[A-Za-z0-9_-]{43}"))throw unavailable();
  String hash=digest(code.strip());
  var organizations=jdbc.query("select organization_id from workspace_invitation where code_hash=? and email=? and expires_at>now()", (rs,n)->rs.getObject(1,UUID.class),hash,email);
  if(organizations.isEmpty())throw unavailable();
  UUID org=organizations.getFirst();
  jdbc.queryForObject("select id from organization where id=? for update",UUID.class,org);
  var rows=jdbc.query("select id,organization_id,email,role from workspace_invitation where code_hash=? and email=? and expires_at>now() for update",
    (rs,n)->new Target(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getString(3),rs.getString(4)),hash,email);
  if(rows.size()!=1||!rows.getFirst().organization().equals(org))throw unavailable();
  var target=rows.getFirst();UUID account=UUID.randomUUID();
  try{jdbc.update("insert into account(id,email,password_hash) values(?,?,?)",account,target.email(),encoder.encode(password));}
  catch(DuplicateKeyException e){throw unavailable();}
  jdbc.update("insert into membership(organization_id,account_id,role) values(?,?,?)",org,account,target.role());
  jdbc.update("delete from workspace_invitation where id=?",target.id());
 }
 private static String normalize(String email){
  if(email==null||email.strip().length()>254||!email.strip().matches("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+"))return null;
  return email.strip().toLowerCase(Locale.ROOT);
 }
 private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"The invitation is unavailable. Check the email and code, or request a new invitation.");}
 private static String digest(String code){
  try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.US_ASCII)));}
  catch(NoSuchAlgorithmException e){throw new IllegalStateException("SHA-256 unavailable",e);}
 }
}
