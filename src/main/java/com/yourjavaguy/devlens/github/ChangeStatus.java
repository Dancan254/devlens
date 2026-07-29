package com.yourjavaguy.devlens.github;

import java.util.Locale;

public enum ChangeStatus {

    ADDED,
    REMOVED,
    MODIFIED,
    RENAMED,
    COPIED,
    CHANGED,
    UNCHANGED;

    public static ChangeStatus from(String value) {
        if (value == null) {
            return UNCHANGED;
        }
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException ignored) {
            return CHANGED;
        }
    }

    public boolean existsAtHead() {
        return this != REMOVED;
    }

    public boolean existsAtBase() {
        return this != ADDED && this != COPIED;
    }
}
