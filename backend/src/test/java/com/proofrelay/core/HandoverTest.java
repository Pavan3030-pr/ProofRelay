package com.proofrelay.core;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class HandoverTest{
 Handover draft(){return Handover.draft("alice","bob",List.of(new Handover.Requirement("photo","Photo")));}
 @Test void missingBlocksOffer(){assertThrows(IllegalStateException.class,()->draft().offer("alice"));}
 @Test void transferRequiresAcceptance(){var offered=draft().attach("alice","photo","a".repeat(64)).offer("alice");assertEquals("alice",offered.owner());assertThrows(SecurityException.class,()->offered.accept("alice"));assertEquals("bob",offered.accept("bob").owner());}
 @Test void returnClearsEvidence(){var returned=draft().attach("alice","photo","a".repeat(64)).offer("alice").returnForChanges("bob");assertEquals(List.of("photo"),returned.missingRequirements());}
}