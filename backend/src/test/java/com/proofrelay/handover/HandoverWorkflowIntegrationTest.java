package com.proofrelay.handover;

import com.proofrelay.identity.AccountProvisioner;
import com.proofrelay.organization.MemberAdministration;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class HandoverWorkflowIntegrationTest {
    @Autowired AccountProvisioner provisioning;
    @Autowired MemberAdministration members;
    @Autowired HandoverQueryService drafts;
    @Autowired HandoverWorkflowService workflow;
    private UUID org,id,receiverId,requirement;
    private String sender,receiver,outsider;
    private static final String PASSWORD="workflow-test-password-123";
    @BeforeEach void setup() {
        sender=UUID.randomUUID()+"@example.test"; receiver=UUID.randomUUID()+"@example.test"; outsider=UUID.randomUUID()+"@example.test";
        org=provisioning.createOrganization("Workflow test",sender,PASSWORD);
        receiverId=members.createMember(org,sender,receiver,PASSWORD,"TECHNICIAN");
        members.createMember(org,sender,outsider,PASSWORD,"TECHNICIAN");
        id=drafts.create(org,sender,"Pump inspection",receiver,List.of("Inspection report"));
        requirement=workflow.detail(org,id,sender).requirements().getFirst().id();
    }
    private void status(int expected,org.junit.jupiter.api.function.Executable operation){
        var error=assertThrows(ResponseStatusException.class,operation);
        assertEquals(expected,error.getStatusCode().value());
    }
    private HandoverWorkflowService.Detail attach(long version,String content) {
        return workflow.attach(org,id,requirement,sender,version,"report.txt",content.getBytes(StandardCharsets.UTF_8));
    }
    @Test void completeCorrectionAndTransferRetainsHistory() throws Exception {
        var draft=workflow.detail(org,id,sender);
        status(409,()->workflow.receipt(org,id,sender));
        assertEquals(sender,draft.owner());assertEquals(0,draft.version());assertEquals("CREATED",draft.events().getFirst().action());
        status(409,()->workflow.act(org,id,sender,0,"offer",null));
        var first=attach(0,"inspection v1");
        var proof=first.requirements().getFirst().evidence();
        assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest("inspection v1".getBytes(StandardCharsets.UTF_8))),proof.digest());
        assertArrayEquals("inspection v1".getBytes(StandardCharsets.UTF_8),workflow.download(org,id,proof.id(),receiver).content());
        status(409,()->attach(0,"stale"));
        var offered=workflow.act(org,id,sender,1,"offer",null);
        assertEquals("OFFERED",offered.status());assertEquals(sender,offered.owner());
        assertThrows(AccessDeniedException.class,()->workflow.act(org,id,sender,2,"accept",null));
        status(409,()->attach(2,"locked"));
        status(400,()->workflow.act(org,id,receiver,2,"return"," "));
        var returned=workflow.act(org,id,receiver,2,"return","Serial number missing");
        assertEquals("RETURNED",returned.status());assertNull(returned.requirements().getFirst().evidence());
        assertEquals(sender,returned.owner());assertEquals("Serial number missing",returned.events().getFirst().detail());
        assertEquals("inspection v1",new String(workflow.download(org,id,proof.id(),sender).content(),StandardCharsets.UTF_8));
        assertEquals(proof.id(),returned.events().stream().filter(e->e.action().equals("EVIDENCE_ATTACHED")).findFirst().orElseThrow().evidenceId());
        status(409,()->workflow.act(org,id,sender,3,"offer",null));
        attach(3,"inspection v2 with serial");
        workflow.act(org,id,sender,4,"offer",null);
        var accepted=workflow.act(org,id,receiver,5,"accept",null);
        assertEquals("ACCEPTED",accepted.status());assertEquals(receiver,accepted.owner());assertEquals(6,accepted.version());
        assertEquals(7,accepted.events().size());
        String receipt=workflow.receipt(org,id,receiver);
        assertTrue(receipt.contains("Status: ACCEPTED"));
        assertTrue(receipt.contains("Previous owner: "+sender));
        assertTrue(receipt.contains("Current owner: "+receiver));
        assertTrue(receipt.contains(accepted.requirements().getFirst().evidence().digest()));
        assertTrue(receipt.contains("Serial number missing"));
        assertTrue(receipt.contains(proof.digest()));
        status(404,()->workflow.receipt(org,id,outsider));
        status(409,()->workflow.act(org,id,receiver,6,"accept",null));
        status(409,()->attach(6,"cannot change"));
        assertEquals(receiver,drafts.list(org,sender).getFirst().owner());
    }
    @Test void tenantAndParticipantIsolation(){
        status(404,()->workflow.detail(org,id,outsider));
        status(404,()->workflow.act(org,id,outsider,0,"offer",null));
        assertThrows(AccessDeniedException.class,()->workflow.detail(UUID.randomUUID(),id,sender));
        assertThrows(AccessDeniedException.class,()->workflow.attach(org,id,requirement,receiver,0,"report.txt",new byte[]{1}));
        var proof=attach(0,"secret").requirements().getFirst().evidence();
        status(404,()->workflow.download(org,id,proof.id(),outsider));
        status(404,()->workflow.download(org,id,UUID.randomUUID(),sender));
        assertTrue(drafts.list(org,outsider).isEmpty());
    }
    @Test void cancelledTransferRetainsOwnershipAndAllowsMemberRemoval(){
        assertThrows(AccessDeniedException.class,()->workflow.act(org,id,receiver,0,"cancel","Invalid"));
        var cancelled=workflow.act(org,id,sender,0,"cancel","Job no longer required");
        assertEquals("CANCELLED",cancelled.status());assertEquals(sender,cancelled.owner());
        status(409,()->workflow.act(org,id,sender,1,"offer",null));
        members.removeMember(org,sender,receiverId);
        assertThrows(AccessDeniedException.class,()->workflow.detail(org,id,receiver));
    }
    @Test void rejectsDuplicateEvidenceRequirements(){
        assertThrows(IllegalArgumentException.class,()->drafts.create(org,sender,"Duplicate proof",receiver,List.of("Inspection report"," inspection REPORT ")));
    }
    @Test void registerPagesAllRecordsAndPreservesTenantAndParticipantScope(){
        for(int i=0;i<105;i++)drafts.create(org,sender,"Paging fixture "+i,receiver,List.of("Inspection report"));
        var first=drafts.register(org,sender,"all","ALL","",0,25);
        assertEquals(106,first.totalMatches());assertEquals(106,first.counts().all());
        assertEquals(106,first.counts().action());assertEquals(0,first.counts().waiting());
        var ids=new HashSet<UUID>();
        for(int page=0;page<5;page++){
            var result=drafts.register(org,sender,"all","ALL","",page,25);
            result.records().forEach(r->assertTrue(ids.add(r.id())));
        }
        assertEquals(106,ids.size());assertTrue(ids.contains(id));
        var search=drafts.register(org,sender,"action","DRAFT","pUmP inspection",0,25);
        assertEquals(1,search.totalMatches());assertEquals(id,search.records().getFirst().id());
        assertEquals(106,search.counts().all());
        assertEquals(0,drafts.register(org,sender,"all","ALL","%",0,25).totalMatches());
        assertEquals(4,drafts.register(org,sender,"all","ALL","",999,25).page());
        var reviewer=drafts.register(org,receiver,"waiting","ALL","",0,25);
        assertEquals(106,reviewer.totalMatches());assertEquals(106,reviewer.counts().waiting());
        assertEquals(0,drafts.register(org,outsider,"all","ALL","",0,25).counts().all());
        assertThrows(AccessDeniedException.class,()->drafts.register(UUID.randomUUID(),sender,"all","ALL","",0,25));
        assertThrows(IllegalArgumentException.class,()->drafts.register(org,sender,"bad","ALL","",0,25));
        assertThrows(IllegalArgumentException.class,()->drafts.register(org,sender,"all","ALL","",0,51));
        attach(0,"ready");workflow.act(org,id,sender,1,"offer",null);
        assertEquals(1,drafts.register(org,receiver,"action","OFFERED","",0,25).totalMatches());
    }
    @Test void validatesFileAndPreventsStrandedTransfers(){
        status(409,()->members.removeMember(org,sender,receiverId));
        status(400,()->workflow.attach(org,id,requirement,sender,0,"report.txt",new byte[0]));
        status(400,()->workflow.attach(org,id,requirement,sender,0,"report.txt",new byte[1048577]));
        status(400,()->workflow.attach(org,id,requirement,sender,0,"report.html",new byte[]{1}));
        status(404,()->workflow.attach(org,id,UUID.randomUUID(),sender,0,"report.txt",new byte[]{1}));
        status(400,()->workflow.act(org,id,sender,0,"unknown",null));
        assertEquals(0,workflow.detail(org,id,sender).version());
    }

    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Test void deadlinesArePersistedFilteredAndRecordedWithoutChangingOwnership(){
        var target=java.time.OffsetDateTime.now().plusHours(2).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        var scheduled=drafts.create(org,sender,"Scheduled inspection",receiver,List.of("Report"),target);
        var details=workflow.detail(org,scheduled,sender);
        assertEquals(target.toInstant().toEpochMilli(),details.acceptanceTarget().toInstant().toEpochMilli());
        assertEquals("DUE_SOON",details.deadlineState());
        assertEquals(1,drafts.register(org,sender,"all","ALL","",0,25,"DUE_SOON").totalMatches());
        assertEquals(0,drafts.register(org,outsider,"all","ALL","",0,25,"DUE_SOON").totalMatches());
        // Simulate the passage of the target inside the isolated transactional test fixture.
        jdbc.update("update handover_record set acceptance_target=now()-interval '1 hour' where id=?",scheduled);
        assertEquals("OVERDUE",workflow.detail(org,scheduled,sender).deadlineState());
        var overdue=drafts.register(org,receiver,"waiting","ALL","",0,25,"OVERDUE");
        assertEquals(1,overdue.counts().overdue());assertEquals(1,overdue.totalMatches());
        assertEquals(sender,overdue.records().getFirst().owner());
        var proof=details.requirements().getFirst().id();
        workflow.attach(org,scheduled,proof,sender,0,"report.txt",new byte[]{1,2,3});
        workflow.act(org,scheduled,sender,1,"offer",null);
        var accepted=workflow.act(org,scheduled,receiver,2,"accept",null);
        assertEquals("MISSED",accepted.deadlineState());assertEquals(receiver,accepted.owner());
        assertEquals(0,drafts.register(org,sender,"all","ALL","",0,25,"OVERDUE").counts().overdue());
        assertEquals(1,drafts.register(org,sender,"closed","ACCEPTED","",0,25,"MISSED").totalMatches());
        assertTrue(workflow.receipt(org,scheduled,receiver).contains("Target outcome: MISSED"));
        assertThrows(IllegalArgumentException.class,()->drafts.create(org,sender,"Past target",receiver,List.of("Proof"),target.minusDays(1)));
    }

    @Test void registerExportIncludesEveryFilteredAuthorizedRecordAndNeutralizesFormulas(){
        for(int n=0;n<30;n++)drafts.create(org,sender,"Export fixture "+n,receiver,List.of("Proof"));
        drafts.create(org,sender,"=1+1",receiver,List.of("Proof"));
        var csv=drafts.exportRegister(org,sender,"action","DRAFT","Export fixture","ALL");
        assertEquals(31,csv.lines().count());
        assertTrue(csv.contains("Export fixture 0"));assertTrue(csv.contains("Export fixture 29"));
        assertFalse(csv.contains("Pump inspection"));assertFalse(csv.contains("=1+1"));
        assertEquals(1,drafts.exportRegister(org,outsider,"all","ALL","","ALL").lines().count());
        assertThrows(AccessDeniedException.class,()->drafts.exportRegister(UUID.randomUUID(),sender,"all","ALL","","ALL"));
        assertTrue(drafts.exportRegister(org,receiver,"waiting","DRAFT","=1+1","NONE").contains("\"'=1+1\""));
        assertEquals("\"' @SUM(1,2)\"",HandoverQueryService.csvCell(" @SUM(1,2)"));
        assertEquals("\"comma, quotes \"\" intact\"",HandoverQueryService.csvCell("comma, quotes \" intact"));
    }
    @Test void largeRegisterExportRequiresNarrowerFiltersRatherThanTruncating(){
        jdbc.update("""
            insert into handover_record(id,organization_id,title,sender_id,receiver_id)
            select gen_random_uuid(),organization_id,'Volume fixture '||n,sender_id,receiver_id
            from handover_record cross join generate_series(1,5001) n where id=?
            """,id);
        var page=drafts.register(org,sender,"all","ALL","Volume fixture",200,25);
        assertEquals(5001,page.totalMatches());assertEquals(1,page.records().size());
        status(400,()->drafts.exportRegister(org,sender,"all","ALL","Volume fixture","ALL"));
        assertEquals(2,drafts.exportRegister(org,sender,"all","ALL","Volume fixture 5001","ALL").lines().count());
    }

    @Autowired HandoverStandards standards;
    @Test void standardsAreTenantScopedImmutableAndEnforcedAtDraftCreation(){
        var standard=standards.create(org,sender,"Routine inspection","Recurring pump inspections",List.of("Report","Photo"));
        assertEquals(List.of("Report","Photo"),standard.requirements());
        assertEquals(standard.id(),standards.list(org,receiver,false).getFirst().id());
        assertThrows(AccessDeniedException.class,()->standards.create(org,receiver,"Unauthorized","",List.of("Proof")));
        assertThrows(AccessDeniedException.class,()->standards.list(org,receiver,true));
        assertThrows(AccessDeniedException.class,()->standards.archive(org,receiver,standard.id()));
        String external=UUID.randomUUID()+"@example.test";
        UUID other=provisioning.createOrganization("Other standards organization",external,PASSWORD);
        assertTrue(standards.list(other,external,false).isEmpty());
        assertThrows(AccessDeniedException.class,()->standards.list(other,sender,false));
        assertThrows(IllegalArgumentException.class,()->standards.create(org,sender,"Bad checklist","",List.of("Report"," report ")));
        var otherStandard=standards.create(other,external,"Other standard","",List.of("Secret proof"));
        status(409,()->drafts.create(org,sender,"Cross-tenant template",receiver,List.of(),null,otherStandard.id(),"",""));
        assertThrows(IllegalArgumentException.class,()->drafts.create(org,sender,"Duplicate item",receiver,List.of("report"),null,standard.id(),"",""));
        UUID record=drafts.create(org,sender,"Routine inspection at shift change",receiver,List.of("Meter reading"),null,standard.id(),"Building B – P-17","Pump tested; monitor pressure at shift start.");
        var detail=workflow.detail(org,record,receiver);
        assertEquals(List.of("Report","Photo","Meter reading"),detail.requirements().stream().map(HandoverWorkflowService.Requirement::description).toList());
        assertEquals("Building B – P-17",detail.site());assertEquals("Pump tested; monitor pressure at shift start.",detail.workContext());
        assertEquals(standard.id(),detail.standardId());assertEquals("Routine inspection",detail.standardName());
        assertEquals(1,drafts.register(org,receiver,"all","ALL","P-17",0,25).totalMatches());
        assertTrue(drafts.exportRegister(org,receiver,"all","ALL","P-17","ALL").contains("Routine inspection"));
        status(409,()->workflow.act(org,record,sender,0,"offer",null));
        standards.archive(org,sender,standard.id());
        assertTrue(standards.list(org,receiver,false).isEmpty());assertNotNull(standards.list(org,sender,true).getFirst().archivedAt());
        status(409,()->drafts.create(org,sender,"Archived template",receiver,List.of(),null,standard.id(),"",""));
        var replacement=standards.create(org,sender,"Routine inspection","New requirements",List.of("Replacement proof"));
        assertNotEquals(standard.id(),replacement.id());
        var snapshot=workflow.detail(org,record,receiver);
        assertEquals(3,snapshot.requirements().size());assertEquals(standard.id(),snapshot.standardId());
        long version=0;
        for(var item:snapshot.requirements())workflow.attach(org,record,item.id(),sender,version++,"proof.txt","proof".getBytes(StandardCharsets.UTF_8));
        workflow.act(org,record,sender,version++,"offer",null);
        workflow.act(org,record,receiver,version,"accept",null);
        String receipt=workflow.receipt(org,record,receiver);
        assertTrue(receipt.contains("Building B – P-17"));assertTrue(receipt.contains("monitor pressure"));
        assertTrue(receipt.contains(standard.id().toString()));
        assertFalse(receipt.contains("Replacement proof"));
    }
}
