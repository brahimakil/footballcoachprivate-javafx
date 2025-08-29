package com.example.model;

public enum SessionStatus {
    SCHEDULED("scheduled"),
    COMPLETED("completed"),
    CANCELED("canceled"),
    NO_SHOW("no_show");

    private final String value;

    SessionStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value.substring(0, 1).toUpperCase() + value.substring(1).replace("_", " ");
    }

    public static SessionStatus fromString(String text) {
        for (SessionStatus status : SessionStatus.values()) {
            if (status.value.equalsIgnoreCase(text)) {
                return status;
            }
        }
        return null;
    }
}
