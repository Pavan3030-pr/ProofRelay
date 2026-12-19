package com.proofrelay.web;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RequestRateLimitFilterTest {
 @Test void limitsAndResets(){
 var filter=new RequestRateLimitFilter();
 assertTrue(filter.allow("a",1,2));
 assertTrue(filter.allow("a",1,2));
 assertFalse(filter.allow("a",1,2));
 assertTrue(filter.allow("b",1,2));
 assertTrue(filter.allow("a",2,2));
 }
}
