package com.proofrelay.identity;

import com.proofrelay.organization.MembershipService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class SignupIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired SignupService signup;
    @Autowired AccountProvisioner provisioner;
    @Autowired JdbcTemplate jdbc;
    @Autowired MembershipService memberships;
    @Autowired PasswordEncoder encoder;
    private static final String PASSWORD="synthetic-signup-password-123";
    private int registrations(){return jdbc.queryForObject("select registrations from public_signup_budget where id=1",Integer.class);}
    private int organizations(){return jdbc.queryForObject("select count(*) from organization",Integer.class);}

    @Test void publicSignupValidationPersistenceSignInAndIsolation() throws Exception {
        int count=registrations(),orgCount=organizations();
        String email="new-"+UUID.randomUUID()+"@example.test";
        String name="Signup workspace <test>";
        var page=mvc.perform(get("/signup")).andExpect(status().isOk()).andExpect(content().string(containsString("Create your workspace"))).andReturn();
        var csrf=(CsrfToken)page.getRequest().getAttribute("_csrf");
        var session=(MockHttpSession)page.getRequest().getSession(false);
        mvc.perform(post("/signup").session(session).param("organization",name).param("email",email)
            .param("password",PASSWORD).param("confirmation",PASSWORD)).andExpect(status().isForbidden());
        mvc.perform(post("/signup").session(session).param(csrf.getParameterName(),csrf.getToken()).param("organization",name)
            .param("email",email).param("password",PASSWORD).param("confirmation","different-password"))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("Signup workspace &lt;test&gt;")))
            .andExpect(content().string(not(containsString(PASSWORD))));
        assertEquals(count,registrations());assertEquals(orgCount,organizations());
        mvc.perform(post("/signup").session(session).param(csrf.getParameterName(),csrf.getToken()).param("organization",name)
            .param("email",email.toUpperCase(java.util.Locale.ROOT)).param("password",PASSWORD).param("confirmation",PASSWORD))
            .andExpect(status().isSeeOther()).andExpect(redirectedUrl("/login?registered=1"));
        assertEquals(count+1,registrations());assertEquals(orgCount+1,organizations());
        UUID tenant=jdbc.queryForObject("select m.organization_id from membership m join account a on a.id=m.account_id where a.email=?",UUID.class,email);
        assertEquals("ADMIN",memberships.requireRole(tenant,email));
        assertTrue(encoder.matches(PASSWORD,jdbc.queryForObject("select password_hash from account where email=?",String.class,email)));
        mvc.perform(get("/api/organizations").session(session)).andExpect(status().isUnauthorized());
        // A conflicting registration must not add an orphan organization or spend a quota slot.
        mvc.perform(post("/signup").session(session).param(csrf.getParameterName(),csrf.getToken()).param("organization","Unrelated workspace")
            .param("email",email).param("password",PASSWORD).param("confirmation",PASSWORD))
            .andExpect(status().isConflict());
        assertEquals(count+1,registrations());assertEquals(orgCount+1,organizations());
        var loginPage=mvc.perform(get("/login?registered=1").session(session)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Workspace created."))).andReturn();
        var loginCsrf=(CsrfToken)loginPage.getRequest().getAttribute("_csrf");
        var signed=mvc.perform(post("/login").session(session).param(loginCsrf.getParameterName(),loginCsrf.getToken())
            .param("username",email.toUpperCase(java.util.Locale.ROOT)).param("password",PASSWORD))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/")).andReturn();
        var authenticated=(MockHttpSession)signed.getRequest().getSession(false);
        mvc.perform(get("/api/organizations").session(authenticated)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].organizationId").value(tenant.toString()));
        UUID other=provisioner.createOrganization("Independent fixture",UUID.randomUUID()+"@example.test",PASSWORD);
        mvc.perform(get("/api/organizations/"+other+"/members").session(authenticated)).andExpect(status().isForbidden());
        mvc.perform(get("/signup").session(authenticated)).andExpect(status().isSeeOther()).andExpect(redirectedUrl("/"));
    }
    @Test void invalidCredentialsAndCapacityDoNotCreateRows(){
        int count=registrations(),orgCount=organizations();
        String email=UUID.randomUUID()+"@example.test";
        assertThrows(IllegalArgumentException.class,()->signup.register("Workspace",email,"short","short"));
        assertThrows(IllegalArgumentException.class,()->signup.register("Workspace",email,"🚀".repeat(20),"🚀".repeat(20)));
        assertThrows(IllegalArgumentException.class,()->signup.register("Workspace","invalid",PASSWORD,PASSWORD));
        // Zero-capacity configuration rejects a valid request before provisioning.
        var disabled=new SignupService(jdbc,provisioner,0);
        assertThrows(SignupService.CapacityReached.class,()->disabled.register("Workspace",email,PASSWORD,PASSWORD));
        assertEquals(count,registrations());assertEquals(orgCount,organizations());
    }
    @Test void concurrentDuplicateOnlyCreatesOneTenant() throws Exception {
        int count=registrations(),orgCount=organizations();
        String email=UUID.randomUUID()+"@example.test";
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
            var ready=new java.util.concurrent.CountDownLatch(2);
            var go=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.Callable<Boolean> task=()->{
                ready.countDown();go.await();
                try{signup.register("Concurrent signup",email,PASSWORD,PASSWORD);return true;}
                catch(DuplicateKeyException expected){return false;}
            };
            var first=pool.submit(task);var second=pool.submit(task);
            assertTrue(ready.await(5,java.util.concurrent.TimeUnit.SECONDS));go.countDown();
            assertNotEquals(first.get(15,java.util.concurrent.TimeUnit.SECONDS),second.get(15,java.util.concurrent.TimeUnit.SECONDS));
        }
        assertEquals(count+1,registrations());assertEquals(orgCount+1,organizations());
    }
}
