package com.example.safe_zone.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.safe_zone.R;
import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.model.GeofenceType;
import com.example.safe_zone.model.LocationFix;
import com.example.safe_zone.service.MockLocationService;
import com.example.safe_zone.service.TrackingManager;
import com.example.safe_zone.util.MapConfig;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AddGeofenceActivity extends AppCompatActivity {

    private MapView mapView;
    private Button btnCancel, btnSaveBoundary;
    private TextView tvInstructionBadge;
    private FloatingActionButton fabRecenter, fabUndo, fabClear;

    private final List<GeoPoint> points = new ArrayList<>();
    private final List<Marker> pointMarkers = new ArrayList<>();
    private Polygon currentPolygon;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MapConfig.init(this);
        setContentView(R.layout.activity_add_geofence);

        mapView = findViewById(R.id.map_add_geofence);
        btnCancel = findViewById(R.id.btn_cancel);
        btnSaveBoundary = findViewById(R.id.btn_save_boundary);
        tvInstructionBadge = findViewById(R.id.tv_instruction_badge);

        fabRecenter = findViewById(R.id.fab_recenter_add);
        fabUndo = findViewById(R.id.fab_undo);
        fabClear = findViewById(R.id.fab_clear);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(17.0);

        LocationFix fix = TrackingManager.getInstance(this).getCurrentFix();
        GeoPoint center = fix != null ? fix.getGeoPoint() : MockLocationService.DEFAULT_CENTER;
        mapView.getController().setCenter(center);

        btnCancel.setOnClickListener(v -> finish());
        fabRecenter.setOnClickListener(v -> {
            LocationFix latest = TrackingManager.getInstance(this).getCurrentFix();
            mapView.getController().animateTo(latest != null ? latest.getGeoPoint() : center);
        });

        fabUndo.setOnClickListener(v -> undoLastPoint());
        fabClear.setOnClickListener(v -> clearAllPoints());

        btnSaveBoundary.setOnClickListener(v -> saveBoundary());

        // Map Tap Listener for dropping vertices
        MapEventsOverlay eventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                addPoint(p);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        mapView.getOverlays().add(0, eventsOverlay);
    }

    private void addPoint(GeoPoint point) {
        points.add(point);

        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        mapView.getOverlays().add(marker);
        pointMarkers.add(marker);

        updatePolygonOverlay();
    }

    private void undoLastPoint() {
        if (points.isEmpty()) return;
        int lastIndex = points.size() - 1;
        points.remove(lastIndex);

        Marker marker = pointMarkers.remove(lastIndex);
        mapView.getOverlays().remove(marker);

        updatePolygonOverlay();
    }

    private void clearAllPoints() {
        if (points.isEmpty()) return;
        points.clear();
        for (Marker m : pointMarkers) {
            mapView.getOverlays().remove(m);
        }
        pointMarkers.clear();

        updatePolygonOverlay();
    }

    private void updatePolygonOverlay() {
        if (currentPolygon != null) {
            mapView.getOverlays().remove(currentPolygon);
            currentPolygon = null;
        }

        if (points.size() >= 3) {
            currentPolygon = new Polygon(mapView);
            currentPolygon.setPoints(points);
            currentPolygon.setFillColor(getResources().getColor(R.color.primary_polygon_fill));
            currentPolygon.setStrokeColor(getResources().getColor(R.color.primary));
            currentPolygon.setStrokeWidth(2.0f);
            mapView.getOverlays().add(1, currentPolygon);
        }

        boolean hasPoints = !points.isEmpty();
        fabUndo.setVisibility(hasPoints ? View.VISIBLE : View.GONE);
        fabClear.setVisibility(hasPoints ? View.VISIBLE : View.GONE);

        if (points.isEmpty()) {
            tvInstructionBadge.setText("Tap map to drop boundary points");
        } else if (points.size() < 3) {
            tvInstructionBadge.setText(points.size() + " points dropped (Need >= 3 points)");
        } else {
            tvInstructionBadge.setText(points.size() + " points dropped (Ready to save)");
        }

        mapView.invalidate();
    }

    private void saveBoundary() {
        if (points.size() < 3) {
            Toast.makeText(this, "Drop at least 3 points to trace a boundary.", Toast.LENGTH_SHORT).show();
            return;
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_save_geofence, null);
        EditText etName = dialogView.findViewById(R.id.et_zone_name);
        RadioButton rbWalkingOnly = dialogView.findViewById(R.id.rb_walking_only);

        new AlertDialog.Builder(this)
                .setView(dialogView)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) name = "Unnamed Zone";

                    GeofenceType type = rbWalkingOnly.isChecked() ? GeofenceType.WALKING_ONLY : GeofenceType.GENERAL;

                    Geofence geofence = new Geofence(
                            UUID.randomUUID().toString(),
                            name,
                            new ArrayList<>(points),
                            type
                    );

                    // SQLite Insert Operation via Room, mirrored to the cloud for the Child device
                    TrackingManager.getInstance(this).saveGeofence(geofence);

                    Toast.makeText(this, "Saved safe zone \"" + name + "\"", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }
}
