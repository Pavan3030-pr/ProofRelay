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
    public CredentialController(CredentialService credentials){this.credentials=credentials;}
    public record PasswordChange(String currentPassword,String newPassword){}
    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@RequestBody PasswordChange body,Authentication authentication,
            HttpServletRequest request,HttpServletResponse response){
        credentials.changePassword(authentication.getName(),body.currentPassword(),body.newPassword());
        new SecurityContextLogoutHandler().logout(request,response,authentication);
    }
}
