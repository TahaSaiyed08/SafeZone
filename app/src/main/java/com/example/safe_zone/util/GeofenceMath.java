package com.example.safe_zone.util;

import org.osmdroid.util.GeoPoint;
import java.util.List;

public class GeofenceMath {

    /**
     * Ray-casting point-in-polygon algorithm (Feature 1).
     * Works for arbitrary non-convex polygons.
     */
    public static boolean isPointInPolygon(GeoPoint point, List<GeoPoint> polygon) {
        if (polygon == null || polygon.size() < 3) return false;

        boolean inside = false;
        int n = polygon.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = polygon.get(i).getLongitude(), yi = polygon.get(i).getLatitude();
            double xj = polygon.get(j).getLongitude(), yj = polygon.get(j).getLatitude();

            boolean intersects = ((yi > point.getLatitude()) != (yj > point.getLatitude())) &&
                    (point.getLongitude() < (xj - xi) * (point.getLatitude() - yi) / (yj - yi) + xi);

            if (intersects) inside = !inside;
        }
        return inside;
    }

    /**
     * Great-circle distance between two coordinates in meters.
     */
    public static double haversineMeters(GeoPoint a, GeoPoint b) {
        final double earthRadiusMeters = 6371000.0;
        double dLat = Math.toRadians(b.getLatitude() - a.getLatitude());
        double dLon = Math.toRadians(b.getLongitude() - a.getLongitude());
        double lat1 = Math.toRadians(a.getLatitude());
        double lat2 = Math.toRadians(b.getLatitude());

        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
        return earthRadiusMeters * c;
    }
}
