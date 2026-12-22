package com.proofrelay.organization;
import java.security.Principal;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {
 private final MembershipService memberships;
 private final MemberAdministration administration;
 public OrganizationController(MembershipService memberships,MemberAdministration administration){this.memberships=memberships;this.administration=administration;}
 @GetMapping("/{id}/membership")
 public Map<String,String> membership(@PathVariable UUID id,Principal principal){
 return Map.of("organizationId",id.toString(),"role",memberships.requireRole(id,principal.getName()));
 }
 @GetMapping
 public java.util.List<MembershipService.OrganizationSummary> organizations(Principal principal){return memberships.organizations(principal.getName());}
 @GetMapping("/{id}/participants")
 public java.util.List<MembershipService.Participant> participants(@PathVariable UUID id,Principal principal){return memberships.participants(id,principal.getName());}
 @GetMapping("/{id}/members")
 public java.util.List<MembershipService.MemberSummary> members(@PathVariable UUID id,Principal principal){return memberships.members(id,principal.getName());}
 public record NewMember(String email,String password,String role){}
 @PostMapping("/{id}/members")
 @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
 public Map<String,UUID> create(@PathVariable UUID id,Principal principal,@RequestBody NewMember member){
 return Map.of("accountId",administration.createMember(id,principal.getName(),member.email(),member.password(),member.role()));
 }
 @DeleteMapping("/{id}/members/{account}")
 @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
 public void remove(@PathVariable UUID id,@PathVariable UUID account,Principal principal){administration.removeMember(id,principal.getName(),account);}

 public record MemberRecovery(String currentPassword,String temporaryPassword){}
 @PostMapping("/{id}/members/{account}/password-reset")
 @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
 public void recover(@PathVariable UUID id,@PathVariable UUID account,Principal principal,@RequestBody MemberRecovery body){
  administration.resetMemberPassword(id,principal.getName(),account,body.currentPassword(),body.temporaryPassword());
 }
 @GetMapping("/{id}/recovery-history")
 public java.util.List<MemberAdministration.RecoveryEvent> recoveries(@PathVariable UUID id,Principal principal){
  return administration.recentRecoveries(id,principal.getName());
 }
}