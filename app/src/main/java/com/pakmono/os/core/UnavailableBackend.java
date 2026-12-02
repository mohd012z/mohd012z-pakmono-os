package com.pakmono.os.core;

/** Fails closed rather than presenting a fake running VM. */
public final class UnavailableBackend implements RuntimeBackend {
    @Override public String name() { return "Not installed"; }
    @Override public boolean available() { return false; }
    @Override public void start(GuestSession session, String imagePath) {
        throw new UnsupportedOperationException("Independent Android guest runtime not integrated");
    }
    @Override public void stop(GuestSession session) {
        throw new UnsupportedOperationException("No VM runtime to stop");
    }
}
