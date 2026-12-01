package com.example.safe_zone.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.safe_zone.R;
import com.example.safe_zone.adapter.TelemetryAdapter;
import com.example.safe_zone.db.AppDatabase;
import com.example.safe_zone.db.TelemetryEntity;
import com.example.safe_zone.model.LocationFix;
import com.example.safe_zone.model.UserRole;
import com.example.safe_zone.util.SharedPreferencesHelper;

import java.util.ArrayList;
import java.util.List;

public class HistoryFragment extends Fragment {

    private RecyclerView rvHistory;
    private LinearLayout emptyState;
    private Button btnClearHistory;

    private TelemetryAdapter adapter;
    private AppDatabase db;
    private SharedPreferencesHelper prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvHistory = view.findViewById(R.id.rv_history);
        emptyState = view.findViewById(R.id.empty_state);
        btnClearHistory = view.findViewById(R.id.btn_clear_history);

        db = AppDatabase.getInstance(requireContext());
        prefs = new SharedPreferencesHelper(requireContext());

        rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TelemetryAdapter();
        rvHistory.setAdapter(adapter);

        btnClearHistory.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Clear history?")
                .setMessage("All recorded location fixes on this device will be deleted.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clear", (d, w) -> {
                    db.telemetryDao().clearAll();
                    loadHistory();
                })
                .show());

        loadHistory();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadHistory();
    }

    private void loadHistory() {
        if (getContext() == null) return;

        List<TelemetryEntity> entities = db.telemetryDao().getRecentFixes();
        List<LocationFix> fixes = new ArrayList<>();

        for (TelemetryEntity entity : entities) {
            fixes.add(new LocationFix(
                    entity.getLat(),
                    entity.getLng(),
                    entity.getAccuracy(),
                    entity.getSpeed(),
                    entity.getTimestampMs(),
                    entity.getBatteryPercent(),
                    entity.getNetwork()
            ));
        }

        adapter.setItems(fixes);

        boolean isChild = prefs != null && prefs.getUserRole() == UserRole.CHILD;
        if (fixes.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            rvHistory.setVisibility(View.GONE);
            btnClearHistory.setVisibility(View.GONE);
        } else {
            emptyState.setVisibility(View.GONE);
            rvHistory.setVisibility(View.VISIBLE);
            btnClearHistory.setVisibility(isChild ? View.GONE : View.VISIBLE);
        }
    }
}
