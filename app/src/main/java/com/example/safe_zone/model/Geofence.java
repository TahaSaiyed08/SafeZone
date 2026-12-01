package com.example.safe_zone.model;

import org.osmdroid.util.GeoPoint;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class Geofence {
    private String id;
    private String name;
    private List<GeoPoint> vertices;
    private GeofenceType type;

    public Geofence(String id, String name, List<GeoPoint> vertices, GeofenceType type) {
        this.id = id;
        this.name = name;
        this.vertices = vertices != null ? vertices : new ArrayList<>();
        this.type = type != null ? type : GeofenceType.GENERAL;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<GeoPoint> getVertices() {
        return vertices;
    }

    public GeofenceType getType() {
        return type;
    }

    public static class LatLngDto {
        public double lat;
        public double lng;

        public LatLngDto(double lat, double lng) {
            this.lat = lat;
            this.lng = lng;
        }
    }

    public String serializeVertices() {
        List<LatLngDto> list = new ArrayList<>();
        for (GeoPoint point : vertices) {
            list.add(new LatLngDto(point.getLatitude(), point.getLongitude()));
        }
        return new Gson().toJson(list);
    }

    public static List<GeoPoint> deserializeVertices(String json) {
        List<GeoPoint> points = new ArrayList<>();
        if (json == null || json.isEmpty()) return points;
        try {
            Type listType = new TypeToken<ArrayList<LatLngDto>>() {}.getType();
            List<LatLngDto> list = new Gson().fromJson(json, listType);
            if (list != null) {
                for (LatLngDto dto : list) {
                    points.add(new GeoPoint(dto.lat, dto.lng));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return points;
    }
}
