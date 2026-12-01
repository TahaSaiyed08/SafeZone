package com.example.safe_zone.service;

import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.safe_zone.db.AppDatabase;
import com.example.safe_zone.db.GeofenceEntity;
import com.example.safe_zone.db.TelemetryEntity;
import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.model.GeofenceType;
import com.example.safe_zone.model.LocationFix;
import com.example.safe_zone.model.TransitMode;
import com.example.safe_zone.model.UserRole;
import com.example.safe_zone.util.GeofenceMath;
import com.example.safe_zone.util.SharedPreferencesHelper;

import android.os.Handler;
import android.os.Looper;

import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TrackingManager implements MockLocationService.MockLocationListener, MockCarService.MockCarListener {
    private static TrackingManager instance;

    public enum AlertReason {
        EXITED_ZONE,
        TRANSIT_VIOLATION,
        SOS
    }

    public interface TrackingObserver {
        void onLocationUpdated(LocationFix fix);
        void onAlertTriggered(Geofence geofence, AlertReason reason);
        void onAlertDismissed();
        void onDevModeChanged(boolean devMode);
        /** Called (on the main thread) whenever the saved geofence list changes. */
        default void onGeofencesChanged() {}
        default void onCarLocationUpdated(double lat, double lng) {}
        default void onCarSimulationStarted() {}
        default void onCarSimulationStopped() {}
    }

    /** Fixes less accurate than this are recorded but not used for zone decisions,
     *  so a single noisy GPS reading can't fire a false "left the zone" alert. */
    static final double MAX_ACCURACY_FOR_GEOFENCING_M = 100.0;

    private final Context context;
    private final SharedPreferencesHelper prefs;
    private final AppDatabase db;
    private final CloudSyncManager cloud;

    // ID for the auto-created dev-mode demo zone
    private static final String DEMO_ZONE_ID = "dev_demo_zone";

    private LocationFix currentFix;
    private TransitMode currentActivity = TransitMode.UNKNOWN;
    private Set<String> insideGeofenceIds = new HashSet<>();
    private Geofence triggeredAlertGeofence;
    private AlertReason alertReason;
    private boolean isTracking = false;
    private int fixesSincePrune = 0;
    private boolean isCarSimulationRunning = false;
    private double currentCarLat = 0;
    private double currentCarLng = 0;

    // In-memory cache so getSavedGeofences() never hits the DB on the hot path
    private List<Geofence> geofenceCache = new ArrayList<>();

    // Single-thread executor for fire-and-forget telemetry DB writes
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();

    private final List<TrackingObserver> observers = new ArrayList<>();

    private TrackingManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = new SharedPreferencesHelper(this.context);
        this.db = AppDatabase.getInstance(this.context);
        this.cloud = CloudSyncManager.getInstance(this.context);
        geofenceCache = loadGeofencesFromDb();
        refreshCloudSubscriptions();
    }

    public static synchronized TrackingManager getInstance(Context context) {
        if (instance == null) {
            instance = new TrackingManager(context);
        }
        return instance;
    }

    public void addObserver(TrackingObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(TrackingObserver observer) {
        observers.remove(observer);
    }

    public boolean isDevMode() {
        return prefs.isDevMode();
    }

    public void setDevMode(boolean enabled) {
        if (prefs.isDevMode() == enabled) return;
        boolean wasTracking = isTracking;
        if (wasTracking) stopTracking();

        prefs.setDevMode(enabled);

        if (enabled) {
            // Ensure demo zone exists and place kid inside it before the walk starts.
            // The mock route naturally crosses the zone boundary ~40 s in, firing the alert.
            ensureDemoZoneExists();
            insideGeofenceIds.add(DEMO_ZONE_ID);
            triggeredAlertGeofence = null;
            alertReason = null;
        } else {
            stopCarSimulation();
            insideGeofenceIds.clear();
        }

        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onDevModeChanged(enabled);
        }

        if (enabled || wasTracking) startTracking();
    }

    /**
     * Creates a rectangular demo geofence that wraps the first three waypoints of the
     * mock route (inside) but excludes waypoint 4 onwards (outside). The mock GPS walk
     * naturally crosses the northern boundary after ~40 seconds, triggering a real
     * zone-exit alert with no manual button press needed.
     *
     * Zone covers lat [49.2033, 49.2054], lng [-122.9122, -122.9092].
     * Mock route waypoints 1-3 are inside; waypoint 4 (49.2057 N) is outside.
     */
    private void ensureDemoZoneExists() {
        for (Geofence g : geofenceCache) {
            if (DEMO_ZONE_ID.equals(g.getId())) return; // already present
        }
        List<GeoPoint> vertices = Arrays.asList(
                new GeoPoint(49.2033, -122.9122), // SW
                new GeoPoint(49.2033, -122.9092), // SE
                new GeoPoint(49.2054, -122.9092), // NE
                new GeoPoint(49.2054, -122.9122)  // NW
        );
        Geofence demo = new Geofence(DEMO_ZONE_ID, "School Zone", vertices, GeofenceType.GENERAL);
        saveGeofence(demo);
    }

    public void startTracking() {
        if (isTracking) return;

        if (prefs.getUserRole() == UserRole.PARENT && !prefs.isDevMode()) {
            // Parent devices don't run their own GPS/mock pipeline; they watch the
            // child's feed over CloudSyncManager instead (see refreshCloudSubscriptions()).
            return;
        }

        // Starting a location foreground service without location permission crashes
        // on Android 14+ (and would just fail silently earlier), so guard it.
        if (!prefs.isDevMode() && androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
                && androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }

        isTracking = true;

        if (prefs.isDevMode()) {
            MockLocationService.getInstance().start(this);
        } else {
            Intent intent = new Intent(context, LocationService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        }
    }

    /** Call after the active role (Parent/Child) or family code changes. */
    public void onRoleChanged() {
        stopTracking();
        refreshCloudSubscriptions();
        if (prefs.getUserRole() == UserRole.PARENT) {
            List<Geofence> local = getSavedGeofences();
            if (!local.isEmpty()) {
                cloud.pushGeofences(local);
            }
        }
        startTracking();
    }

    private void refreshCloudSubscriptions() {
        cloud.listenForGeofenceUpdates(this::onRemoteGeofencesUpdated);

        if (prefs.getUserRole() == UserRole.PARENT) {
            cloud.listenForChildStatus(this::onRemoteChildFixUpdated, this::onRemoteChildAlert, this::onRemoteChildAlertCleared);
        } else {
            cloud.stopListeningChildStatus();
        }
    }

    private void onRemoteChildFixUpdated(LocationFix fix) {
        this.currentFix = fix;
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onLocationUpdated(fix);
        }
    }

    private void onRemoteChildAlert(String geofenceId, String geofenceName, AlertReason reason) {
        Geofence match = null;
        for (Geofence g : getSavedGeofences()) {
            if (g.getId().equals(geofenceId)) {
                match = g;
                break;
            }
        }
        // The cloud listener re-delivers the same alert on every fix update; only react once.
        if (triggeredAlertGeofence != null && triggeredAlertGeofence.getId().equals(geofenceId)
                && alertReason == reason) {
            return;
        }
        Geofence geofence = match != null ? match : new Geofence(geofenceId, geofenceName, new ArrayList<>(), GeofenceType.GENERAL);
        triggeredAlertGeofence = geofence;
        alertReason = reason;
        notifyAlert(geofence, reason);
    }

    private void onRemoteChildAlertCleared() {
        if (triggeredAlertGeofence == null) return;
        triggeredAlertGeofence = null;
        alertReason = null;
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onAlertDismissed();
        }
    }

    private void onRemoteGeofencesUpdated(List<Geofence> remoteGeofences) {
        dbExecutor.execute(() -> {
            for (GeofenceEntity existing : db.geofenceDao().getAllGeofences()) {
                db.geofenceDao().delete(existing);
            }
            for (Geofence g : remoteGeofences) {
                db.geofenceDao().insert(new GeofenceEntity(g.getId(), g.getName(), g.serializeVertices(), g.getType().name()));
            }
        });
        geofenceCache = new ArrayList<>(remoteGeofences);
        notifyGeofencesChanged();
    }

    private void notifyGeofencesChanged() {
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onGeofencesChanged();
        }
    }

    /** Create/replace a geofence locally (Room CRUD) and mirror the full list to the cloud. */
    public void saveGeofence(Geofence geofence) {
        // Update in-memory cache immediately so the UI reflects the change without waiting for DB
        boolean found = false;
        for (int i = 0; i < geofenceCache.size(); i++) {
            if (geofenceCache.get(i).getId().equals(geofence.getId())) {
                geofenceCache.set(i, geofence);
                found = true;
                break;
            }
        }
        if (!found) geofenceCache.add(geofence);

        final GeofenceEntity entity = new GeofenceEntity(
                geofence.getId(), geofence.getName(), geofence.serializeVertices(), geofence.getType().name());
        dbExecutor.execute(() -> db.geofenceDao().insert(entity));

        cloud.pushGeofences(getSavedGeofences());
        notifyGeofencesChanged();
    }

    /** Delete a geofence locally (Room CRUD) and mirror the updated list to the cloud. */
    public void deleteGeofence(String id) {
        geofenceCache.removeIf(g -> g.getId().equals(id));
        insideGeofenceIds.remove(id);
        dbExecutor.execute(() -> db.geofenceDao().deleteById(id));
        cloud.pushGeofences(getSavedGeofences());
        notifyGeofencesChanged();
    }

    public void stopTracking() {
        if (!isTracking) return;
        isTracking = false;

        if (prefs.isDevMode()) {
            MockLocationService.getInstance().stop();
        } else {
            Intent intent = new Intent(context, LocationService.class);
            context.stopService(intent);
        }
    }

    public boolean isTracking() {
        return isTracking;
    }

    @Override
    public void onMockFix(LocationFix fix) {
        onLocationFixReceived(fix);
    }

    @Override
    public void onCarFix(double lat, double lng) {
        currentCarLat = lat;
        currentCarLng = lng;
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onCarLocationUpdated(lat, lng);
        }
    }

    @Override
    public void onCarSimulationComplete() {
        // Car reached the kid — trigger transit violation alert
        isCarSimulationRunning = false;
        // Create a WALKING_ONLY geofence to represent the violation
        Geofence violationZone = new Geofence(DEMO_ZONE_ID, "School Zone", new ArrayList<>(), GeofenceType.WALKING_ONLY);
        triggeredAlertGeofence = violationZone;
        alertReason = AlertReason.TRANSIT_VIOLATION;
        notifyAlert(violationZone, AlertReason.TRANSIT_VIOLATION);
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onCarSimulationStopped();
        }
    }

    public void startCarSimulation() {
        if (isCarSimulationRunning) return;
        isCarSimulationRunning = true;
        MockCarService.getInstance().start(this);
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onCarSimulationStarted();
        }
    }

    public void stopCarSimulation() {
        if (!isCarSimulationRunning) return;
        isCarSimulationRunning = false;
        MockCarService.getInstance().stop();
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onCarSimulationStopped();
        }
    }

    public boolean isCarSimulationRunning() {
        return isCarSimulationRunning;
    }

    public void onLocationFixReceived(LocationFix fix) {
        this.currentFix = fix;

        // Persist fix on a background thread so the UI stays smooth
        fixesSincePrune++;
        final boolean shouldPrune = fixesSincePrune >= 50;
        if (shouldPrune) fixesSincePrune = 0;

        final TelemetryEntity entity = new TelemetryEntity(
                fix.getLat(), fix.getLng(), fix.getAccuracy(),
                fix.getSpeed(), fix.getTimestampMs(),
                fix.getBatteryPercent(), fix.getNetwork());
        dbExecutor.execute(() -> {
            db.telemetryDao().insert(entity);
            if (shouldPrune) db.telemetryDao().pruneOld();
        });

        // Mirror the current fix to the cloud so a Parent device can watch it live.
        if (prefs.getUserRole() == UserRole.CHILD) {
            cloud.pushChildFix(fix);
        }

        // Use in-memory cache — no DB read needed on every fix
        List<Geofence> geofences = getSavedGeofences();

        // Too inaccurate to judge zone membership: update the UI but keep the last state.
        if (fix.getAccuracy() > MAX_ACCURACY_FOR_GEOFENCING_M) {
            for (TrackingObserver obs : new ArrayList<>(observers)) {
                obs.onLocationUpdated(fix);
            }
            return;
        }

        Set<String> newInsideIds = new HashSet<>();

        for (Geofence g : geofences) {
            if (GeofenceMath.isPointInPolygon(fix.getGeoPoint(), g.getVertices())) {
                newInsideIds.add(g.getId());
            }
        }

        // Check primary alert: exited zone
        Geofence exitedGeofence = null;
        if (prefs.isZoneExitAlertsEnabled()) {
            for (String oldId : insideGeofenceIds) {
                if (!newInsideIds.contains(oldId)) {
                    for (Geofence g : geofences) {
                        if (g.getId().equals(oldId) && !isAlertActive(g, AlertReason.EXITED_ZONE)) {
                            exitedGeofence = g;
                            break;
                        }
                    }
                    if (exitedGeofence != null) break;
                }
            }
        }

        // Check secondary alert: transit mode violation
        Geofence transitAlertGeofence = null;
        if (currentActivity == TransitMode.IN_VEHICLE && prefs.isTransitAlertsEnabled()) {
            for (Geofence g : geofences) {
                if (g.getType() == GeofenceType.WALKING_ONLY && newInsideIds.contains(g.getId())
                        && !isAlertActive(g, AlertReason.TRANSIT_VIOLATION)) {
                    transitAlertGeofence = g;
                    break;
                }
            }
        }

        insideGeofenceIds = newInsideIds;

        if (exitedGeofence != null) {
            triggeredAlertGeofence = exitedGeofence;
            alertReason = AlertReason.EXITED_ZONE;
            notifyAlert(exitedGeofence, AlertReason.EXITED_ZONE);
            // In dev mode, automatically start car simulation after zone exit
            if (prefs.isDevMode() && !isCarSimulationRunning) {
                new Handler(Looper.getMainLooper()).postDelayed(this::startCarSimulation, 3000);
            }
        } else if (transitAlertGeofence != null) {
            triggeredAlertGeofence = transitAlertGeofence;
            alertReason = AlertReason.TRANSIT_VIOLATION;
            notifyAlert(transitAlertGeofence, AlertReason.TRANSIT_VIOLATION);
        }

        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onLocationUpdated(fix);
        }
    }

    public void onActivityChanged(TransitMode mode) {
        this.currentActivity = mode;
        if (mode == TransitMode.IN_VEHICLE && prefs.isTransitAlertsEnabled()) {
            List<Geofence> geofences = getSavedGeofences();
            for (Geofence g : geofences) {
                if (g.getType() == GeofenceType.WALKING_ONLY && insideGeofenceIds.contains(g.getId())
                        && !isAlertActive(g, AlertReason.TRANSIT_VIOLATION)) {
                    triggeredAlertGeofence = g;
                    alertReason = AlertReason.TRANSIT_VIOLATION;
                    notifyAlert(g, AlertReason.TRANSIT_VIOLATION);
                    break;
                }
            }
        }
    }

    public boolean simulateVehicleEntry() {
        onActivityChanged(TransitMode.IN_VEHICLE);
        return hasActiveAlert();
    }

    /** Child pressed the SOS button: raise an alert locally and mirror it to the parent. */
    public void triggerSos() {
        Geofence sos = new Geofence("sos", "SOS", new ArrayList<>(), GeofenceType.GENERAL);
        triggeredAlertGeofence = sos;
        alertReason = AlertReason.SOS;
        notifyAlert(sos, AlertReason.SOS);
    }

    private void notifyAlert(Geofence geofence, AlertReason reason) {
        if (prefs.getUserRole() == UserRole.CHILD) {
            cloud.pushChildAlert(geofence, reason);
        }
        // Surface the alert as a system notification so it is seen in the background too
        // (not for the child's own SOS — they are already looking at the SOS screen).
        if (!(reason == AlertReason.SOS && prefs.getUserRole() == UserRole.CHILD)) {
            com.example.safe_zone.util.AlertNotifier.show(context, geofence, reason, prefs.getChildName());
        }
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onAlertTriggered(geofence, reason);
        }
    }

    public void dismissAlert() {
        if (prefs.getUserRole() == UserRole.CHILD) {
            cloud.clearChildAlert();
        }
        triggeredAlertGeofence = null;
        alertReason = null;
        currentActivity = TransitMode.UNKNOWN;
        com.example.safe_zone.util.AlertNotifier.cancel(context);
        for (TrackingObserver obs : new ArrayList<>(observers)) {
            obs.onAlertDismissed();
        }
    }

    private boolean isAlertActive(Geofence g, AlertReason reason) {
        return triggeredAlertGeofence != null
                && triggeredAlertGeofence.getId().equals(g.getId())
                && alertReason == reason;
    }

    public boolean hasActiveAlert() {
        return triggeredAlertGeofence != null;
    }

    public Geofence getTriggeredAlertGeofence() {
        return triggeredAlertGeofence;
    }

    public AlertReason getAlertReason() {
        return alertReason;
    }

    public LocationFix getCurrentFix() {
        return currentFix;
    }

    /** Number of saved zones the tracked device is currently inside (child device only). */
    public int getInsideZoneCount() {
        return insideGeofenceIds.size();
    }

    /** Returns a snapshot of the in-memory geofence cache (no DB hit). */
    public List<Geofence> getSavedGeofences() {
        return new ArrayList<>(geofenceCache);
    }

    /** Reads geofences from Room — called once at startup to populate the cache. */
    private List<Geofence> loadGeofencesFromDb() {
        List<GeofenceEntity> entities = db.geofenceDao().getAllGeofences();
        List<Geofence> list = new ArrayList<>();
        for (GeofenceEntity entity : entities) {
            GeofenceType type = "WALKING_ONLY".equalsIgnoreCase(entity.getType())
                    ? GeofenceType.WALKING_ONLY : GeofenceType.GENERAL;
            list.add(new Geofence(
                    entity.getId(),
                    entity.getName(),
                    Geofence.deserializeVertices(entity.getVerticesJson()),
                    type
            ));
        }
        return list;
    }
}
