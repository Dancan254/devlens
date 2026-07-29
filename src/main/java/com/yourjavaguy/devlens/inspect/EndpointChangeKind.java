package com.yourjavaguy.devlens.inspect;

public enum EndpointChangeKind {

    ADDED,
    REMOVED,
    SIGNATURE_CHANGED;

    public boolean isBreaking() {
        return this != ADDED;
    }
}
