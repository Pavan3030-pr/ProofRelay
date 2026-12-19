package com.proofrelay.web;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.core.annotation.Order;
import org.springframework.core.Ordered;
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestTracingFilter extends OncePerRequestFilter {
 private static final Logger LOG=LoggerFactory.getLogger(RequestTracingFilter.class);
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
 String id=UUID.randomUUID().toString();
 long start=System.nanoTime();
 res.setHeader("X-Request-ID",id);
 MDC.put("requestId",id);
 try{chain.doFilter(req,res);}
 finally{
 LOG.info("requestId={} method={} status={} durationMs={}",id,req.getMethod(),res.getStatus(),(System.nanoTime()-start)/1_000_000);
 MDC.remove("requestId");
 }
 }
}
