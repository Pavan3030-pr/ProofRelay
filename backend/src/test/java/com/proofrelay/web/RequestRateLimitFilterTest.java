package com.proofrelay.web;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RequestRateLimitFilterTest {
 @Test void classifiesBasicAndFormCredentials(){
 var api=new org.springframework.mock.web.MockHttpServletRequest("GET","/api/session");
 api.setServletPath("/api/session");
 assertFalse(RequestRateLimitFilter.credentialAttempt(api));
 api.addHeader("Authorization","bAsIc dummy");
 assertTrue(RequestRateLimitFilter.credentialAttempt(api));
 var login=new org.springframework.mock.web.MockHttpServletRequest("POST","/login");
 login.setServletPath("/login");
 assertTrue(RequestRateLimitFilter.credentialAttempt(login));
 }
 @Test void publicRegistrationHasIndependentRateLimit() throws Exception {
  var filter=new RequestRateLimitFilter();
  for(int i=0;i<6;i++){
   var request=new org.springframework.mock.web.MockHttpServletRequest("POST","/signup");
   request.setServletPath("/signup");
   var response=new org.springframework.mock.web.MockHttpServletResponse();
   filter.doFilter(request,response,(req,res)->{});
   assertEquals(i<5?200:429,response.getStatus());
   if(i==5){assertEquals("60",response.getHeader("Retry-After"));assertTrue(response.getContentAsString().contains("Too many registration attempts"));}
  }
 }
 @Test void limitsAndResets(){
 var filter=new RequestRateLimitFilter();
 assertTrue(filter.allow("a",1,2));
 assertTrue(filter.allow("a",1,2));
 assertFalse(filter.allow("a",1,2));
 assertTrue(filter.allow("b",1,2));
 assertTrue(filter.allow("a",2,2));
 }
}
