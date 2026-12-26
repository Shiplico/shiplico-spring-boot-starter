package com.shiplico.spring;

/** Remembers the messages that the application already handled. */
public interface WebhookStore {
    boolean contains(String id);

    /** Shiplico sends a message again for almost six hours, so keep the identifier for one day. */
    void add(String id);
}
