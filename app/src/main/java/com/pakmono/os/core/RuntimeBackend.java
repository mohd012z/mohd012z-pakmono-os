package com.pakmono.os.core;

/** Native runtime contract. No implementation is claimed until a guest boots in CI/device testing. */
public interface RuntimeBackend {
    String name();
    boolean available();
    void start(GuestSession session, String imagePath) throws Exception;
    void stop(GuestSession session) throws Exception;
}
