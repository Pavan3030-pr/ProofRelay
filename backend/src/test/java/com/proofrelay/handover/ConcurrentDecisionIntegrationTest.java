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
    @Test void concurrentRegistryReadsRemainScopedAndComplete() throws Exception {
        String id=UUID.randomUUID().toString(),password="ci-load-fixture-password";
        String admin=id+"-admin@example.test",member=id+"-member@example.test",other=id+"-other@example.test",outside=id+"-outside@example.test";
        UUID org=provisioning.createOrganization("Register load fixture",admin,password);
        membership.createMember(org,admin,member,password,"TECHNICIAN");
        membership.createMember(org,admin,other,password,"TECHNICIAN");
        provisioning.createOrganization("Separate tenant fixture",outside,password);
        for(int i=0;i<240;i++){
            drafts.create(org,admin,"Load fixture "+i,i<180?member:other,List.of("Inspection report"));
        }
        assertEquals(240,drafts.register(org,admin,"all","DRAFT","Load fixture",0,25).totalMatches());
        assertThrows(org.springframework.security.access.AccessDeniedException.class,()->drafts.register(org,outside,"all","ALL","",0,25));
        var durations=new ConcurrentLinkedQueue<Long>();
        var start=new CountDownLatch(1);
        var executor=Executors.newFixedThreadPool(8);
        try {
            var jobs=new ArrayList<Future<?>>();
            for(int worker=0;worker<8;worker++){
                final int page=worker;
                jobs.add(executor.submit(()->{
                    assertTrue(start.await(5,TimeUnit.SECONDS));
                    for(int attempt=0;attempt<6;attempt++){
                        long time=System.nanoTime();
                        var result=drafts.register(org,member,"all","DRAFT","Load fixture",page,25);
                        durations.add(TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-time));
                        assertEquals(180,result.totalMatches());
                        assertEquals(180,result.counts().all());
                        assertEquals(page==7?5:25,result.records().size());
                        assertTrue(result.records().stream().allMatch(row->row.receiver().equals(member)));
                    }
                    return null;
                }));
            }
            start.countDown();
            for(var job:jobs)job.get(30,TimeUnit.SECONDS);
            var measured=durations.stream().sorted().toList();
            assertEquals(48,measured.size());
            long p95=measured.get((int)Math.ceil(measured.size()*.95)-1);
            System.out.printf("POSTGRES_REGISTER_SAMPLE fixtures=240 visible=180 reads=%d concurrency=8 p95_ms=%d max_ms=%d%n",measured.size(),p95,measured.getLast());
            assertTrue(measured.getLast()<10000,"A bounded isolated register request exceeded ten seconds");
        }finally{executor.shutdownNow();}
    }

    private int decide(CyclicBarrier start,UUID org,UUID id,String actor,String action,String reason) throws Exception {
        start.await(5,TimeUnit.SECONDS);
        try{workflow.act(org,id,actor,2,action,reason);return 200;}
        catch(ResponseStatusException ex){return ex.getStatusCode().value();}
    }
}
