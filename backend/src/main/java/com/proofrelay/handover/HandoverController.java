package com.proofrelay.handover;

import java.security.Principal;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/organizations/{organization}/handovers")
public class HandoverController {
    private final HandoverQueryService service;
    private final HandoverWorkflowService workflow;
    public HandoverController(HandoverQueryService service,HandoverWorkflowService workflow){this.service=service;this.workflow=workflow;}
    public record Draft(String title,String receiver,List<String> requirements,OffsetDateTime acceptanceTarget,UUID standardId,String site,String workContext){}
    public record Action(Long version,String action,String reason){}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Map<String,UUID> create(@PathVariable("organization") UUID organization,Principal principal,@RequestBody Draft draft){
        return Map.of("id",service.create(organization,principal.getName(),draft.title(),draft.receiver(),draft.requirements(),draft.acceptanceTarget(),draft.standardId(),draft.site(),draft.workContext()));
    }
    @GetMapping public List<HandoverQueryService.Summary> list(@PathVariable("organization") UUID organization,Principal principal){
        return service.list(organization,principal.getName());
    }
    @GetMapping("/register")
    public HandoverQueryService.RegisterPage register(@PathVariable("organization") UUID org,Principal principal,
            @RequestParam(defaultValue="all") String queue,@RequestParam(defaultValue="ALL") String status,
            @RequestParam(defaultValue="") String search,@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="25") int size,@RequestParam(defaultValue="ALL") String deadline){
        return service.register(org,principal.getName(),queue,status,search,page,size,deadline);
    }

    @GetMapping("/register/export")
    public ResponseEntity<String> exportRegister(@PathVariable("organization") UUID org,Principal principal,
            @RequestParam(defaultValue="all") String queue,@RequestParam(defaultValue="ALL") String status,
            @RequestParam(defaultValue="") String search,@RequestParam(defaultValue="ALL") String deadline){
        return ResponseEntity.ok().contentType(new MediaType("text","csv",java.nio.charset.StandardCharsets.UTF_8))
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("proofrelay-handover-register.csv").build().toString())
            .header("X-Content-Type-Options","nosniff").cacheControl(CacheControl.noStore())
            .body(service.exportRegister(org,principal.getName(),queue,status,search,deadline));
    }
    @GetMapping("/{id}")
    public HandoverWorkflowService.Detail detail(@PathVariable("organization") UUID org,@PathVariable("id") UUID id,Principal principal){
        return workflow.detail(org,id,principal.getName());
    }
    @PostMapping(path="/{id}/requirements/{requirement}/evidence", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public HandoverWorkflowService.Detail attach(@PathVariable("organization") UUID org,@PathVariable("id") UUID id,
        @PathVariable("requirement") UUID requirement,Principal principal,@RequestParam("version") long version,
        @RequestParam("file") MultipartFile file) throws java.io.IOException {
        return workflow.attach(org,id,requirement,principal.getName(),version,file.getOriginalFilename(),file.getBytes());
    }
    @PostMapping("/{id}/actions")
    public HandoverWorkflowService.Detail act(@PathVariable("organization") UUID org,@PathVariable("id") UUID id,Principal principal,@RequestBody Action body){
        if(body.version()==null||body.version()<0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A record version is required.");
        return workflow.act(org,id,principal.getName(),body.version(),body.action(),body.reason());
    }
    @GetMapping("/{id}/receipt")
    public ResponseEntity<String> receipt(@PathVariable("organization") UUID org,@PathVariable("id") UUID id,Principal principal){
        return ResponseEntity.ok().contentType(new MediaType("text","plain",java.nio.charset.StandardCharsets.UTF_8))
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("proofrelay-acceptance-"+id+".txt").build().toString())
            .header("X-Content-Type-Options","nosniff").cacheControl(CacheControl.noStore()).body(workflow.receipt(org,id,principal.getName()));
    }
    @GetMapping("/{id}/evidence/{evidence}")
    public ResponseEntity<byte[]> download(@PathVariable("organization") UUID org,@PathVariable("id") UUID id,@PathVariable("evidence") UUID evidence,Principal principal){
        var file=workflow.download(org,id,evidence,principal.getName());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(file.filename()).build().toString())
            .header("X-Content-Type-Options","nosniff").header("X-Evidence-SHA256",file.digest()).cacheControl(CacheControl.noStore()).body(file.content());
    }
}
