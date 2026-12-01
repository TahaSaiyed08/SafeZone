package com.example.safe_zone.service;

import android.content.Context;
import android.util.Log;

import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.model.GeofenceType;
import com.example.safe_zone.model.LocationFix;
import com.example.safe_zone.util.SharedPreferencesHelper;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Real-time bridge between a Parent device and a Child device, backed by Firebase
 * Realtime Database. Room/SQLite (AppDatabase) stays the single source of truth for
 * full local history and CRUD; this class only mirrors a thin, current-state slice
 * (the child's latest fix, any active alert, and the geofence list) under a shared
 * "family code" so two different physical phones can see each other live.
 *
 * Every public method is a safe no-op when Firebase hasn't been configured (no
 * google-services.json) or no family code has been set yet, so the rest of the app
 * keeps working fully offline on a single device without this.
 */
public class CloudSyncManager {

    private static final String TAG = "CloudSyncManager";
    private static final String ROOT_NODE = "families";

    private static CloudSyncManager instance;

    public interface ChildFixListener {
        void onChildFix(LocationFix fix);
    }

    public interface ChildAlertListener {
        void onChildAlert(String geofenceId, String geofenceName, TrackingManager.AlertReason reason);
    }

    public interface ChildAlertClearedListener {
        void onChildAlertCleared();
    }

    public interface GeofenceSyncListener {
        void onGeofencesUpdated(List<Geofence> geofences);
    }

    private final Context context;
    private final SharedPreferencesHelper prefs;
    private final boolean firebaseAvailable;

    private DatabaseReference childRef;
    private ValueEventListener childListener;

    private DatabaseReference geofenceRef;
    private ValueEventListener geofenceListener;

