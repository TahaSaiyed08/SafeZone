package com.example.safe_zone.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.osmdroid.util.GeoPoint;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class GeofenceMathTest {

    // Square around Douglas College, New Westminster.
    private static final List<GeoPoint> SQUARE = Arrays.asList(
            new GeoPoint(49.2030, -122.9130),
            new GeoPoint(49.2030, -122.9090),
            new GeoPoint(49.2070, -122.9090),
            new GeoPoint(49.2070, -122.9130)
    );

    // Concave "L" shape: the notch at the top-right is outside.
    // NB: use double literals — GeoPoint(int, int) is osmdroid's microdegree (E6) constructor.
    private static final List<GeoPoint> L_SHAPE = Arrays.asList(
            new GeoPoint(0.0, 0.0),
            new GeoPoint(0.0, 2.0),
            new GeoPoint(1.0, 2.0),
            new GeoPoint(1.0, 1.0),
            new GeoPoint(2.0, 1.0),
            new GeoPoint(2.0, 0.0)
    );

    @Test
    public void pointInsideSquare() {
        assertTrue(GeofenceMath.isPointInPolygon(new GeoPoint(49.2050, -122.9110), SQUARE));
    }

    @Test
    public void pointOutsideSquare() {
        assertFalse(GeofenceMath.isPointInPolygon(new GeoPoint(49.2100, -122.9110), SQUARE));
        assertFalse(GeofenceMath.isPointInPolygon(new GeoPoint(49.2050, -122.9000), SQUARE));
    }

    @Test
    public void concavePolygon() {
        assertTrue(GeofenceMath.isPointInPolygon(new GeoPoint(0.5, 0.5), L_SHAPE));
        assertTrue(GeofenceMath.isPointInPolygon(new GeoPoint(1.5, 0.5), L_SHAPE));
        assertTrue(GeofenceMath.isPointInPolygon(new GeoPoint(0.5, 1.5), L_SHAPE));
        assertFalse(GeofenceMath.isPointInPolygon(new GeoPoint(1.5, 1.5), L_SHAPE));
    }

    @Test
    public void degeneratePolygonsAreNeverInside() {
        GeoPoint p = new GeoPoint(49.2050, -122.9110);
        assertFalse(GeofenceMath.isPointInPolygon(p, null));
        assertFalse(GeofenceMath.isPointInPolygon(p, Collections.emptyList()));
        assertFalse(GeofenceMath.isPointInPolygon(p, SQUARE.subList(0, 2)));
    }

    @Test
    public void haversineKnownDistance() {
        // 0.01 degree of latitude is ~1112 m anywhere on Earth.
        double d = GeofenceMath.haversineMeters(new GeoPoint(49.20, -122.91), new GeoPoint(49.21, -122.91));
        assertEquals(1112.0, d, 2.0);
        assertEquals(0.0, GeofenceMath.haversineMeters(SQUARE.get(0), SQUARE.get(0)), 1e-9);
    }
}
