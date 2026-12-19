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
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class IdentityIntegrationTest {
 @Autowired org.springframework.test.web.servlet.MockMvc mvc;
 @Autowired AccountProvisioner provisioner;
 @Autowired MembershipService memberships;
 @Autowired UserDetailsService users;
 @Autowired PasswordEncoder encoder;
 @Test void provisioningAndIsolation(){
 String email=UUID.randomUUID()+"@example.test";
 String password="integration-password-123";
 UUID org=provisioner.createOrganization("Test organization",email,password);
 assertEquals("ADMIN",memberships.requireRole(org,email));
 assertDoesNotThrow(()->memberships.requireAnyRole(org,email,"ADMIN"));
 assertThrows(AccessDeniedException.class,()->memberships.requireAnyRole(org,email,"TECHNICIAN"));
 assertTrue(encoder.matches(password,users.loadUserByUsername(email).getPassword()));
 assertNotEquals(password,users.loadUserByUsername(email).getPassword());
 assertThrows(AccessDeniedException.class,()->memberships.requireRole(UUID.randomUUID(),email));
 }
 @Test void httpMembershipIsolation() throws Exception {
 String email=UUID.randomUUID()+"@example.test",password="integration-password-123";
 UUID tenant=provisioner.createOrganization("HTTP test",email,password);
 String auth="Basic "+java.util.Base64.getEncoder().encodeToString((email+":"+password).getBytes(java.nio.charset.StandardCharsets.UTF_8));
 var get=org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/"+tenant+"/membership");
 mvc.perform(get).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/"+tenant+"/membership").header("Authorization",auth)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.role").value("ADMIN"));
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/"+UUID.randomUUID()+"/membership").header("Authorization",auth)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
 }
 @Test void rejectsWeakPassword(){
 assertThrows(IllegalArgumentException.class,()->provisioner.createOrganization("Test","test@example.test","short"));
 }
}