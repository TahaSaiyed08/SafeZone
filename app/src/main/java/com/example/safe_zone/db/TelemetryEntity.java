package com.example.safe_zone.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "telemetry_fixes")
public class TelemetryEntity {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private double lat;
    private double lng;
    private double accuracy;
    private double speed;
    private long timestampMs;
    private int batteryPercent;
    private String network;

    public TelemetryEntity(double lat, double lng, double accuracy, double speed, long timestampMs, int batteryPercent, String network) {
        this.lat = lat;
        this.lng = lng;
        this.accuracy = accuracy;
        this.speed = speed;
        this.timestampMs = timestampMs;
        this.batteryPercent = batteryPercent;
        this.network = network;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public double getLat() {
        return lat;
    }

    public double getLng() {
        return lng;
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
