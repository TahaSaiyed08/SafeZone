package com.example.safe_zone.service;

import android.os.Handler;
import android.os.Looper;

import com.example.safe_zone.model.LocationFix;

import org.osmdroid.util.GeoPoint;

import java.util.Arrays;
import java.util.List;

/**
 * Feature 4: "Developer Mode" mock tracking in pure Java.
 * Replaces live GPS with a scripted walk around Douglas College, New Westminster (49.2057, -122.9110).
 */
public class MockLocationService {
    private static MockLocationService instance;

    public static final GeoPoint DEFAULT_CENTER = new GeoPoint(49.2057, -122.9110);

    private static final List<GeoPoint> ROUTE = Arrays.asList(
            new GeoPoint(49.2038, -122.9111), // Douglas College campus
            new GeoPoint(49.2042, -122.9104),
            new GeoPoint(49.2049, -122.9098),
            new GeoPoint(49.2057, -122.9110), // Default map center
            new GeoPoint(49.2063, -122.9119),
            new GeoPoint(49.2070, -122.9125),
            new GeoPoint(49.2065, -122.9135),
            new GeoPoint(49.2057, -122.9110)
    );

    public interface MockLocationListener {
        void onMockFix(LocationFix fix);
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable mockRunnable;
    private MockLocationListener listener;

    private int segmentIndex = 0;
    private int stepIndex = 0;
    private final int stepsPerSegment = 8;
    private int batteryPercent = 92;
    private boolean isRunning = false;

    private MockLocationService() {}

    public static synchronized MockLocationService getInstance() {
        if (instance == null) {
            instance = new MockLocationService();
        }
        return instance;
    }

    public void start(MockLocationListener listener) {
        stop();
        this.listener = listener;
        this.segmentIndex = 0;
        this.stepIndex = 0;
        this.batteryPercent = 92;
        this.isRunning = true;

        mockRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isRunning) return;
                emitNext();
                handler.postDelayed(this, 2000); // Step every 2 seconds
            }
        };

        handler.post(mockRunnable);
    }

    private void emitNext() {
        GeoPoint from = ROUTE.get(segmentIndex % ROUTE.size());
        GeoPoint to = ROUTE.get((segmentIndex + 1) % ROUTE.size());
        double t = (double) stepIndex / stepsPerSegment;

        double lat = from.getLatitude() + (to.getLatitude() - from.getLatitude()) * t;
        double lng = from.getLongitude() + (to.getLongitude() - from.getLongitude()) * t;

        if (batteryPercent > 15) batteryPercent--;

        LocationFix fix = new LocationFix(
                lat,
                lng,
                5.0,
                1.4, // walking pace m/s
                System.currentTimeMillis(),
                batteryPercent,
                "wifi"
        );

        if (listener != null) {
            listener.onMockFix(fix);
        }

        stepIndex++;
        if (stepIndex > stepsPerSegment) {
            stepIndex = 0;
            segmentIndex = (segmentIndex + 1) % ROUTE.size();
        }
    }

    public void stop() {
        isRunning = false;
        if (mockRunnable != null) {
            handler.removeCallbacks(mockRunnable);
            mockRunnable = null;
        }
        listener = null;
    }

    public boolean isRunning() {
        return isRunning;
    }
}
