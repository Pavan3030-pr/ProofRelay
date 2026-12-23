package com.proofrelay.identity;
import com.proofrelay.organization.*;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class InvitationIntegrationTest {
 @Autowired InvitationService invitations;
 @Autowired AccountProvisioner provisioner;
 @Autowired MembershipService memberships;
 @Autowired PasswordEncoder encoder;
 @Autowired JdbcTemplate jdbc;
 private static final String PASSWORD="synthetic-invite-password-123";
 @Test void invitationsAreScopedOneTimeAndDoNotExposePassword(){
  String admin=UUID.randomUUID()+"@example.test",other=UUID.randomUUID()+"@example.test",email=UUID.randomUUID()+"@example.test";
  UUID org=provisioner.createOrganization("Invitation tenant",admin,PASSWORD),otherOrg=provisioner.createOrganization("Other tenant",other,PASSWORD);
  assertThrows(AccessDeniedException.class,()->invitations.issue(org,other,email,"TECHNICIAN"));
  assertThrows(AccessDeniedException.class,()->invitations.list(org,other));
  var first=invitations.issue(org,admin,email,"TECHNICIAN");
  var second=invitations.issue(org,admin,email,"SUPERVISOR");
  assertNotEquals(first.code(),second.code());
  assertEquals(1,invitations.list(org,admin).size());
  assertThrows(ResponseStatusException.class,()->invitations.revoke(otherOrg,other,second.invitation().id()));
  assertNotEquals(second.code(),jdbc.queryForObject("select code_hash from workspace_invitation where id=?",String.class,second.invitation().id()));
  assertEquals(0,jdbc.queryForObject("select count(*) from account where email=?",Integer.class,email));
  assertThrows(ResponseStatusException.class,()->invitations.accept(email,first.code(),PASSWORD,PASSWORD));
  assertThrows(ResponseStatusException.class,()->invitations.accept(other,second.code(),PASSWORD,PASSWORD));
  invitations.accept(email,second.code(),PASSWORD,PASSWORD);
  assertEquals("SUPERVISOR",memberships.requireRole(org,email));
  assertThrows(AccessDeniedException.class,()->memberships.requireRole(otherOrg,email));
  assertTrue(encoder.matches(PASSWORD,jdbc.queryForObject("select password_hash from account where email=?",String.class,email)));
  assertTrue(invitations.list(org,admin).isEmpty());
  assertThrows(ResponseStatusException.class,()->invitations.accept(email,second.code(),PASSWORD,PASSWORD));
 }
 @Test void revokedAndExpiredInvitationsFail(){
  String admin=UUID.randomUUID()+"@example.test",email=UUID.randomUUID()+"@example.test";
  UUID org=provisioner.createOrganization("Invitation expiry",admin,PASSWORD);
  var first=invitations.issue(org,admin,email,"TECHNICIAN");
  invitations.revoke(org,admin,first.invitation().id());
  assertThrows(ResponseStatusException.class,()->invitations.accept(email,first.code(),PASSWORD,PASSWORD));
  var second=invitations.issue(org,admin,email,"TECHNICIAN");
  jdbc.update("update workspace_invitation set expires_at=now()-interval '1 hour' where id=?",second.invitation().id());
  assertTrue(invitations.list(org,admin).isEmpty());
  assertThrows(ResponseStatusException.class,()->invitations.accept(email,second.code(),PASSWORD,PASSWORD));
  assertEquals(0,jdbc.queryForObject("select count(*) from account where email=?",Integer.class,email));
 }
}
