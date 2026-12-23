package com.proofrelay.identity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.HtmlUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import java.net.URI;
import java.security.Principal;
import org.springframework.dao.DuplicateKeyException;
@RestController
public class LoginController {
 private final SignupService signup;
 private final RecoveryCodeService recovery;
 private final com.proofrelay.organization.InvitationService invitations;
 public LoginController(SignupService signup,RecoveryCodeService recovery,com.proofrelay.organization.InvitationService invitations){this.signup=signup;this.recovery=recovery;this.invitations=invitations;}
 @GetMapping(value="/login",produces="text/html")
 public String login(jakarta.servlet.http.HttpServletRequest request,@RequestParam(name="error",required=false) String error,@RequestParam(name="passwordChanged",required=false) String passwordChanged,@RequestParam(name="registered",required=false) String registered,@RequestParam(name="joined",required=false) String joined){
  CsrfToken csrf=(CsrfToken)request.getAttribute(CsrfToken.class.getName());
  String message=error!=null?alert("Sign-in failed. Check your credentials and try again."):passwordChanged!=null?"<p role=\"status\">Password changed. Sign in using your new password.</p>":joined!=null?"<p role=\"status\">Invitation accepted. Sign in with your new password.</p>":registered!=null?"<p role=\"status\">Workspace created. Sign in with the email and password you just chose.</p>":"";
  return page("Sign in", "New team? <a href=\"/signup\">Create an account</a>", """
   <p class="eyebrow">Your organization</p><h1>Sign in to your workspace</h1><p class="intro">Access your handovers, evidence and decisions.</p>%s
   <form method="post" action="/login">%s<label for="email">Work email</label><input id="email" name="username" type="email" autocomplete="username" required maxlength="254"><label for="password">Password</label><input id="password" name="password" type="password" autocomplete="current-password" required><button>Sign in</button></form>
   <p class="help"><a href="/recover">Recover your account</a> with your saved recovery code.<br>New organization? <a href="/signup">Create your workspace</a>.<br>Joining an existing team? <a href="/join">Use an invitation code</a>.</p>
   """.formatted(message,hidden(csrf)));
 }
 @GetMapping(value="/signup",produces="text/html")
 public ResponseEntity<String> signupForm(jakarta.servlet.http.HttpServletRequest request,Principal principal){
  if(principal!=null)return redirect("/");
  return ResponseEntity.ok().body(signupPage(request,"","",""));
 }
 @PostMapping(value="/signup",produces="text/html")
 public ResponseEntity<String> register(jakarta.servlet.http.HttpServletRequest request,Principal principal,
      @RequestParam(defaultValue="") String organization,@RequestParam(defaultValue="") String email,
      @RequestParam(defaultValue="") String password,@RequestParam(defaultValue="") String confirmation){
  if(principal!=null)return redirect("/");
  try{
   signup.register(organization,email,password,confirmation);
   return redirect("/login?registered=1");
  }catch(IllegalArgumentException e){
   return ResponseEntity.badRequest().body(signupPage(request,organization,email,alert("Enter a valid workspace name and email. Passwords must match and contain at least 12 characters and at most 72 UTF-8 bytes.")));
  }catch(DuplicateKeyException e){
   return ResponseEntity.status(HttpStatus.CONFLICT).body(signupPage(request,organization,email,alert("We couldn't create an account with these details. If you already have access, sign in or contact your administrator.")));
  }catch(SignupService.CapacityReached e){
   return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(signupPage(request,organization,email,alert("New workspace registration is currently unavailable. You can still sign in or explore the public preview.")));
  }
 }
 @GetMapping(value="/recover",produces="text/html")
 public ResponseEntity<String> recoveryForm(jakarta.servlet.http.HttpServletRequest request,Principal principal){
  if(principal!=null)return redirect("/");
  return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(recoveryPage(request,"",""));
 }
 @PostMapping(value="/recover",produces="text/html")
 public ResponseEntity<String> recover(jakarta.servlet.http.HttpServletRequest request,Principal principal,
    @RequestParam(defaultValue="") String email,@RequestParam(defaultValue="") String code,
    @RequestParam(defaultValue="") String password,@RequestParam(defaultValue="") String confirmation){
  if(principal!=null)return redirect("/");
  try{
   recovery.recover(email,code,password,confirmation);
   return redirect("/login?passwordChanged=1");
  }catch(org.springframework.web.server.ResponseStatusException e){
   return ResponseEntity.badRequest().cacheControl(org.springframework.http.CacheControl.noStore()).body(recoveryPage(request,email,alert(e.getReason())));
  }
 }
 private static String recoveryPage(jakarta.servlet.http.HttpServletRequest request,String email,String message){
  CsrfToken csrf=(CsrfToken)request.getAttribute(CsrfToken.class.getName());
  return page("Recover account","<a href=\"/login\">Back to sign in</a>", """
   <p class="eyebrow">Account security</p><h1>Recover your account</h1><p class="intro">Use the one-time recovery code you saved in Account security. Your other sessions will be signed out.</p>%s
   <form method="post" action="/recover">%s
    <label for="email">Work email</label><input id="email" name="email" type="email" autocomplete="username" required maxlength="254" value="%s">
    <label for="code">Recovery code</label><input id="code" name="code" autocomplete="off" autocapitalize="none" spellcheck="false" type="password" required maxlength="43">
    <label for="password">New password</label><input id="password" name="password" type="password" autocomplete="new-password" required minlength="12" maxlength="72">
    <p class="field-note">At least 12 characters, up to 72 UTF-8 bytes.</p>
    <label for="confirmation">Confirm new password</label><input id="confirmation" name="confirmation" type="password" autocomplete="new-password" required minlength="12" maxlength="72">
    <button>Reset password</button>
   </form><p class="help">No recovery code? Contact your organization administrator. ProofRelay does not send password reset emails.</p>
   """.formatted(message,hidden(csrf),HtmlUtils.htmlEscape(email.substring(0,Math.min(254,email.length())))));
 }
 @GetMapping(value="/join",produces="text/html")
 public ResponseEntity<String> joinForm(jakarta.servlet.http.HttpServletRequest request,Principal principal){
  if(principal!=null)return redirect("/");
  return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(joinPage(request,"",""));
 }
 @PostMapping(value="/join",produces="text/html")
 public ResponseEntity<String> join(jakarta.servlet.http.HttpServletRequest request,Principal principal,
    @RequestParam(defaultValue="") String email,@RequestParam(defaultValue="") String code,
    @RequestParam(defaultValue="") String password,@RequestParam(defaultValue="") String confirmation){
  if(principal!=null)return redirect("/");
  try{
   invitations.accept(email,code,password,confirmation);
   return redirect("/login?joined=1");
  }catch(org.springframework.web.server.ResponseStatusException e){
   return ResponseEntity.badRequest().cacheControl(org.springframework.http.CacheControl.noStore()).body(joinPage(request,email,alert(e.getReason())));
  }
 }
 private static String joinPage(jakarta.servlet.http.HttpServletRequest request,String email,String message){
  CsrfToken csrf=(CsrfToken)request.getAttribute(CsrfToken.class.getName());
  return page("Join workspace","<a href=\"/login\">Back to sign in</a>", """
   <p class="eyebrow">Team invitation</p><h1>Join your workspace</h1><p class="intro">Enter the invitation code shared privately by your administrator. Choose a password only you know.</p>%s
   <form method="post" action="/join">%s
    <label for="email">Invited work email</label><input id="email" name="email" type="email" autocomplete="username" required maxlength="254" value="%s">
    <label for="code">Invitation code</label><input id="code" name="code" autocomplete="off" autocapitalize="none" spellcheck="false" type="password" required maxlength="43">
    <label for="password">Password</label><input id="password" name="password" type="password" autocomplete="new-password" required minlength="12" maxlength="72">
    <p class="field-note">At least 12 characters, up to 72 UTF-8 bytes.</p>
    <label for="confirmation">Confirm password</label><input id="confirmation" name="confirmation" type="password" autocomplete="new-password" required minlength="12" maxlength="72">
    <button>Join workspace</button>
   </form><p class="help">Invitation codes are single-use and expire after 48 hours. If yours no longer works, request a replacement from your administrator.</p>
   """.formatted(message,hidden(csrf),HtmlUtils.htmlEscape(email.substring(0,Math.min(254,email.length())))));
 }
 private static ResponseEntity<String> redirect(String location){return ResponseEntity.status(HttpStatus.SEE_OTHER).location(URI.create(location)).build();}
 private static String alert(String message){return "<p class=\"error\" role=\"alert\">"+HtmlUtils.htmlEscape(message)+"</p>";}
 private static String hidden(CsrfToken csrf){return "<input type=\"hidden\" name=\""+HtmlUtils.htmlEscape(csrf.getParameterName())+"\" value=\""+HtmlUtils.htmlEscape(csrf.getToken())+"\">";}
 private static String signupPage(jakarta.servlet.http.HttpServletRequest request,String organization,String email,String message){
  CsrfToken csrf=(CsrfToken)request.getAttribute(CsrfToken.class.getName());
  // Retain non-secret inputs on validation failure, capped and HTML-escaped.
  return page("Create account","Already registered? <a href=\"/login\">Sign in</a>", """
   <p class="eyebrow">Get started</p><h1>Create your workspace</h1><p class="intro">Set up a private ProofRelay workspace. You will be its administrator.</p>%s
   <form method="post" action="/signup">%s
    <label for="organization">Workspace name</label><input id="organization" name="organization" autocomplete="organization" required maxlength="160" value="%s" placeholder="e.g. Riverside Maintenance">
    <label for="email">Work email</label><input id="email" name="email" type="email" autocomplete="username" required maxlength="254" value="%s" aria-describedby="email-note"><p class="field-note" id="email-note">Used for sign-in; email ownership is not verified in this demo.</p>
    <label for="password">Password</label><input id="password" name="password" type="password" autocomplete="new-password" required minlength="12" maxlength="72" aria-describedby="password-note"><p class="field-note" id="password-note">At least 12 characters, up to 72 UTF-8 bytes. After signing in, set up a recovery code in Account security.</p>
    <label for="confirmation">Confirm password</label><input id="confirmation" name="confirmation" type="password" autocomplete="new-password" required minlength="12" maxlength="72">
    <button>Create account</button>
   </form><p class="help">Already have an account? <a href="/login">Sign in</a>.<br>Joining an existing team? <a href="/join">Use an invitation code</a>. Use only non-confidential demonstration data.</p>
   """.formatted(message,hidden(csrf),HtmlUtils.htmlEscape(organization.substring(0,Math.min(160,organization.length()))),HtmlUtils.htmlEscape(email.substring(0,Math.min(254,email.length())))));
 }
 private static String page(String title,String headerLink,String body){
 return """
 <!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>%s | ProofRelay</title><style>
 @font-face{font-family:DM Sans;src:url('/fonts/dm-sans-regular.ttf') format('truetype');font-weight:400;font-display:swap}
 @font-face{font-family:DM Sans;src:url('/fonts/dm-sans-bold.ttf') format('truetype');font-weight:700;font-display:swap}
 @font-face{font-family:Fraunces;src:url('/fonts/fraunces-italic.ttf') format('truetype');font-style:italic;font-display:swap}
 *{box-sizing:border-box}body{margin:0;background:#fffdf8;color:#222927;font:16px/1.5 'DM Sans',system-ui,sans-serif}h1,h2,p{margin:0}h1,h2{line-height:1.1;letter-spacing:-.045em}a{color:#a23a28;text-underline-offset:3px}header{min-height:76px;border-bottom:1px solid #dddcd4;padding:15px max(24px,calc((100vw - 1200px)/2));display:flex;align-items:center;justify-content:space-between;gap:16px}.brand{display:inline-flex;gap:9px;align-items:center;text-decoration:none;font-size:23px;font-weight:700;letter-spacing:-.065em;color:#222927}.mark{display:grid;place-items:center;width:36px;height:36px;border-radius:11px;background:#a23a28;color:white;letter-spacing:0;font-size:24px}.back{font-weight:700;font-size:14px}main{max-width:1200px;margin:0 auto;padding:60px 24px;display:grid;grid-template-columns:1fr 1fr;align-items:center;gap:70px}.form-panel{max-width:450px;width:100%%;padding:15px 0;margin:auto}.eyebrow{font-size:12px;font-weight:700;letter-spacing:.09em;text-transform:uppercase;color:#a23a28;margin-bottom:13px}h1{font-size:clamp(34px,4vw,48px)}.intro{color:#646961;margin-top:16px}form{margin:28px 0}label{display:block;margin:18px 0 7px;font-weight:700;font-size:14px}input,button{width:100%%;min-height:48px;padding:12px;border:1px solid #bcbeb7;border-radius:8px;font:inherit;color:inherit;background:#fffefa}button{margin-top:24px;background:#a23a28;color:white;border-color:#a23a28;font-weight:700;cursor:pointer}button:hover{background:#812b1e}a:focus-visible,button:focus-visible,input:focus-visible{outline:3px solid #a23a28;outline-offset:3px}.error{color:#913025;background:#f4e0d7;border-radius:8px;padding:12px;margin-top:16px}[role=status]{color:#205c45;background:#dfeee3;border-radius:8px;padding:12px;margin-top:16px}.field-note{font-size:13px;color:#646961;margin-top:6px}.help{color:#646961;font-size:14px;border-top:1px solid #dddcd4;padding-top:18px}.illustration{background:#eee2d1;border:1px solid #d6c9b4;border-radius:20px;min-height:510px;padding:44px 34px;display:flex;flex-direction:column;justify-content:center}.illustration h2{font-size:clamp(38px,4.8vw,61px)}.illustration h2 em{font-family:Fraunces,Georgia,serif;color:#a23a28;font-weight:400}.illustration>p{color:#595346;margin-top:18px}.checkpoint{background:#fffdf8;border:1px solid #d6c9b4;border-radius:10px;margin-top:30px;padding:20px}.checkpoint strong{font-size:15px}.checkpoint ol{padding:0;margin:15px 0 0;list-style:none}.checkpoint li{display:flex;align-items:center;gap:12px;padding:12px 0;border-top:1px solid #dddcd4;font-size:14px}.step{display:grid;place-items:center;width:28px;height:28px;border-radius:6px;background:#f4e7df;color:#a23a28;font-weight:700;flex:none}.checkpoint small{display:block;color:#646961}.footer{max-width:1200px;padding:20px 24px;margin:auto;border-top:1px solid #dddcd4;color:#646961;font-size:13px}@media(max-width:850px){main{gap:30px;padding:35px 24px}.illustration{padding:28px 22px;min-height:440px}}@media(max-width:650px){header{min-height:65px}.brand{font-size:21px}.back{font-size:12px}main{display:block;padding:30px 20px}.form-panel{padding:0}.illustration{margin:40px auto 0;max-width:450px;min-height:0}.illustration h2{font-size:36px}.footer{margin:0 20px;padding:15px 0}}
 </style></head><body><header><a class="brand" href="/" aria-label="ProofRelay home"><svg width="36" height="36" viewBox="0 0 36 36" fill="none" aria-hidden="true"><rect width="36" height="36" rx="11" fill="#a23a28"/><path d="M8 13h15m-4-4 4 4-4 4M28 23H13m4-4-4 4 4 4" stroke="#fffdf9" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/></svg>ProofRelay</a><span class="back">%s</span></header><main><section class="form-panel">%s</section><aside class="illustration"><h2>Good work.<br><em>Clear ownership.</em></h2><p>One reliable record from maintenance to the next responsible team.</p><div class="checkpoint"><strong>Every handover has a checkpoint.</strong><ol><li><span class="step" aria-hidden="true">1</span><div>Attach evidence<small>Prepare the proof the receiver needs.</small></div></li><li><span class="step" aria-hidden="true">2</span><div>Review the transfer<small>Accept or request corrections.</small></div></li><li><span class="step" aria-hidden="true">3</span><div>Record ownership<small>Keep the decision and evidence history.</small></div></li></ol></div></aside></main><footer class="footer">ProofRelay · Evidence-backed operational handovers</footer></body></html>
 """.formatted(title,headerLink,body);
 }
}