    private CloudSyncManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = new SharedPreferencesHelper(this.context);
        this.firebaseAvailable = checkFirebaseAvailable();
    }

    public static synchronized CloudSyncManager getInstance(Context context) {
        if (instance == null) {
            instance = new CloudSyncManager(context);
        }
        return instance;
    }

    private boolean checkFirebaseAvailable() {
        try {
            return !FirebaseApp.getApps(context).isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    /** True once a real Firebase project (google-services.json) is wired in. */
    public boolean isAvailable() {
        return firebaseAvailable;
    }

    public String getFamilyCode() {
        return prefs.getFamilyCode();
    }

    public void setFamilyCode(String code) {
        prefs.setFamilyCode(code);
    }

    public boolean isReady() {
        return firebaseAvailable && getFamilyCode() != null && !getFamilyCode().trim().isEmpty();
    }

    private DatabaseReference familyRef() {
        return FirebaseDatabase.getInstance().getReference(ROOT_NODE).child(getFamilyCode().trim());
    }

    // ---------------------------------------------------------------------
    // Child device -> cloud
    // ---------------------------------------------------------------------

    /** Pushes the child's latest location fix (lat/lng/battery/network/speed/timestamp). */
    public void pushChildFix(LocationFix fix) {
        if (!isReady() || fix == null) return;
        try {
            Map<String, Object> map = new HashMap<>();
            map.put("lat", fix.getLat());
            map.put("lng", fix.getLng());
            map.put("accuracy", fix.getAccuracy());
            map.put("speed", fix.getSpeed());
            map.put("timestampMs", fix.getTimestampMs());
            map.put("batteryPercent", fix.getBatteryPercent());
            map.put("network", fix.getNetwork());
            familyRef().child("child").child("fix").setValue(map);
        } catch (Throwable t) {
            Log.w(TAG, "pushChildFix failed", t);
        }
    }

    /** Pushes the alert currently showing on the child's device. */
    public void pushChildAlert(Geofence geofence, TrackingManager.AlertReason reason) {
        if (!isReady() || geofence == null || reason == null) return;
        try {
            Map<String, Object> map = new HashMap<>();
            map.put("geofenceId", geofence.getId());
            map.put("geofenceName", geofence.getName());
            map.put("reason", reason.name());
            map.put("timestampMs", System.currentTimeMillis());
            familyRef().child("child").child("alert").setValue(map);
        } catch (Throwable t) {
            Log.w(TAG, "pushChildAlert failed", t);
        }
    }

    /** Clears the alert node once the child's device dismisses it. */
    public void clearChildAlert() {
        if (!isReady()) return;
        try {
            familyRef().child("child").child("alert").removeValue();
        } catch (Throwable t) {
            Log.w(TAG, "clearChildAlert failed", t);
        }
    }

    /** Mirrors the full local geofence list so both devices agree on the same zones. */
    public void pushGeofences(List<Geofence> geofences) {
        if (!isReady()) return;
        try {
            Map<String, Object> map = new HashMap<>();
            if (geofences != null) {
                for (Geofence g : geofences) {
                    Map<String, Object> entry = new HashMap<>();
                    entry.put("name", g.getName());
                    entry.put("type", g.getType().name());

                    List<Map<String, Object>> vertices = new ArrayList<>();
                    for (GeoPoint p : g.getVertices()) {
                        Map<String, Object> v = new HashMap<>();
                        v.put("lat", p.getLatitude());
                        v.put("lng", p.getLongitude());
                        vertices.add(v);
                    }
                    entry.put("vertices", vertices);
                    map.put(g.getId(), entry);
                }
            }
            // Full replace: a deleted zone disappears from the cloud node too.
            familyRef().child("geofences").setValue(map);
        } catch (Throwable t) {
            Log.w(TAG, "pushGeofences failed", t);
        }
    }

    // ---------------------------------------------------------------------
    // Cloud -> Parent device
    // ---------------------------------------------------------------------

    public void listenForChildStatus(ChildFixListener fixListener,
                                      ChildAlertListener alertListener,
                                      ChildAlertClearedListener clearedListener) {
        stopListeningChildStatus();
        if (!isReady()) return;

        childRef = familyRef().child("child");
        childListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                DataSnapshot fixSnap = snapshot.child("fix");
                if (fixSnap.exists() && fixListener != null) {
                    LocationFix fix = parseFix(fixSnap);
                    if (fix != null) fixListener.onChildFix(fix);
                }

                DataSnapshot alertSnap = snapshot.child("alert");
                if (alertSnap.exists()) {
                    if (alertListener != null) {
                        String id = stringValue(alertSnap.child("geofenceId").getValue(), "");
                        String name = stringValue(alertSnap.child("geofenceName").getValue(), "the safe zone");
                        TrackingManager.AlertReason reason = TrackingManager.AlertReason.EXITED_ZONE;
                        try {
                            reason = TrackingManager.AlertReason.valueOf(
                                    stringValue(alertSnap.child("reason").getValue(), "EXITED_ZONE"));
                        } catch (IllegalArgumentException ignored) {
                        }
                        alertListener.onChildAlert(id, name, reason);
                    }
                } else if (clearedListener != null) {
                    clearedListener.onChildAlertCleared();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Log.w(TAG, "listenForChildStatus cancelled: " + error.getMessage());
            }
        };
        childRef.addValueEventListener(childListener);
    }

    public void stopListeningChildStatus() {
        if (childRef != null && childListener != null) {
            childRef.removeEventListener(childListener);
        }
        childRef = null;
        childListener = null;
    }

    public void listenForGeofenceUpdates(GeofenceSyncListener listener) {
        stopListeningGeofenceUpdates();
        if (!isReady()) return;

        geofenceRef = familyRef().child("geofences");
        geofenceListener = new ValueEventListener() {
            private boolean seenRemoteNode = false;

            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (!snapshot.exists() && !seenRemoteNode) {
                    // Brand-new family code has no remote zones yet; keep local zones intact.
                    return;
                }
                if (snapshot.exists()) {
                    seenRemoteNode = true;
                }
                List<Geofence> result = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Geofence g = parseGeofence(child);
                    if (g != null) result.add(g);
                }
                if (listener != null) listener.onGeofencesUpdated(result);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Log.w(TAG, "listenForGeofenceUpdates cancelled: " + error.getMessage());
            }
        };
        geofenceRef.addValueEventListener(geofenceListener);
    }

    public void stopListeningGeofenceUpdates() {
        if (geofenceRef != null && geofenceListener != null) {
            geofenceRef.removeEventListener(geofenceListener);
        }
        geofenceRef = null;
        geofenceListener = null;
    }

    // ---------------------------------------------------------------------
    // Parsing helpers (Firebase returns loosely-typed Number/String objects)
    // ---------------------------------------------------------------------

    private static LocationFix parseFix(DataSnapshot snap) {
        try {
            double lat = doubleValue(snap.child("lat").getValue());
            double lng = doubleValue(snap.child("lng").getValue());
            double accuracy = doubleValue(snap.child("accuracy").getValue());
            double speed = doubleValue(snap.child("speed").getValue());
            long timestampMs = longValue(snap.child("timestampMs").getValue());
            int batteryPercent = (int) longValue(snap.child("batteryPercent").getValue());
            String network = stringValue(snap.child("network").getValue(), "unknown");
            return new LocationFix(lat, lng, accuracy, speed, timestampMs, batteryPercent, network);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Geofence parseGeofence(DataSnapshot snap) {
        try {
            String id = snap.getKey();
            String name = stringValue(snap.child("name").getValue(), "Zone");
            String typeStr = stringValue(snap.child("type").getValue(), "GENERAL");
            GeofenceType type = "WALKING_ONLY".equalsIgnoreCase(typeStr) ? GeofenceType.WALKING_ONLY : GeofenceType.GENERAL;

            List<GeoPoint> vertices = new ArrayList<>();
            for (DataSnapshot v : snap.child("vertices").getChildren()) {
                double lat = doubleValue(v.child("lat").getValue());
                double lng = doubleValue(v.child("lng").getValue());
                vertices.add(new GeoPoint(lat, lng));
            }
            return new Geofence(id, name, vertices, type);
        } catch (Throwable t) {
            return null;
        }
    }

    private static double doubleValue(Object o) {
        return o instanceof Number ? ((Number) o).doubleValue() : 0.0;
    }

    private static long longValue(Object o) {
        return o instanceof Number ? ((Number) o).longValue() : 0L;
    }

    private static String stringValue(Object o, String fallback) {
        return o != null ? o.toString() : fallback;
    }
}
