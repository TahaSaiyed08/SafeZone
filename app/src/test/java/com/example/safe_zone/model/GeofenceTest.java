package com.example.safe_zone.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.osmdroid.util.GeoPoint;

import java.util.Arrays;
import java.util.List;

public class GeofenceTest {

    @Test
    public void verticesRoundTripThroughJson() {
        List<GeoPoint> pts = Arrays.asList(
                new GeoPoint(49.2030, -122.9130),
                new GeoPoint(49.2030, -122.9090),
                new GeoPoint(49.2070, -122.9090));
        Geofence g = new Geofence("id1", "School", pts, GeofenceType.WALKING_ONLY);

        List<GeoPoint> back = Geofence.deserializeVertices(g.serializeVertices());
        assertEquals(3, back.size());
        for (int i = 0; i < pts.size(); i++) {
            assertEquals(pts.get(i).getLatitude(), back.get(i).getLatitude(), 1e-9);
            assertEquals(pts.get(i).getLongitude(), back.get(i).getLongitude(), 1e-9);
        }
    }

    @Test
    public void badJsonYieldsEmptyList() {
        assertTrue(Geofence.deserializeVertices(null).isEmpty());
        assertTrue(Geofence.deserializeVertices("").isEmpty());
        assertTrue(Geofence.deserializeVertices("not json").isEmpty());
    }

    @Test
    public void nullsDefaultSafely() {
        Geofence g = new Geofence("id", "n", null, null);
        assertTrue(g.getVertices().isEmpty());
        assertEquals(GeofenceType.GENERAL, g.getType());
    }
}
