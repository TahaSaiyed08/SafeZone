package com.example.safe_zone.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.safe_zone.R;
import com.example.safe_zone.db.AppDatabase;
import com.example.safe_zone.db.EmergencyContactEntity;
import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.model.LocationFix;
import com.example.safe_zone.model.UserRole;
import com.example.safe_zone.service.MockLocationService;
import com.example.safe_zone.service.TrackingManager;
import com.example.safe_zone.util.MapConfig;
import com.example.safe_zone.util.SharedPreferencesHelper;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

public class SafetyAlertActivity extends AppCompatActivity {

    private MapView mapView;
    private TextView tvAlertTitle, tvAlertMainText, tvAlertSubText;
    private Button btnCall, btnDismiss;

    private TrackingManager trackingManager;
    private AppDatabase db;
    private SharedPreferencesHelper prefs;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MapConfig.init(this);
        setContentView(R.layout.activity_safety_alert);

        mapView = findViewById(R.id.map_alert);
        tvAlertTitle = findViewById(R.id.tv_alert_title);
        tvAlertMainText = findViewById(R.id.tv_alert_main_text);
        tvAlertSubText = findViewById(R.id.tv_alert_sub_text);
        btnCall = findViewById(R.id.btn_alert_call);
        btnDismiss = findViewById(R.id.btn_alert_dismiss);

        trackingManager = TrackingManager.getInstance(this);
        db = AppDatabase.getInstance(this);
        prefs = new SharedPreferencesHelper(this);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(false);
        mapView.getController().setZoom(16.0);

        btnDismiss.setOnClickListener(v -> {
            trackingManager.dismissAlert();
            finish();
        });

        render();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // A newer alert arrived while this screen was already showing.
        render();
    }

    private void render() {
        String childName = prefs.getChildName();
        LocationFix fix = trackingManager.getCurrentFix();
        GeoPoint center = fix != null ? fix.getGeoPoint() : MockLocationService.DEFAULT_CENTER;
        mapView.getOverlays().clear();
        mapView.getController().setCenter(center);

        Geofence alertZone = trackingManager.getTriggeredAlertGeofence();
        TrackingManager.AlertReason reason = trackingManager.getAlertReason();
        String zoneName = alertZone != null ? alertZone.getName() : "the safe zone";
        boolean isParent = prefs.getUserRole() == UserRole.PARENT;

        if (reason == TrackingManager.AlertReason.SOS) {
            tvAlertTitle.setText("Emergency SOS");
            if (isParent) {
                tvAlertMainText.setText(childName + " pressed the SOS button");
                tvAlertSubText.setText("Call " + childName + " or your emergency contact right away.");
            } else {
                tvAlertMainText.setText("SOS sent to your parent");
                tvAlertSubText.setText("Your parent has been alerted with your location. Call your emergency contact below.");
            }
            btnDismiss.setText("Cancel SOS");
        } else if (reason == TrackingManager.AlertReason.TRANSIT_VIOLATION) {
            int speedKmh = fix != null ? (int) Math.round(fix.getSpeed() * 3.6) : 0;
            tvAlertTitle.setText("Alert: Transit Mode Changed");
            tvAlertMainText.setText(childName + " detected moving in vehicle at " + speedKmh
                    + " km/h inside walking-only zone '" + zoneName + "'");
            tvAlertSubText.setText("Unusual transit detected. " + childName
                    + " has entered vehicle movement mode inside a walking-only safe area.");
            btnDismiss.setText("Dismiss");
        } else if (reason == TrackingManager.AlertReason.EXITED_ZONE) {
            tvAlertTitle.setText("Alert: Left Safe Zone");
            tvAlertMainText.setText(childName + " has left the safe zone '" + zoneName + "'");
            tvAlertSubText.setText(childName
                    + " is no longer inside the designated safe zone. Check in to make sure everything is okay.");
            btnDismiss.setText("Dismiss");
        } else {
            tvAlertTitle.setText("No Active Alert");
            tvAlertMainText.setText("Everything looks okay");
            tvAlertSubText.setText("There is no active safety alert right now.");
            btnDismiss.setText("Close");
        }

        if (alertZone != null && alertZone.getVertices().size() >= 3) {
            Polygon polygon = new Polygon(mapView);
            polygon.setPoints(alertZone.getVertices());
            polygon.setFillColor(getResources().getColor(R.color.error_polygon_fill));
            polygon.setStrokeColor(getResources().getColor(R.color.error));
            polygon.setStrokeWidth(2.0f);
            mapView.getOverlays().add(polygon);
        }

        if (fix != null) {
            Marker marker = new Marker(mapView);
            marker.setPosition(fix.getGeoPoint());
            marker.setTitle(childName);
            mapView.getOverlays().add(marker);
        }
        mapView.invalidate();

        EmergencyContactEntity contact = db.emergencyContactDao().getContact();
        String contactName = contact != null ? contact.getName() : "Emergency Contact";
        String contactPhone = contact != null && contact.getPhone() != null ? contact.getPhone().trim() : "";

        btnCall.setText("Call " + contactName);
        btnCall.setOnClickListener(v -> {
            if (contactPhone.isEmpty()) {
                Toast.makeText(this, "No emergency contact set. Add one in the Safety tab.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            try {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(contactPhone))));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "No dialer app available.", Toast.LENGTH_SHORT).show();
            }
        });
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
