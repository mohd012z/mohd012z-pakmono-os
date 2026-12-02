package com.pakmono.os.core;

/** Honest state model: configuration is not proof of VM boot capability. */
public final class GuestSession {
    public enum GuestMode { STANDARD, ROOTED_LAB }
    public enum State { NEW, READY, STARTING, RUNNING, STOPPING, STOPPED, ERROR }
    private GuestMode mode = GuestMode.STANDARD;
    private State state = State.NEW;
    private String error = "";

    public synchronized GuestMode mode() { return mode; }
    public synchronized State state() { return state; }
    public synchronized String error() { return error; }
    public synchronized void selectMode(GuestMode next) {
        if (next == null) throw new IllegalArgumentException("mode");
        if (state == State.STARTING || state == State.RUNNING || state == State.STOPPING)
            throw new IllegalStateException("Cannot change mode while guest is active");
        if (mode != next) { mode = next; state = State.NEW; error = ""; }
    }
    public synchronized void prepare(boolean trustedImage, boolean compatibleBackend) {
        if (state == State.RUNNING || state == State.STARTING || state == State.STOPPING)
            throw new IllegalStateException("Guest is active");
        if (!trustedImage || !compatibleBackend) {
            failed(!trustedImage ? "No verified guest image" : "No compatible VM backend installed");
            throw new IllegalStateException(error);
        }
        error = "";
        state = State.READY;
    }
    public synchronized void beginStart() {
        if (state != State.READY) throw new IllegalStateException("Guest not ready");
        state = State.STARTING;
    }
    public synchronized void started() {
        if (state != State.STARTING) throw new IllegalStateException("Guest not starting");
        state = State.RUNNING;
    }
    public synchronized void beginStop() {
        if (state != State.RUNNING) throw new IllegalStateException("Guest not running");
        state = State.STOPPING;
    }
    public synchronized void stopped() {
        if (state != State.STOPPING) throw new IllegalStateException("Guest not stopping");
        state = State.STOPPED;
    }
    public synchronized void failed(String reason) {
        error = reason == null || reason.trim().isEmpty() ? "Unknown backend error" : reason;
        state = State.ERROR;
    }
}
