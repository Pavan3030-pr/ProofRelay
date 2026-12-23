package com.proofrelay.organization;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;

@RestController
@RequestMapping("/api/organizations/{organization}/invitations")
public class InvitationController {
 private final InvitationService invitations;
 public InvitationController(InvitationService invitations){this.invitations=invitations;}
 public record NewInvitation(String email,String role){}
 @GetMapping
 public List<InvitationService.Invitation> list(@PathVariable UUID organization,Principal principal){return invitations.list(organization,principal.getName());}
 @PostMapping
 public ResponseEntity<InvitationService.Issued> issue(@PathVariable UUID organization,Principal principal,@RequestBody NewInvitation body){
  return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(invitations.issue(organization,principal.getName(),body.email(),body.role()));
 }
 @DeleteMapping("/{id}")
 @ResponseStatus(HttpStatus.NO_CONTENT)
 public void revoke(@PathVariable UUID organization,@PathVariable UUID id,Principal principal){invitations.revoke(organization,principal.getName(),id);}
}
