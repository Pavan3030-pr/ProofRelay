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
 @Bean UserDetailsService users(JdbcTemplate jdbc){return email->jdbc.query("select email,password_hash,enabled and (not password_change_required or temporary_password_expires_at>now()),credential_version,password_change_required from account where email=?", (rs,n)->new AccountPrincipal(rs.getString(1),rs.getString(2),rs.getBoolean(3),rs.getLong(4),rs.getBoolean(5)),email).stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Unknown account"));}
 @Bean SecurityFilterChain security(HttpSecurity http,JdbcTemplate jdbc)throws Exception{
 return http.authorizeHttpRequests(a->a.requestMatchers("/api/health","/","/index.html","/assets/**","/fonts/**","/login").permitAll().anyRequest().authenticated()).formLogin(form->form.loginPage("/login").permitAll().defaultSuccessUrl("/",true)).logout(logout->logout.logoutSuccessUrl("/")).sessionManagement(session->session.sessionFixation().changeSessionId()).httpBasic(org.springframework.security.config.Customizer.withDefaults()).addFilterAfter(new CredentialVersionFilter(jdbc),org.springframework.security.web.authentication.www.BasicAuthenticationFilter.class).exceptionHandling(errors->errors.defaultAuthenticationEntryPointFor(new org.springframework.security.web.authentication.HttpStatusEntryPoint(org.springframework.http.HttpStatus.UNAUTHORIZED),new org.springframework.security.web.util.matcher.AntPathRequestMatcher("/api/**"))).build();
 }
}