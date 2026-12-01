package com.example.safe_zone.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.safe_zone.R;
import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.model.LocationFix;
import com.example.safe_zone.model.UserRole;
import com.example.safe_zone.service.TrackingManager;
import com.example.safe_zone.util.SharedPreferencesHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements TrackingManager.TrackingObserver {

    private static final int PERMISSION_REQUEST_CODE = 100;

    private TextView tvTitle, tvRoleBadge;
    private LinearLayout devModeBanner, criticalAlertBanner;
    private ViewPager2 viewPager;
    private BottomNavigationView bottomNav;

    private TrackingManager trackingManager;
    private SharedPreferencesHelper prefs;

    private DashboardFragment dashboardFragment;
    private ZonesFragment zonesFragment;
    private HistoryFragment historyFragment;
    private SafetyFragment safetyFragment;
    private ProfileFragment profileFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvTitle = findViewById(R.id.tv_title);
        tvRoleBadge = findViewById(R.id.tv_role_badge);
        devModeBanner = findViewById(R.id.dev_mode_banner);
        criticalAlertBanner = findViewById(R.id.critical_alert_banner);
        viewPager = findViewById(R.id.view_pager);
        bottomNav = findViewById(R.id.bottom_navigation);

        trackingManager = TrackingManager.getInstance(this);
        prefs = new SharedPreferencesHelper(this);

        // Long press title to toggle Developer Mode (Feature 4)
        tvTitle.setOnLongClickListener(v -> {
            boolean current = trackingManager.isDevMode();
            trackingManager.setDevMode(!current);
            String msg = !current
                    ? "Developer mode enabled: simulating a walk near Douglas College"
                    : "Developer mode disabled: using live GPS";
            Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
            return true;
        });

        criticalAlertBanner.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SafetyAlertActivity.class);
            startActivity(intent);
        });

        setupViewPager();
        setupBottomNav();

        updateRoleDisplay(prefs.getUserRole());
        checkPermissionsAndStartTracking();
    }

    private void setupViewPager() {
        dashboardFragment = new DashboardFragment();
        zonesFragment = new ZonesFragment();
        historyFragment = new HistoryFragment();
        safetyFragment = new SafetyFragment();
        profileFragment = new ProfileFragment();

        List<Fragment> fragmentList = new ArrayList<>();
        fragmentList.add(dashboardFragment);
        fragmentList.add(zonesFragment);
        fragmentList.add(historyFragment);
        fragmentList.add(safetyFragment);
        fragmentList.add(profileFragment);

        viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return fragmentList.get(position);
            }

            @Override
            public int getItemCount() {
                return fragmentList.size();
            }
        });

        viewPager.setUserInputEnabled(false);
        // Keep all 5 fragments alive so switching tabs never recreates them
        viewPager.setOffscreenPageLimit(4);
    }

    private void setupBottomNav() {
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_map) {
                viewPager.setCurrentItem(0, false);
                return true;
            } else if (itemId == R.id.navigation_zones) {
                viewPager.setCurrentItem(1, false);
                return true;
            } else if (itemId == R.id.navigation_history) {
                viewPager.setCurrentItem(2, false);
                return true;
            } else if (itemId == R.id.navigation_safety) {
                viewPager.setCurrentItem(3, false);
                return true;
            } else if (itemId == R.id.navigation_role) {
                viewPager.setCurrentItem(4, false);
                return true;
            }
            return false;
        });
    }

    public void onRoleChanged(UserRole newRole) {
        updateRoleDisplay(newRole);
        if (dashboardFragment != null) dashboardFragment.updateRoleUI();
    }

    private void updateRoleDisplay(UserRole role) {
        tvRoleBadge.setText(role.getDisplayName());
    }

    private void checkPermissionsAndStartTracking() {
        List<String> permissions = new ArrayList<>();
        permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
        permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.ACTIVITY_RECOGNITION);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS);
        }

        List<String> ungranted = new ArrayList<>();
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                ungranted.add(perm);
            }
        }

        if (!ungranted.isEmpty()) {
            ActivityCompat.requestPermissions(this, ungranted.toArray(new String[0]), PERMISSION_REQUEST_CODE);
        } else {
            trackingManager.startTracking();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean locationGranted = ContextCompat.checkSelfPermission(this,
                    Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission(this,
                    Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
            if (locationGranted || trackingManager.isDevMode()) {
                trackingManager.startTracking();
            } else {
                Toast.makeText(this, "Location permission is required for live tracking.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        trackingManager.addObserver(this);
        updateBanners();
    }

    @Override
    protected void onPause() {
        super.onPause();
        trackingManager.removeObserver(this);
    }

    private void updateBanners() {
        devModeBanner.setVisibility(trackingManager.isDevMode() ? View.VISIBLE : View.GONE);
        criticalAlertBanner.setVisibility(trackingManager.hasActiveAlert() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onLocationUpdated(LocationFix fix) {
        updateBanners();
    }

    @Override
    public void onAlertTriggered(Geofence geofence, TrackingManager.AlertReason reason) {
        updateBanners();
    }

    @Override
    public void onAlertDismissed() {
        updateBanners();
    }

    @Override
    public void onDevModeChanged(boolean devMode) {
        updateBanners();
    }
}
