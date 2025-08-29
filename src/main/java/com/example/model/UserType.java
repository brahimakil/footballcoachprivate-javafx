package com.example.model;

public enum UserType {
    ADMIN("Admin"),
    COACH("Coach"),
    CLIENT("Client");

    private final String displayName;

    UserType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
