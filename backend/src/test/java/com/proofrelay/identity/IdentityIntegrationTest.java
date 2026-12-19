package com.proofrelay.identity;
import com.proofrelay.organization.MembershipService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class IdentityIntegrationTest {
 @Autowired AccountProvisioner provisioner;
 @Autowired MembershipService memberships;
 @Autowired UserDetailsService users;
 @Autowired PasswordEncoder encoder;
 @Test void provisioningAndIsolation(){
 String email=UUID.randomUUID()+"@example.test";
 String password="integration-password-123";
 UUID org=provisioner.createOrganization("Test organization",email,password);
 assertEquals("ADMIN",memberships.requireRole(org,email));
 assertTrue(encoder.matches(password,users.loadUserByUsername(email).getPassword()));
 assertNotEquals(password,users.loadUserByUsername(email).getPassword());
 assertThrows(AccessDeniedException.class,()->memberships.requireRole(UUID.randomUUID(),email));
 }
 @Test void rejectsWeakPassword(){
 assertThrows(IllegalArgumentException.class,()->provisioner.createOrganization("Test","test@example.test","short"));
 }
}