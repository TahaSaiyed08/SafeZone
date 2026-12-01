package com.example.safe_zone.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.example.safe_zone.model.GeofenceType;

@Entity(tableName = "geofences")
public class GeofenceEntity {
    @PrimaryKey
    @NonNull
    private String id;
    private String name;
    private String verticesJson; // JSON array of [{"lat": double, "lng": double}]
    private String type; // GENERAL or WALKING_ONLY

    public GeofenceEntity(@NonNull String id, String name, String verticesJson, String type) {
        this.id = id;
        this.name = name;
        this.verticesJson = verticesJson;
        this.type = type;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVerticesJson() {
        return verticesJson;
    }

    public void setVerticesJson(String verticesJson) {
        this.verticesJson = verticesJson;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
