package com.proofrelay.handover;

import com.proofrelay.identity.AccountProvisioner;
import com.proofrelay.organization.MemberAdministration;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

/** Independent database transactions race on the same version; no test transaction wraps them. */
@SpringBootTest
@EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class ConcurrentDecisionIntegrationTest {
    @Autowired AccountProvisioner provisioning;
    @Autowired MemberAdministration membership;
    @Autowired HandoverQueryService drafts;
    @Autowired HandoverWorkflowService workflow;

    @Test void concurrentAcceptAndReturnCommitExactlyOneDecision() throws Exception {
        String sender=UUID.randomUUID()+"@example.test",receiver=UUID.randomUUID()+"@example.test",password="ci-concurrent-test-password";
        UUID org=provisioning.createOrganization("Concurrency fixture",sender,password);
        membership.createMember(org,sender,receiver,password,"TECHNICIAN");
        UUID record=drafts.create(org,sender,"Race fixture",receiver,List.of("Proof"));
        UUID req=workflow.detail(org,record,sender).requirements().getFirst().id();
        workflow.attach(org,record,req,sender,0,"proof.txt","synthetic proof".getBytes(StandardCharsets.UTF_8));
        workflow.act(org,record,sender,1,"offer",null);
        CyclicBarrier start=new CyclicBarrier(2);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<Integer> accept=pool.submit(()->decide(start,org,record,receiver,"accept",null));
            Future<Integer> correction=pool.submit(()->decide(start,org,record,receiver,"return","Repeat reading"));
            List<Integer> results=new ArrayList<>(List.of(accept.get(15,TimeUnit.SECONDS),correction.get(15,TimeUnit.SECONDS)));
            Collections.sort(results);
            assertEquals(List.of(200,409),results);
            var finalRecord=workflow.detail(org,record,sender);
            assertEquals(3,finalRecord.version());
            assertEquals(4,finalRecord.events().size());
            if(finalRecord.status().equals("ACCEPTED")){
                assertEquals(receiver,finalRecord.owner());assertNotNull(finalRecord.requirements().getFirst().evidence());
            }else{
                assertEquals("RETURNED",finalRecord.status());assertEquals(sender,finalRecord.owner());
                assertNull(finalRecord.requirements().getFirst().evidence());
            }
        }finally{pool.shutdownNow();}
    }
    private int decide(CyclicBarrier start,UUID org,UUID id,String actor,String action,String reason) throws Exception {
        start.await(5,TimeUnit.SECONDS);
        try{workflow.act(org,id,actor,2,action,reason);return 200;}
        catch(ResponseStatusException ex){return ex.getStatusCode().value();}
    }
}
