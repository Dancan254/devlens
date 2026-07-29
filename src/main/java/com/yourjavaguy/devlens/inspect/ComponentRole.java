package com.yourjavaguy.devlens.inspect;

public enum ComponentRole {

    CONTROLLER,
    SERVICE,
    REPOSITORY,
    ENTITY,
    CONFIGURATION,
    COMPONENT,
    UNKNOWN;

    public boolean isTouchedByThisPullRequest() {
        return this != UNKNOWN;
    }
}
