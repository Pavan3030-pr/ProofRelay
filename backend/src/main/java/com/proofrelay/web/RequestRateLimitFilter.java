package com.proofrelay.web;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.LinkedHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.core.annotation.Order;
@Component
@Order(-110)
public class RequestRateLimitFilter extends OncePerRequestFilter {
 private record Window(long minute,int count){}
 private final LinkedHashMap<String,Window> windows=new LinkedHashMap<>(16,.75f,true);
 synchronized boolean allow(String key,long minute,int limit){
 windows.entrySet().removeIf(e->e.getValue().minute()!=minute);
 Window old=windows.get(key);
 if(old==null && windows.size()>=10000)return false;
 if(old!=null && old.count()>=limit)return false;
 windows.put(key,new Window(minute,old==null?1:old.count()+1));
 return true;
 }
 static boolean credentialAttempt(HttpServletRequest req){
 String authorization=req.getHeader("Authorization");
 return ((req.getServletPath().equals("/login") || req.getServletPath().equals("/api/account/password") || req.getServletPath().matches("/api/organizations/[^/]+/members/[^/]+/password-reset")) && req.getMethod().equals("POST")) || (authorization!=null&&authorization.regionMatches(true,0,"Basic ",0,6));
 }
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
 boolean login=credentialAttempt(req);
 boolean api=req.getServletPath().startsWith("/api/") && !req.getServletPath().equals("/api/health");
 if((login||api)&&!allow(req.getRemoteAddr()+":"+login,System.currentTimeMillis()/60000,login?20:300)){
 res.setStatus(429);res.setHeader("Retry-After","60");res.setContentType("application/problem+json");
 res.getWriter().write("{\"status\":429,\"title\":\"Too Many Requests\"}");return;
 }
 chain.doFilter(req,res);
 }
}
