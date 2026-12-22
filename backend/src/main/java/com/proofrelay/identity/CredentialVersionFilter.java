package com.proofrelay.identity;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

/** Reject previously authenticated sessions after credentials change or an account is disabled. */
final class CredentialVersionFilter extends OncePerRequestFilter {
    private final JdbcTemplate jdbc;
    CredentialVersionFilter(JdbcTemplate jdbc){this.jdbc=jdbc;}
    private static String path(HttpServletRequest request){return request.getRequestURI().substring(request.getContextPath().length());}
    @Override protected boolean shouldNotFilter(HttpServletRequest request){
        return path(request).startsWith("/assets/") || path(request).startsWith("/fonts/") || path(request).equals("/api/health") || path(request).equals("/api/ready");
    }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,
            FilterChain chain)throws ServletException,IOException{
        var authentication=SecurityContextHolder.getContext().getAuthentication();
        if(authentication!=null && authentication.isAuthenticated() && authentication.getPrincipal() instanceof AccountPrincipal account){
            var versions=jdbc.query("select credential_version from account where email=? and enabled and (not password_change_required or temporary_password_expires_at>now())",
                (rs,n)->rs.getLong(1),account.getUsername());
            if(versions.size()!=1 || versions.getFirst()!=account.credentialVersion()){
                new SecurityContextLogoutHandler().logout(request,response,authentication);
                if(path(request).startsWith("/api/")){
                    response.setStatus(401);
                    response.setHeader("Cache-Control","no-store");
                    response.setContentType("application/problem+json");
                    response.getWriter().write("{\"status\":401,\"detail\":\"Your session has expired. Sign in again.\"}");
                }else response.sendRedirect("/");
                return;
            }
            if(account.passwordChangeRequired() && !java.util.Set.of("/","/index.html","/login","/logout","/api/session","/api/account/password").contains(path(request))){
                response.setStatus(403);
                response.setHeader("Cache-Control","no-store");
                response.setContentType("application/problem+json");
                response.getWriter().write("{\"status\":403,\"detail\":\"Change your temporary password before accessing your workspace.\"}");
                return;
            }
        }
        chain.doFilter(request,response);
    }
}
