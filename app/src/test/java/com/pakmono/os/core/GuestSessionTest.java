package com.pakmono.os.core;
import org.junit.Test;
import static org.junit.Assert.*;

public class GuestSessionTest {
    @Test public void defaultGuestIsStandardAndNotReady() {
        GuestSession s = new GuestSession();
        assertEquals(GuestSession.GuestMode.STANDARD, s.mode());
        assertEquals(GuestSession.State.NEW, s.state());
    }
    @Test(expected=IllegalStateException.class) public void cannotPrepareUnverifiedImage() {
        new GuestSession().prepare(false, true);
    }
    @Test(expected=IllegalStateException.class) public void cannotPrepareWithoutEngine() {
        new GuestSession().prepare(true, false);
    }
    @Test(expected=IllegalStateException.class) public void cannotStartWithoutPreparation() {
        new GuestSession().beginStart();
    }
    @Test public void runningLifecycleIsOrdered() {
        GuestSession s = new GuestSession();
        s.selectMode(GuestSession.GuestMode.ROOTED_LAB);
        s.prepare(true,true); s.beginStart(); s.started(); s.beginStop(); s.stopped();
        assertEquals(GuestSession.State.STOPPED,s.state());
        assertEquals(GuestSession.GuestMode.ROOTED_LAB,s.mode());
    }
    @Test(expected=IllegalStateException.class) public void cannotChangeModeWhileRunning() {
        GuestSession s = new GuestSession();
        s.prepare(true,true); s.beginStart(); s.started();
        s.selectMode(GuestSession.GuestMode.ROOTED_LAB);
    }
    @Test public void failureRecorded() {
        GuestSession s = new GuestSession(); s.failed("crash");
        assertEquals(GuestSession.State.ERROR,s.state()); assertEquals("crash",s.error());
    }
    @Test public void unavailableBackendFailsClosed() throws Exception {
        RuntimeBackend b = new UnavailableBackend();
        assertFalse(b.available());
        try { b.start(new GuestSession(),"bad.img"); fail("should throw"); }
        catch (UnsupportedOperationException expected) { assertTrue(expected.getMessage().contains("not integrated")); }
    }
    @Test public void profileChangeInvalidatesPreparation() {
        GuestSession s = new GuestSession();
        s.prepare(true,true);
        s.selectMode(GuestSession.GuestMode.ROOTED_LAB);
        assertEquals(GuestSession.State.NEW,s.state());
    }
    @Test public void failedRevalidationInvalidatesReady() {
        GuestSession s = new GuestSession();
        s.prepare(true,true);
        try { s.prepare(false,true); fail("expected rejection"); }
        catch (IllegalStateException expected) { assertEquals(GuestSession.State.ERROR,s.state()); }
    }
    @Test(expected=IllegalStateException.class) public void restartRequiresPreparation() {
        GuestSession s = new GuestSession();
        s.prepare(true,true); s.beginStart(); s.started(); s.beginStop(); s.stopped();
        s.beginStart();
    }
    @Test public void activeRevalidationPreservesRunningState() {
        GuestSession s = new GuestSession();
        s.prepare(true,true); s.beginStart(); s.started();
        try { s.prepare(false,false); fail("expected rejection"); }
        catch (IllegalStateException expected) { assertEquals(GuestSession.State.RUNNING,s.state()); }
    }
}
