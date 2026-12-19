package com.proofrelay.web;
import java.security.Principal;
import java.util.Map;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/session")
public class SessionController {
 @GetMapping public Map<String,String> session(Principal principal,CsrfToken csrf){
 return Map.of("email",principal.getName(),"csrfToken",csrf.getToken(),"csrfHeader",csrf.getHeaderName());
 }
}
