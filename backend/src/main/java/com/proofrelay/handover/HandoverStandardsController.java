package com.proofrelay.handover;

import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organizations/{org}/handover-standards")
public class HandoverStandardsController {
    private final HandoverStandards standards;
    public HandoverStandardsController(HandoverStandards standards){this.standards=standards;}
    public record StandardDraft(String name,String description,List<String> requirements) {}
    @GetMapping
    public List<HandoverStandards.Standard> list(@PathVariable UUID org,Principal principal,@RequestParam(defaultValue="false") boolean includeArchived) {
        return standards.list(org,principal.getName(),includeArchived);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public HandoverStandards.Standard create(@PathVariable UUID org,Principal principal,@RequestBody StandardDraft draft) {
        return standards.create(org,principal.getName(),draft.name(),draft.description()==null?"":draft.description(),draft.requirements());
    }
    @PostMapping("/{id}/archive") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@PathVariable UUID org,@PathVariable UUID id,Principal principal) {
        standards.archive(org,principal.getName(),id);
    }
}
