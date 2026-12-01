package com.example.safe_zone.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.safe_zone.R;
import com.example.safe_zone.adapter.GeofenceAdapter;
import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.model.LocationFix;
import com.example.safe_zone.model.UserRole;
import com.example.safe_zone.service.TrackingManager;
import com.example.safe_zone.util.SharedPreferencesHelper;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class ZonesFragment extends Fragment implements GeofenceAdapter.OnGeofenceDeleteListener, TrackingManager.TrackingObserver {

    private RecyclerView rvZones;
    private LinearLayout emptyState;
    private ExtendedFloatingActionButton fabNewZone;

    private GeofenceAdapter adapter;
    private SharedPreferencesHelper prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_zones, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvZones = view.findViewById(R.id.rv_zones);
        emptyState = view.findViewById(R.id.empty_state);
        fabNewZone = view.findViewById(R.id.fab_new_zone);

        prefs = new SharedPreferencesHelper(requireContext());

        rvZones.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new GeofenceAdapter(this);
        rvZones.setAdapter(adapter);

        fabNewZone.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddGeofenceActivity.class);
            startActivity(intent);
        });

        loadGeofences();
    }

    @Override
    public void onResume() {
        super.onResume();
        TrackingManager.getInstance(requireContext()).addObserver(this);
        loadGeofences();
    }

    @Override
    public void onPause() {
        super.onPause();
        TrackingManager.getInstance(requireContext()).removeObserver(this);
    }

    @Override
    public void onLocationUpdated(LocationFix fix) {}

    @Override
    public void onAlertTriggered(Geofence geofence, TrackingManager.AlertReason reason) {}

    @Override
    public void onAlertDismissed() {}

    @Override
    public void onDevModeChanged(boolean devMode) {}

    @Override
    public void onGeofencesChanged() {
        loadGeofences();
    }

    private void loadGeofences() {
        if (getContext() == null) return;

        UserRole role = prefs.getUserRole();
        boolean isChild = role == UserRole.CHILD;

        adapter.setReadOnly(isChild);
        fabNewZone.setVisibility(isChild ? View.GONE : View.VISIBLE);

        List<Geofence> list = TrackingManager.getInstance(requireContext()).getSavedGeofences();
        adapter.setItems(list);

        if (list.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            rvZones.setVisibility(View.GONE);
        } else {
            emptyState.setVisibility(View.GONE);
            rvZones.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onDelete(Geofence geofence, int position) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Geofence?")
                .setMessage("Are you sure you want to delete \"" + geofence.getName() + "\"?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    // SQLite Delete Operation, mirrored to the cloud for the Child device
                    TrackingManager.getInstance(requireContext()).deleteGeofence(geofence.getId());
                    loadGeofences();

                    Snackbar.make(rvZones, "Deleted \"" + geofence.getName() + "\"", Snackbar.LENGTH_LONG)
                            .setAction("Undo", v -> {
                                // SQLite Restore / Create Operation
                                TrackingManager.getInstance(requireContext()).saveGeofence(geofence);
                                loadGeofences();
                            })
                            .show();
                })
                .show();
    }
}
