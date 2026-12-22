package com.proofrelay.identity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.util.HtmlUtils;
@RestController
public class LoginController {
 @GetMapping(value="/login",produces="text/html")
 public String login(jakarta.servlet.http.HttpServletRequest request,@RequestParam(name="error",required=false) String error,@RequestParam(name="passwordChanged",required=false) String passwordChanged){
 CsrfToken csrf=(CsrfToken)request.getAttribute(CsrfToken.class.getName());
 return """
 <!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Sign in | ProofRelay</title><style>
 *{box-sizing:border-box}body{margin:0;background:#f1f0ed;color:#242329;font:16px system-ui}main{max-width:440px;margin:10vh auto;padding:28px}a{color:#59405e}h1{font-size:34px;letter-spacing:-.04em}label{display:block;margin:20px 0 8px;font-size:14px;font-weight:600}input,button{width:100%%;padding:13px;border:1px solid #d8d4d7;border-radius:6px;font:inherit}button{margin-top:24px;background:#59405e;color:white;border:0;font-weight:600;cursor:pointer}p{line-height:1.6}input:focus-visible,button:focus-visible,a:focus-visible{outline:3px solid #59405e;outline-offset:3px}.error{color:#9b332a}</style></head><body><main><a href="/">ProofRelay</a><h1>Sign in to your workspace</h1><p>Access your organization's operational workspace.</p>%s<form method="post" action="/login"><input type="hidden" name="%s" value="%s"><label for="email">Work email</label><input id="email" name="username" type="email" autocomplete="username" required><label for="password">Password</label><input id="password" name="password" type="password" autocomplete="current-password" required><button>Sign in</button></form><p>Need access? Contact your organization administrator.</p></main></body></html>
 """.formatted(error!=null?"<p class=\"error\" role=\"alert\">Sign-in failed. Check your credentials and try again.</p>":passwordChanged!=null?"<p role=\"status\">Password changed. Sign in using your new password.</p>":"",HtmlUtils.htmlEscape(csrf.getParameterName()),HtmlUtils.htmlEscape(csrf.getToken()));
 }
}
