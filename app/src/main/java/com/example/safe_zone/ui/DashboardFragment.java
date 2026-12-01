package com.example.safe_zone.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.safe_zone.R;
import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.model.LocationFix;
import com.example.safe_zone.model.UserRole;
import com.example.safe_zone.service.MockLocationService;
import com.example.safe_zone.service.TrackingManager;
import com.example.safe_zone.util.MapConfig;
import com.example.safe_zone.util.SharedPreferencesHelper;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment implements TrackingManager.TrackingObserver {

    private MapView mapView;
    private TextView tvStatusBadge, tvBatteryVal, tvNetworkVal, tvLocationCoords, tvChildName;
    private FloatingActionButton fabRecenter;
    private ExtendedFloatingActionButton fabSimulateVehicle, fabAddGeofence, fabSosPanic;

    private TrackingManager trackingManager;
    private SharedPreferencesHelper prefs;
    private Marker userMarker;
    private Marker carMarker;
    private final List<Polygon> polygonOverlays = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        MapConfig.init(requireContext());
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mapView = view.findViewById(R.id.map_view);
        tvStatusBadge = view.findViewById(R.id.tv_status_badge);
        tvBatteryVal = view.findViewById(R.id.tv_battery_val);
        tvNetworkVal = view.findViewById(R.id.tv_network_val);
        tvLocationCoords = view.findViewById(R.id.tv_location_coords);
        tvChildName = view.findViewById(R.id.tv_child_name);

        fabRecenter = view.findViewById(R.id.fab_recenter);
        fabSimulateVehicle = view.findViewById(R.id.fab_simulate_vehicle);
        fabAddGeofence = view.findViewById(R.id.fab_add_geofence);
        fabSosPanic = view.findViewById(R.id.fab_sos_panic);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        // Prevent ViewPager2 page detachment from tearing down MapViewRepository when switching tabs
        mapView.setDestroyMode(false);
        mapView.getController().setZoom(16.5);
        mapView.getController().setCenter(MockLocationService.DEFAULT_CENTER);

        trackingManager = TrackingManager.getInstance(requireContext());
        prefs = new SharedPreferencesHelper(requireContext());

        fabRecenter.setOnClickListener(v -> recenterMap());

        fabAddGeofence.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddGeofenceActivity.class);
            startActivity(intent);
        });

        fabSimulateVehicle.setOnClickListener(v -> {
            boolean triggered = trackingManager.simulateVehicleEntry();
            if (!triggered) {
                Toast.makeText(requireContext(),
                        "No alert: " + prefs.getChildName() + " isn't currently inside a walking-only zone.",
                        Toast.LENGTH_LONG).show();
            }
        });

