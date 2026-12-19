package com.proofrelay.handover;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/organizations/{organization}/handovers")
public class HandoverController {
 private final HandoverQueryService service;
 public HandoverController(HandoverQueryService service){this.service=service;}
 public record Draft(String title,String receiver,List<String> requirements){}
 @PostMapping @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
 public Map<String,UUID> create(@PathVariable("organization") UUID organization,Principal principal,@RequestBody Draft draft){return Map.of("id",service.create(organization,principal.getName(),draft.title(),draft.receiver(),draft.requirements()));}
 @GetMapping public List<HandoverQueryService.Summary> list(@PathVariable("organization") UUID organization,Principal principal){return service.list(organization,principal.getName());}
}
