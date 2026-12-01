package com.example.safe_zone.model;

public enum TransitMode {
    STILL,
    WALKING,
    RUNNING,
    IN_VEHICLE,
    ON_BICYCLE,
    UNKNOWN;

    public static TransitMode fromString(String value) {
        if (value == null) return UNKNOWN;
        switch (value.toLowerCase(java.util.Locale.ROOT)) {
            case "still": return STILL;
            case "walking": return WALKING;
            case "running": return RUNNING;
            case "in_vehicle": return IN_VEHICLE;
            case "on_bicycle": return ON_BICYCLE;
            default: return UNKNOWN;
        }
    }
}