fabSosPanic.setOnClickListener(v -> {
            // Raises an SOS alert (mirrored to the parent); our observer opens the alert screen.
            trackingManager.triggerSos();
        });

        updateRoleUI();
        updateDevModeUI();
        refreshMapData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
        trackingManager.addObserver(this);
        if (tvChildName != null) tvChildName.setText(prefs.getChildName());
        updateRoleUI();
        updateDevModeUI();
        refreshMapData();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
        trackingManager.removeObserver(this);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        polygonOverlays.clear();
        userMarker = null;
        if (carMarker != null) {
            mapView.getOverlays().remove(carMarker);
            carMarker = null;
        }
        if (mapView != null) {
            mapView.onDetach();
            mapView = null;
        }
    }

    public void updateRoleUI() {
        if (getContext() == null || fabAddGeofence == null) return;
        UserRole role = prefs.getUserRole();
        if (role == UserRole.PARENT) {
            fabAddGeofence.setVisibility(View.VISIBLE);
            fabSosPanic.setVisibility(View.GONE);
        } else {
            fabAddGeofence.setVisibility(View.GONE);
            fabSosPanic.setVisibility(View.VISIBLE);
        }
        updateStatusBadge();
    }

    private void updateDevModeUI() {
        if (getContext() == null || fabSimulateVehicle == null) return;
        boolean devMode = trackingManager.isDevMode();
        fabSimulateVehicle.setVisibility(devMode ? View.VISIBLE : View.GONE);
        updateStatusBadge();
    }

    private void updateStatusBadge() {
        if (tvStatusBadge == null) return;
        String status;
        if (trackingManager.hasActiveAlert()) {
            status = "Alert";
        } else if (trackingManager.getCurrentFix() == null) {
            status = prefs.getUserRole() == UserRole.PARENT ? "Waiting for child" : "Locating…";
        } else if (prefs.getUserRole() == UserRole.CHILD && trackingManager.getSavedGeofences().isEmpty()) {
            status = "No zones";
        } else {
            status = "Safe";
        }
        if (trackingManager.isDevMode()) {
            status += " (simulated)";
        }
        tvStatusBadge.setText(status);
    }

    private void recenterMap() {
        LocationFix fix = trackingManager.getCurrentFix();
        GeoPoint point = fix != null ? fix.getGeoPoint() : MockLocationService.DEFAULT_CENTER;
        mapView.getController().animateTo(point);
    }

    private void refreshMapData() {
        if (getContext() == null || mapView == null) return;

        // Clear existing polygon overlays
        for (Polygon poly : polygonOverlays) {
            mapView.getOverlays().remove(poly);
        }
        polygonOverlays.clear();

        // Draw active geofence polygons
        List<Geofence> geofences = trackingManager.getSavedGeofences();
        int fillColor = getResources().getColor(R.color.primary_polygon_fill);
        int strokeColor = getResources().getColor(R.color.primary);

        for (Geofence g : geofences) {
            if (g.getVertices().size() >= 3) {
                Polygon polygon = new Polygon(mapView);
                polygon.setPoints(g.getVertices());
                polygon.setFillColor(fillColor);
                polygon.setStrokeColor(strokeColor);
                polygon.setStrokeWidth(2.0f);

                polygonOverlays.add(polygon);
                mapView.getOverlays().add(0, polygon);
            }
        }

        // Update user position marker
        LocationFix fix = trackingManager.getCurrentFix();
        if (fix != null) {
            onLocationUpdated(fix);
        }

        mapView.invalidate();
    }

    @Override
    public void onLocationUpdated(LocationFix fix) {
        if (getActivity() == null || mapView == null) return;

        GeoPoint point = fix.getGeoPoint();
        String childName = prefs.getChildName();
        if (userMarker == null) {
            userMarker = new Marker(mapView);
            userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            mapView.getOverlays().add(userMarker);
        }
        userMarker.setTitle(childName);
        userMarker.setPosition(point);
        if (tvChildName != null) tvChildName.setText(childName);

        tvBatteryVal.setText(fix.getBatteryPercent() >= 0 ? fix.getBatteryPercent() + "%" : "--");
        tvNetworkVal.setText(fix.getNetwork());
        tvLocationCoords.setText(String.format(Locale.getDefault(), "%.5f, %.5f", fix.getLat(), fix.getLng()));
        updateStatusBadge();

        mapView.invalidate();
    }

    @Override
    public void onGeofencesChanged() {
        refreshMapData();
    }

    @Override
    public void onAlertTriggered(Geofence geofence, TrackingManager.AlertReason reason) {
        updateStatusBadge();
        if (getActivity() != null) {
            Intent intent = new Intent(requireActivity(), SafetyAlertActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        }
    }

    @Override
    public void onAlertDismissed() {
        updateStatusBadge();
    }

    @Override
    public void onDevModeChanged(boolean devMode) {
        updateDevModeUI();
    }

    @Override
    public void onCarSimulationStarted() {
        if (getActivity() == null || mapView == null) return;
        // Car marker will appear on first onCarLocationUpdated call
    }

    @Override
    public void onCarLocationUpdated(double lat, double lng) {
        if (getActivity() == null || mapView == null) return;
        GeoPoint carPoint = new GeoPoint(lat, lng);
        if (carMarker == null) {
            carMarker = new Marker(mapView);
            carMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            carMarker.setTitle("Vehicle");
            carMarker.setIcon(ContextCompat.getDrawable(
                    requireContext(), R.drawable.ic_car_top));
            mapView.getOverlays().add(carMarker);
        }
        carMarker.setPosition(carPoint);
        mapView.invalidate();
    }

    @Override
    public void onCarSimulationStopped() {
        if (mapView == null) return;
        if (carMarker != null) {
            mapView.getOverlays().remove(carMarker);
            carMarker = null;
            mapView.invalidate();
        }
    }
}
