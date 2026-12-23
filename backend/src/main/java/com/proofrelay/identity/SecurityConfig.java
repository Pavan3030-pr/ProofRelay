package com.proofrelay.identity;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.*;
import org.springframework.jdbc.core.JdbcTemplate;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
 @Bean UserDetailsService users(JdbcTemplate jdbc){return email->jdbc.query("select email,password_hash,enabled and (not password_change_required or temporary_password_expires_at>now()),credential_version,password_change_required from account where email=?", (rs,n)->new AccountPrincipal(rs.getString(1),rs.getString(2),rs.getBoolean(3),rs.getLong(4),rs.getBoolean(5)),email.strip().toLowerCase(java.util.Locale.ROOT)).stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Unknown account"));}
 // A public frontend can proxy these routes without sharing the backend hostname.
 // Fixed relative redirects preserve the browser's origin and host-only session.
 private static void redirect(jakarta.servlet.http.HttpServletResponse response,String path) {
  response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_FOUND);
  response.setHeader("Location",path);
 }
 @Bean SecurityFilterChain security(HttpSecurity http,JdbcTemplate jdbc)throws Exception{
 return http.headers(headers->headers
  .contentSecurityPolicy(csp->csp.policyDirectives("default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; font-src 'self'; connect-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'"))
  .referrerPolicy(referrer->referrer.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
  .addHeaderWriter(new org.springframework.security.web.header.writers.StaticHeadersWriter("Permissions-Policy","camera=(), microphone=(), geolocation=(), payment=()")))
  .authorizeHttpRequests(a->a.requestMatchers("/api/health","/api/ready","/","/index.html","/assets/**","/fonts/**","/login","/signup","/recover","/join").permitAll().anyRequest().authenticated()).formLogin(form->form.loginPage("/login").permitAll().successHandler((request,response,authentication)->{
    var session=request.getSession(false);
    if(session!=null)session.removeAttribute(org.springframework.security.web.WebAttributes.AUTHENTICATION_EXCEPTION);
    redirect(response,"/");
  }).failureHandler((request,response,exception)->redirect(response,"/login?error")))
  .logout(logout->logout.logoutSuccessHandler((request,response,authentication)->redirect(response,"/"))).sessionManagement(session->session.sessionFixation().changeSessionId()).httpBasic(org.springframework.security.config.Customizer.withDefaults()).addFilterAfter(new CredentialVersionFilter(jdbc),org.springframework.security.web.authentication.www.BasicAuthenticationFilter.class).exceptionHandling(errors->errors.defaultAuthenticationEntryPointFor(new org.springframework.security.web.authentication.HttpStatusEntryPoint(org.springframework.http.HttpStatus.UNAUTHORIZED),new org.springframework.security.web.util.matcher.AntPathRequestMatcher("/api/**"))).build();
 }
}