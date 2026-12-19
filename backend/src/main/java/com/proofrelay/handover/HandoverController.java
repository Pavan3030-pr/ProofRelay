package com.proofrelay.handover;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/organizations/{organization}/handovers")
public class HandoverController {
 private final HandoverQueryService service;
 public HandoverController(HandoverQueryService service){this.service=service;}
 @GetMapping public List<HandoverQueryService.Summary> list(@PathVariable("organization") UUID organization,Principal principal){return service.list(organization,principal.getName());}
}
