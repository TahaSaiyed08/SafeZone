package com.example.safe_zone.model;

import org.osmdroid.util.GeoPoint;

public class LocationFix {
    private final double lat;
    private final double lng;
    private final double accuracy;
    private final double speed; // m/s
    private final long timestampMs;
    private final int batteryPercent;
    private final String network;

    public LocationFix(double lat, double lng, double accuracy, double speed, long timestampMs, int batteryPercent, String network) {
        this.lat = lat;
        this.lng = lng;
        this.accuracy = accuracy;
        this.speed = speed;
        this.timestampMs = timestampMs;
        this.batteryPercent = batteryPercent;
        this.network = network != null ? network : "unknown";
    }

    public double getLat() {
        return lat;
    }

    public double getLng() {
        return lng;
    }

    public GeoPoint getGeoPoint() {
        return new GeoPoint(lat, lng);
    }

    public double getAccuracy() {
        return accuracy;
    }

    public double getSpeed() {
        return speed;
    }

    public long getTimestampMs() {
        return timestampMs;
    }

    public int getBatteryPercent() {
        return batteryPercent;
    }

    public String getNetwork() {
        return network;
    }
}
