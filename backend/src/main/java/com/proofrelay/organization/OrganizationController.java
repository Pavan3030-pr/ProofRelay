package com.proofrelay.organization;
import java.security.Principal;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {
 private final MembershipService memberships;
 public OrganizationController(MembershipService memberships){this.memberships=memberships;}
 @GetMapping("/{id}/membership")
 public Map<String,String> membership(@PathVariable UUID id,Principal principal){
 return Map.of("organizationId",id.toString(),"role",memberships.requireRole(id,principal.getName()));
 }
 @GetMapping
 public java.util.List<MembershipService.OrganizationSummary> organizations(Principal principal){return memberships.organizations(principal.getName());}
 @GetMapping("/{id}/members")
 public java.util.List<MembershipService.MemberSummary> members(@PathVariable UUID id,Principal principal){return memberships.members(id,principal.getName());}
}