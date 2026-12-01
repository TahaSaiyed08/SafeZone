package com.example.safe_zone.service;

import android.os.Handler;
import android.os.Looper;

import org.osmdroid.util.GeoPoint;

import java.util.Arrays;
import java.util.List;

/** Simulates a car driving toward the kid's position in developer mode. */
public class MockCarService {
    private static MockCarService instance;

    private static final List<GeoPoint> ROUTE = Arrays.asList(
            new GeoPoint(49.2095, -122.9145),
            new GeoPoint(49.2082, -122.9138),
            new GeoPoint(49.2075, -122.9130),
            new GeoPoint(49.2068, -122.9122),
            new GeoPoint(49.2063, -122.9119),
            new GeoPoint(49.2060, -122.9115)
    );

    public interface MockCarListener {
        void onCarFix(double lat, double lng);
        void onCarSimulationComplete();
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable carRunnable;
    private MockCarListener listener;

    private int segmentIndex = 0;
    private int stepIndex = 0;
    private final int stepsPerSegment = 8;
    private boolean isRunning = false;

    private MockCarService() {}

    public static synchronized MockCarService getInstance() {
        if (instance == null) {
            instance = new MockCarService();
        }
        return instance;
    }

    public void start(MockCarListener listener) {
        stop();
        this.listener = listener;
        this.segmentIndex = 0;
        this.stepIndex = 0;
        this.isRunning = true;

        carRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isRunning) return;
                emitNext();
                if (isRunning) {
                    handler.postDelayed(this, 400);
                }
            }
        };

        handler.post(carRunnable);
    }

    private void emitNext() {
        int lastSegment = ROUTE.size() - 2;
        GeoPoint from = ROUTE.get(segmentIndex);
        GeoPoint to = ROUTE.get(segmentIndex + 1);
        double t = (double) stepIndex / stepsPerSegment;

        double lat = from.getLatitude() + (to.getLatitude() - from.getLatitude()) * t;
        double lng = from.getLongitude() + (to.getLongitude() - from.getLongitude()) * t;

        if (listener != null) {
            listener.onCarFix(lat, lng);
        }

        stepIndex++;
        if (stepIndex > stepsPerSegment) {
            stepIndex = 0;
            if (segmentIndex < lastSegment) {
                segmentIndex++;
            } else {
                isRunning = false;
                if (carRunnable != null) {
                    handler.removeCallbacks(carRunnable);
                    carRunnable = null;
                }
                if (listener != null) {
                    listener.onCarSimulationComplete();
                    listener = null;
                }
            }
        }
    }

    public void stop() {
        isRunning = false;
        if (carRunnable != null) {
            handler.removeCallbacks(carRunnable);
            carRunnable = null;
        }
        listener = null;
    }

    public boolean isRunning() {
        return isRunning;
    }
}
