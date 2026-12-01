package com.example.safe_zone.model;

public enum UserRole {
    PARENT("Parent / Guardian"),
    CHILD("Child / Monitored User");

    private final String displayName;

    UserRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
