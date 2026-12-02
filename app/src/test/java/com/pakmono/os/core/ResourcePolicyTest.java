package com.pakmono.os.core;
import org.junit.Test;
import static org.junit.Assert.*;
public class ResourcePolicyTest {
 @Test public void balanced(){ ResourcePolicy.Budget b=ResourcePolicy.evaluate(ResourcePolicy.Profile.BALANCED,8,8192,0,false,80,false,true); assertEquals(4,b.cpu); assertEquals(2048,b.ramMiB); assertEquals(30,b.fps); assertTrue(b.bootAllowed); }
 @Test public void saver(){ ResourcePolicy.Budget b=ResourcePolicy.evaluate(ResourcePolicy.Profile.PERFORMANCE,8,8192,0,true,80,false,true); assertEquals(2,b.cpu); assertEquals(20,b.fps); }
 @Test public void thermal(){ ResourcePolicy.Budget b=ResourcePolicy.evaluate(ResourcePolicy.Profile.PERFORMANCE,8,8192,4,false,80,true,true); assertFalse(b.bootAllowed); assertTrue(b.suspendRecommended); assertEquals(0,b.fps); }
 @Test public void lowMemory(){ assertFalse(ResourcePolicy.evaluate(ResourcePolicy.Profile.ECO,2,1500,0,false,80,false,true).bootAllowed); }
 @Test public void background(){ assertTrue(ResourcePolicy.evaluate(ResourcePolicy.Profile.BALANCED,8,8192,0,false,80,false,false).suspendRecommended); }
 @Test public void unknownThermal(){ assertEquals(2,ResourcePolicy.evaluate(ResourcePolicy.Profile.PERFORMANCE,8,8192,-1,false,80,false,true).cpu); }
}
