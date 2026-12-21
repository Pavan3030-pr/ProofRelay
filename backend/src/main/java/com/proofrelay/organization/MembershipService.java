package com.proofrelay.organization;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
@Service
public class MembershipService {
 private final JdbcTemplate jdbc;
 public MembershipService(JdbcTemplate jdbc){this.jdbc=jdbc;}
 public String requireRole(UUID organization,String email){
 return jdbc.query("select m.role from membership m join account a on a.id=m.account_id where m.organization_id=? and a.email=? and a.enabled",(rs,n)->rs.getString(1),organization,email).stream().findFirst().orElseThrow(()->new AccessDeniedException("Membership required"));
 }
 public void requireAnyRole(UUID organization,String email,String... allowed){
 String role=requireRole(organization,email);
 if(java.util.Arrays.stream(allowed).noneMatch(role::equals))throw new AccessDeniedException("Insufficient role");
 }
 public record OrganizationSummary(UUID organizationId,String name,String role){}
 public record Participant(String email){}
 public java.util.List<Participant> participants(UUID organization,String actor){
 requireRole(organization,actor);
 return jdbc.query("select a.email from account a join membership m on m.account_id=a.id where m.organization_id=? and a.enabled and a.email<>? order by a.email",(rs,n)->new Participant(rs.getString(1)),organization,actor);
 }
 public record MemberSummary(UUID accountId,String email,String role){}
 public java.util.List<OrganizationSummary> organizations(String email){
 return jdbc.query("select m.organization_id,o.name,m.role from membership m join organization o on o.id=m.organization_id join account a on a.id=m.account_id where a.email=? and a.enabled order by m.organization_id",(rs,n)->new OrganizationSummary(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3)),email);
 }
 public java.util.List<MemberSummary> members(UUID organization,String email){
 requireAnyRole(organization,email,"ADMIN");
 return jdbc.query("select a.id,a.email,m.role from membership m join account a on a.id=m.account_id where m.organization_id=? and a.enabled order by a.email",(rs,n)->new MemberSummary(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3)),organization);
 }
}