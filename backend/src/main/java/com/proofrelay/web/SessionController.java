package com.proofrelay.web;
import com.proofrelay.identity.AccountPrincipal;
import org.springframework.security.core.Authentication;
import java.util.Map;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/session")
public class SessionController {
 @GetMapping public Map<String,Object> session(Authentication principal,CsrfToken csrf){
 return Map.of("email",principal.getName(),"csrfToken",csrf.getToken(),"csrfHeader",csrf.getHeaderName(),"passwordChangeRequired",principal.getPrincipal() instanceof AccountPrincipal account && account.passwordChangeRequired());
 }
}
