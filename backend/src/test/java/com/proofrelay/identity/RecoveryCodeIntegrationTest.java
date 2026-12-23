package com.proofrelay.identity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proofrelay.organization.MemberAdministration;
import java.util.UUID;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class RecoveryCodeIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired AccountProvisioner provisioner;
 @Autowired RecoveryCodeService recovery;
 @Autowired CredentialService credentials;
 @Autowired MemberAdministration members;
 @Autowired JdbcTemplate jdbc;
 @Autowired ObjectMapper mapper;
 static final String OLD="synthetic-recovery-original-123", NEW="synthetic-recovery-replacement-456";
 private MockHttpSession login(String email,String password)throws Exception {
  var page=mvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
  var csrf=(CsrfToken)page.getRequest().getAttribute("_csrf");
  var result=mvc.perform(post("/login").session((MockHttpSession)page.getRequest().getSession(false))
      .param(csrf.getParameterName(),csrf.getToken()).param("username",email).param("password",password))
      .andExpect(redirectedUrl("/")).andReturn();
  return (MockHttpSession)result.getRequest().getSession(false);
 }
 @Test void recoveryRestoresAdministratorAndConsumesSecret() throws Exception {
  String email=UUID.randomUUID()+"@example.test";
  var org=provisioner.createOrganization("Offline account recovery test",email,OLD);
  var first=login(email,OLD);var second=login(email,OLD);
  var session=mvc.perform(get("/api/session").session(first)).andExpect(status().isOk()).andReturn();
  var csrf=mapper.readTree(session.getResponse().getContentAsString());
  String path="/api/account/recovery-code",header=csrf.get("csrfHeader").asText(),token=csrf.get("csrfToken").asText();
  String body=mapper.writeValueAsString(Map.of("currentPassword",OLD));
  mvc.perform(get(path)).andExpect(status().isUnauthorized());
  mvc.perform(get(path).session(first)).andExpect(jsonPath("$.configured").value(false));
  mvc.perform(post(path).session(first).contentType("application/json").content(body)).andExpect(status().isForbidden());
  mvc.perform(post(path).session(first).header(header,token).contentType("application/json").content("{\"currentPassword\":\"incorrect-password\"}")).andExpect(status().isBadRequest());
  var issue=mvc.perform(post(path).session(first).header(header,token).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.status.configured").value(true)).andReturn();
  String oldCode=mapper.readTree(issue.getResponse().getContentAsString()).get("code").asText();
  String code=recovery.issue(email,OLD).code();
  assertNotEquals(oldCode,code);assertEquals(43,code.length());
  String hash=jdbc.queryForObject("select recovery_code_hash from account where email=?",String.class,email);
  assertEquals(64,hash.length());assertNotEquals(hash,code);
  mvc.perform(get(path).session(first)).andExpect(jsonPath("$.configured").value(true)).andExpect(content().string(not(containsString(code))));
  var page=mvc.perform(get("/recover")).andExpect(status().isOk()).andExpect(content().string(containsString("Recover your account"))).andReturn();
  var recoverCsrf=(CsrfToken)page.getRequest().getAttribute("_csrf");
  var anonymous=(MockHttpSession)page.getRequest().getSession(false);
  mvc.perform(post("/recover").session(anonymous).param("email",email).param("code",code).param("password",NEW).param("confirmation",NEW)).andExpect(status().isForbidden());
  mvc.perform(post("/recover").session(anonymous).param(recoverCsrf.getParameterName(),recoverCsrf.getToken()).param("email",email).param("code",oldCode).param("password",NEW).param("confirmation",NEW))
    .andExpect(status().isBadRequest()).andExpect(content().string(not(containsString(oldCode)))).andExpect(content().string(not(containsString(NEW))));
  mvc.perform(post("/recover").session(anonymous).param(recoverCsrf.getParameterName(),recoverCsrf.getToken()).param("email",email).param("code",code).param("password",NEW).param("confirmation",NEW))
    .andExpect(status().isSeeOther()).andExpect(redirectedUrl("/login?passwordChanged=1"));
  mvc.perform(get("/api/session").session(first)).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/session").session(second)).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/organizations/"+org+"/membership").session(login(email,NEW))).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
  assertFalse(recovery.status(email).configured());
  assertThrows(ResponseStatusException.class,()->recovery.recover(email,code,OLD,OLD));
 }
 @Test void passwordChangeClearsRecoveryCode(){
  String email=UUID.randomUUID()+"@example.test";
  provisioner.createOrganization("Recovery rotation test",email,OLD);
  recovery.issue(email,OLD);
  credentials.changePassword(email,OLD,NEW);
  assertFalse(recovery.status(email).configured());
 }
 @Test void administratorResetClearsMemberRecoveryCode(){
  String admin=UUID.randomUUID()+"@example.test",member=UUID.randomUUID()+"@example.test";
  UUID org=provisioner.createOrganization("Recovery resets",admin,OLD);
  UUID memberId=members.createMember(org,admin,member,OLD,"TECHNICIAN");
  recovery.issue(member,OLD);
  members.resetMemberPassword(org,admin,memberId,OLD,"temporary-password-for-test-789");
  assertNull(jdbc.queryForObject("select recovery_code_hash from account where id=?",String.class,memberId));
 }
}
