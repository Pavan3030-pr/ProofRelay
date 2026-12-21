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
 @Bean UserDetailsService users(JdbcTemplate jdbc){return email->jdbc.query("select email,password_hash,enabled from account where email=?", (rs,n)->User.withUsername(rs.getString(1)).password(rs.getString(2)).disabled(!rs.getBoolean(3)).roles("USER").build(),email).stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Unknown account"));}
 @Bean SecurityFilterChain security(HttpSecurity http)throws Exception{
 return http.authorizeHttpRequests(a->a.requestMatchers("/api/health","/","/index.html","/assets/**").permitAll().anyRequest().authenticated()).formLogin(form->form.loginPage("/login").permitAll().defaultSuccessUrl("/",true)).logout(logout->logout.logoutSuccessUrl("/")).sessionManagement(session->session.sessionFixation().changeSessionId()).httpBasic(org.springframework.security.config.Customizer.withDefaults()).exceptionHandling(errors->errors.defaultAuthenticationEntryPointFor(new org.springframework.security.web.authentication.HttpStatusEntryPoint(org.springframework.http.HttpStatus.UNAUTHORIZED),new org.springframework.security.web.util.matcher.AntPathRequestMatcher("/api/**"))).build();
 }
}