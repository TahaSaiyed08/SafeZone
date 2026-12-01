package com.example.safe_zone.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

import com.example.safe_zone.R;
import com.example.safe_zone.db.AppDatabase;
import com.example.safe_zone.db.EmergencyContactEntity;
import com.example.safe_zone.model.UserRole;
import com.example.safe_zone.util.SharedPreferencesHelper;
import com.google.android.material.button.MaterialButton;

public class SafetyFragment extends Fragment {

    private TextView tvContactName, tvContactPhone, tvZoneExitDesc, tvTransitDesc;
    private Button btnEditContact;
    private MaterialButton btnCallContact;
    private SwitchCompat switchZoneExit, switchTransit;

    private AppDatabase db;
    private SharedPreferencesHelper prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_safety, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvContactName = view.findViewById(R.id.tv_contact_name);
        tvContactPhone = view.findViewById(R.id.tv_contact_phone);
        tvZoneExitDesc = view.findViewById(R.id.tv_zone_exit_desc);
        tvTransitDesc = view.findViewById(R.id.tv_transit_desc);
        btnEditContact = view.findViewById(R.id.btn_edit_contact);
        btnCallContact = view.findViewById(R.id.btn_call_contact);
        switchZoneExit = view.findViewById(R.id.switch_zone_exit);
        switchTransit = view.findViewById(R.id.switch_transit);

        db = AppDatabase.getInstance(requireContext());
        prefs = new SharedPreferencesHelper(requireContext());

        switchZoneExit.setChecked(prefs.isZoneExitAlertsEnabled());
        switchTransit.setChecked(prefs.isTransitAlertsEnabled());

        switchZoneExit.setOnCheckedChangeListener((buttonView, isChecked) -> prefs.setZoneExitAlertsEnabled(isChecked));
        switchTransit.setOnCheckedChangeListener((buttonView, isChecked) -> prefs.setTransitAlertsEnabled(isChecked));

        btnEditContact.setOnClickListener(v -> showEditContactDialog());

        btnCallContact.setOnClickListener(v -> {
            String phone = tvContactPhone.getText().toString().trim();
            if (!phone.isEmpty()) {
                try {
                    startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone))));
                } catch (android.content.ActivityNotFoundException e) {
                    Toast.makeText(requireContext(), "No dialer app available.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        refreshUI();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUI();
    }

    private void refreshUI() {
        if (getContext() == null) return;
        String childName = prefs.getChildName();
        if (tvZoneExitDesc != null) {
            tvZoneExitDesc.setText("Notify me the moment " + childName + " leaves any safe zone");
        }
        if (tvTransitDesc != null) {
            tvTransitDesc.setText("Notify me if " + childName + " is moving in a vehicle inside a walking-only zone");
        }

        boolean isChild = prefs.getUserRole() == UserRole.CHILD;
        if (btnEditContact != null) {
            btnEditContact.setVisibility(isChild ? View.GONE : View.VISIBLE);
        }
        if (switchZoneExit != null) {
            switchZoneExit.setEnabled(!isChild);
        }
        if (switchTransit != null) {
            switchTransit.setEnabled(!isChild);
        }

        loadEmergencyContact();
    }

    private void loadEmergencyContact() {
        if (getContext() == null) return;
        EmergencyContactEntity contact = db.emergencyContactDao().getContact();
        if (contact == null) {
            contact = new EmergencyContactEntity("Mom (Sarah)", "+1 (604) 555-0199");
            db.emergencyContactDao().setContact(contact);
        }
        tvContactName.setText(contact.getName());
        tvContactPhone.setText(contact.getPhone());
    }

    private void showEditContactDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_contact, null);
        EditText etName = dialogView.findViewById(R.id.et_contact_name);
        EditText etPhone = dialogView.findViewById(R.id.et_contact_phone);

        etName.setText(tvContactName.getText().toString());
        etPhone.setText(tvContactPhone.getText().toString());

        new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String phone = etPhone.getText().toString().trim();

                    if (name.isEmpty() || phone.isEmpty()) {
                        Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!android.util.Patterns.PHONE.matcher(phone).matches()) {
                        Toast.makeText(requireContext(), "Please enter a valid phone number", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // SQLite Create / Update Operation
                    db.emergencyContactDao().setContact(new EmergencyContactEntity(name, phone));
                    loadEmergencyContact();
                })
                .show();
    }
}
