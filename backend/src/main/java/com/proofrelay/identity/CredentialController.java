package com.proofrelay.identity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
public class CredentialController {
    private final CredentialService credentials;
    private final RecoveryCodeService recovery;
    public CredentialController(CredentialService credentials,RecoveryCodeService recovery){this.credentials=credentials;this.recovery=recovery;}
    public record RecoveryRequest(String currentPassword){}
    @GetMapping("/recovery-code")
    public RecoveryCodeService.Status recoveryStatus(Authentication authentication){return recovery.status(authentication.getName());}
    @PostMapping("/recovery-code")
    public org.springframework.http.ResponseEntity<RecoveryCodeService.Issued> issueRecovery(@RequestBody RecoveryRequest body,Authentication authentication){
        return org.springframework.http.ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(recovery.issue(authentication.getName(),body.currentPassword()));
    }
    public record PasswordChange(String currentPassword,String newPassword){}
    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@RequestBody PasswordChange body,Authentication authentication,
            HttpServletRequest request,HttpServletResponse response){
        credentials.changePassword(authentication.getName(),body.currentPassword(),body.newPassword());
        new SecurityContextLogoutHandler().logout(request,response,authentication);
    }
}
