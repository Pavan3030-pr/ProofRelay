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
 @Test void browserSession() throws Exception {
 String email=UUID.randomUUID()+"@example.test",password="integration-password-123";
 UUID tenant=provisioner.createOrganization("Browser test",email,password);
 var login=org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/login").param("username",email).param("password",password);
 mvc.perform(login).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
 var page=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/login")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("Sign in to your workspace"))).andReturn();
 var csrf=(org.springframework.security.web.csrf.CsrfToken)page.getRequest().getAttribute("_csrf");
 var session=(org.springframework.mock.web.MockHttpSession)page.getRequest().getSession(false);
 assertNotNull(csrf);assertNotNull(session);
 var result=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/login").session(session).param("username",email).param("password",password).param(csrf.getParameterName(),csrf.getToken())).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is3xxRedirection()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/")).andReturn();
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/"+tenant+"/membership").session((org.springframework.mock.web.MockHttpSession)result.getRequest().getSession(false))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
 }
 @Test void loginFailureAndLogoutPreserveFrontendOrigin() throws Exception {
  String email=UUID.randomUUID()+"@example.test",password="integration-password-123";
  provisioner.createOrganization("Proxy redirect test",email,password);
  var page=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/login")).andReturn();
  var csrf=(org.springframework.security.web.csrf.CsrfToken)page.getRequest().getAttribute("_csrf");
  var session=(org.springframework.mock.web.MockHttpSession)page.getRequest().getSession(false);
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/login")
    .session(session).header("X-Forwarded-Host","backend.example.test").header("X-Forwarded-Proto","https")
    .param("username",email).param("password","incorrect").param(csrf.getParameterName(),csrf.getToken()))
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isFound())
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Location","/login?error"));
  var signed=loginSession(email,password);
  var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/session").session(signed)).andReturn();
  var token=new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.getResponse().getContentAsString());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/logout").session(signed)
    .header("X-Forwarded-Host","backend.example.test").header("X-Forwarded-Proto","https")
    .header(token.get("csrfHeader").asText(),token.get("csrfToken").asText()))
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isFound())
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Location","/"));
  assertTrue(signed.isInvalid());
 }
 @Test void rejectsWeakPassword(){
 assertThrows(IllegalArgumentException.class,()->provisioner.createOrganization("Test","test@example.test","short"));
 }
 @Test void foundationApis() throws Exception {
 String email=UUID.randomUUID()+"@example.test",password="integration-password-123";
 UUID tenant=provisioner.createOrganization("API test",email,password);
 String auth="Basic "+java.util.Base64.getEncoder().encodeToString((email+":"+password).getBytes(java.nio.charset.StandardCharsets.UTF_8));
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations").header("Authorization",auth)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].name").value("API test"));
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/"+tenant+"/members").header("Authorization",auth)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].accountId").exists());
 for(String path:java.util.List.of("/api/session","/api/organizations","/api/organizations/"+tenant+"/members","/v3/api-docs")){
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path).header("Authorization",auth)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().exists("X-Request-ID"));
 }
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/not-a-uuid/membership").header("Authorization",auth)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.status").value(400));
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations/"+UUID.randomUUID()+"/members").header("Authorization",auth)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
 }
 @Autowired com.proofrelay.organization.MemberAdministration administration;
 @Test void memberLifecycle(){
 String admin=UUID.randomUUID()+"@example.test",member=UUID.randomUUID()+"@example.test",password="integration-password-123";
 UUID org=provisioner.createOrganization("Member test",admin,password);
 UUID account=administration.createMember(org,admin,member,password,"TECHNICIAN");
 assertEquals("TECHNICIAN",memberships.requireRole(org,member));
 assertThrows(AccessDeniedException.class,()->administration.createMember(org,member,UUID.randomUUID()+"@example.test",password,"TECHNICIAN"));
 assertThrows(AccessDeniedException.class,()->administration.removeMember(UUID.randomUUID(),admin,account));
 administration.removeMember(org,admin,account);
 assertThrows(AccessDeniedException.class,()->memberships.requireRole(org,member));
 }
 @Test void memberHttpLifecycle() throws Exception {
 String email=UUID.randomUUID()+"@example.test",password="integration-password-123";
 UUID tenant=provisioner.createOrganization("Write test",email,password);
 String auth="Basic "+java.util.Base64.getEncoder().encodeToString((email+":"+password).getBytes(java.nio.charset.StandardCharsets.UTF_8));
 String path="/api/organizations/"+tenant+"/members";
 String body=new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(java.util.Map.of("email",UUID.randomUUID()+"@example.test","password",password,"role","TECHNICIAN"));
 var page=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/login")).andReturn();
 var csrf=(org.springframework.security.web.csrf.CsrfToken)page.getRequest().getAttribute("_csrf");
 var session=(org.springframework.mock.web.MockHttpSession)page.getRequest().getSession(false);
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path).header("Authorization",auth).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
 var result=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path).session(session).header("Authorization",auth).header(csrf.getHeaderName(),csrf.getToken()).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isCreated()).andReturn();
 String account=new com.fasterxml.jackson.databind.ObjectMapper().readTree(result.getResponse().getContentAsString()).get("accountId").asText();
 mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(path+"/"+account).session(session).header("Authorization",auth).header(csrf.getHeaderName(),csrf.getToken())).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
 }

 @Test void passwordChangeUsesCurrentCredentialAndRevokesOlderSession() throws Exception {
  String email=UUID.randomUUID()+"@example.test",old="integration-password-123",next="integration-new-password-456";
  provisioner.createOrganization("Password settings test",email,old);
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/login").param("passwordChanged","1")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString("Password changed. Sign in using your new password.")));
  var first=loginSession(email,old);
  var second=loginSession(email,old);
  var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/session").session(first)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andReturn();
  var csrf=new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.getResponse().getContentAsString());
  String header=csrf.get("csrfHeader").asText(),token=csrf.get("csrfToken").asText();
  var mapper=new com.fasterxml.jackson.databind.ObjectMapper();
  String body=mapper.writeValueAsString(java.util.Map.of("currentPassword",old,"newPassword",next));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/account/password").session(first).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/account/password").session(first).header(header,token).contentType("application/json").content(mapper.writeValueAsString(java.util.Map.of("currentPassword","incorrect-old-password","newPassword",next)))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
  assertTrue(encoder.matches(old,users.loadUserByUsername(email).getPassword()));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/account/password").session(first).header(header,token).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
  assertTrue(first.isInvalid());assertFalse(encoder.matches(old,users.loadUserByUsername(email).getPassword()));
  assertTrue(encoder.matches(next,users.loadUserByUsername(email).getPassword()));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/session").session(second)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
  assertTrue(second.isInvalid());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/session").session(loginSession(email,next))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
 }
 private org.springframework.mock.web.MockHttpSession loginSession(String email,String password)throws Exception {
  var page=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/login")).andReturn();
  var csrf=(org.springframework.security.web.csrf.CsrfToken)page.getRequest().getAttribute("_csrf");
  var initial=(org.springframework.mock.web.MockHttpSession)page.getRequest().getSession(false);
  var result=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/login").session(initial).param("username",email).param("password",password).param(csrf.getParameterName(),csrf.getToken()))
      .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/")).andReturn();
  return (org.springframework.mock.web.MockHttpSession)result.getRequest().getSession(false);
 }

 @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
 @Test void administratorRecoveryRequiresReauthenticationAndForcesMemberPasswordChange() throws Exception {
  String admin=UUID.randomUUID()+"@example.test",member=UUID.randomUUID()+"@example.test";
  String adminPassword="integration-admin-password-123",old="integration-member-password-123",temporary="integration-temporary-password-456",replacement="integration-replacement-password-789";
  UUID tenant=provisioner.createOrganization("Recovery test",admin,adminPassword);
  UUID target=administration.createMember(tenant,admin,member,old,"TECHNICIAN");
  var adminSession=loginSession(admin,adminPassword);
  var oldSession=loginSession(member,old);
  var mapper=new com.fasterxml.jackson.databind.ObjectMapper();
  var sessionResponse=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/session").session(adminSession)).andReturn();
  var csrf=mapper.readTree(sessionResponse.getResponse().getContentAsString());
  String header=csrf.get("csrfHeader").asText(),token=csrf.get("csrfToken").asText();
  String path="/api/organizations/"+tenant+"/members/"+target+"/password-reset";
  String body=mapper.writeValueAsString(java.util.Map.of("currentPassword",adminPassword,"temporaryPassword",temporary));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path).session(adminSession).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path).session(adminSession).header(header,token).contentType("application/json").content(mapper.writeValueAsString(java.util.Map.of("currentPassword","incorrect-admin-password","temporaryPassword",temporary)))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
  assertTrue(encoder.matches(old,users.loadUserByUsername(member).getPassword()));
  assertThrows(AccessDeniedException.class,()->administration.resetMemberPassword(tenant,member,target,old,temporary));
  String outsider=UUID.randomUUID()+"@example.test";
  UUID other=provisioner.createOrganization("Other recovery tenant",outsider,adminPassword);
  assertThrows(AccessDeniedException.class,()->administration.resetMemberPassword(other,outsider,target,adminPassword,temporary));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path).session(adminSession).header(header,token).contentType("application/json").content(body)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
  assertFalse(encoder.matches(old,users.loadUserByUsername(member).getPassword()));
  assertTrue(encoder.matches(temporary,users.loadUserByUsername(member).getPassword()));
  assertEquals(1,administration.recentRecoveries(tenant,admin).size());
  assertEquals(member,administration.recentRecoveries(tenant,admin).getFirst().member());
  assertThrows(AccessDeniedException.class,()->administration.recentRecoveries(tenant,member));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/session").session(oldSession)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
  var restricted=loginSession(member,temporary);
  var restrictedResponse=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/session").session(restricted)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passwordChangeRequired").value(true)).andReturn();
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations").session(restricted)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
  var recoveryCsrf=mapper.readTree(restrictedResponse.getResponse().getContentAsString());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/account/password").session(restricted).header(recoveryCsrf.get("csrfHeader").asText(),recoveryCsrf.get("csrfToken").asText()).contentType("application/json").content(mapper.writeValueAsString(java.util.Map.of("currentPassword",temporary,"newPassword",replacement)))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
  assertFalse(encoder.matches(temporary,users.loadUserByUsername(member).getPassword()));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/organizations").session(loginSession(member,replacement))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
  administration.resetMemberPassword(tenant,admin,target,adminPassword,temporary);
  jdbc.update("update account set temporary_password_expires_at=now()-interval '1 hour' where id=?",target);
  assertFalse(users.loadUserByUsername(member).isEnabled());
 }
}