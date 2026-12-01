package com.example.safe_zone.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.safe_zone.R;
import com.example.safe_zone.model.UserRole;
import com.example.safe_zone.service.CloudSyncManager;
import com.example.safe_zone.service.TrackingManager;
import com.example.safe_zone.util.SharedPreferencesHelper;

import java.security.SecureRandom;

public class ProfileFragment extends Fragment {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private TextView tvActiveRoleTitle, tvActiveRoleDesc, tvCloudStatus, tvUserEmail;
    private RadioGroup rgRoles;
    private RadioButton rbParent, rbChild;
    private EditText etFamilyCode;
    private Button btnGenerateCode, btnSaveCode, btnLogout;

    private SharedPreferencesHelper prefs;
    private CloudSyncManager cloud;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvActiveRoleTitle = view.findViewById(R.id.tv_active_role_title);
        tvActiveRoleDesc = view.findViewById(R.id.tv_active_role_desc);
        rgRoles = view.findViewById(R.id.rg_roles);
        rbParent = view.findViewById(R.id.rb_role_parent);
        rbChild = view.findViewById(R.id.rb_role_child);

        tvCloudStatus = view.findViewById(R.id.tv_cloud_status);
        etFamilyCode = view.findViewById(R.id.et_family_code);
        btnGenerateCode = view.findViewById(R.id.btn_generate_code);
        btnSaveCode = view.findViewById(R.id.btn_save_code);
        tvUserEmail = view.findViewById(R.id.tv_user_email);
        btnLogout = view.findViewById(R.id.btn_logout);

        prefs = new SharedPreferencesHelper(requireContext());
        cloud = CloudSyncManager.getInstance(requireContext());

        // Show signed-in email
        String email = prefs.getUserEmail();
        tvUserEmail.setText(email.isEmpty() ? "Guest" : email);

        // Logout: clear session and return to login screen
        btnLogout.setOnClickListener(v -> {
            prefs.setLoggedIn(false);
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        UserRole currentRole = prefs.getUserRole();
        if (currentRole == UserRole.PARENT) {
            rbParent.setChecked(true);
        } else {
            rbChild.setChecked(true);
        }

        updateRoleDisplay(currentRole);

        rgRoles.setOnCheckedChangeListener((group, checkedId) -> {
            UserRole newRole = (checkedId == R.id.rb_role_parent) ? UserRole.PARENT : UserRole.CHILD;
            prefs.setUserRole(newRole);
            updateRoleDisplay(newRole);
            TrackingManager.getInstance(requireContext()).onRoleChanged();

            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).onRoleChanged(newRole);
            }
        });

        etFamilyCode.setText(cloud.getFamilyCode());
        updateCloudStatus();

        EditText etChildName = view.findViewById(R.id.et_child_name);
        Button btnSaveChildName = view.findViewById(R.id.btn_save_child_name);
        etChildName.setText(prefs.getChildName());
        btnSaveChildName.setOnClickListener(v -> {
            String name = etChildName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "Enter a name first.", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.setChildName(name);
            Toast.makeText(requireContext(), "Child name saved.", Toast.LENGTH_SHORT).show();
        });

        btnGenerateCode.setOnClickListener(v -> {
            String code = generateFamilyCode();
            etFamilyCode.setText(code);
            saveFamilyCode(code);
            Toast.makeText(requireContext(),
                    "Family code " + code + " generated — enter it on the other device too.",
                    Toast.LENGTH_LONG).show();
        });

        btnSaveCode.setOnClickListener(v -> {
            String code = etFamilyCode.getText().toString().trim();
            if (code.isEmpty()) {
                Toast.makeText(requireContext(), "Enter or generate a family code first.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!code.matches("[A-Za-z0-9]{4,32}")) {
                Toast.makeText(requireContext(), "Family code must be 4-32 letters or digits.", Toast.LENGTH_SHORT).show();
                return;
            }
            saveFamilyCode(code);
            Toast.makeText(requireContext(), "Saved. Syncing with family code " + code.toUpperCase(java.util.Locale.ROOT), Toast.LENGTH_SHORT).show();
        });
    }

    private void saveFamilyCode(String code) {
        cloud.setFamilyCode(code);
        TrackingManager.getInstance(requireContext()).onRoleChanged();
        updateCloudStatus();
    }

    private String generateFamilyCode() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }

    private void updateCloudStatus() {
        if (!cloud.isAvailable()) {
            tvCloudStatus.setText("Cloud sync not configured on this build (no google-services.json) — the app runs fully offline on local SQLite.");
        } else if (cloud.getFamilyCode() == null || cloud.getFamilyCode().trim().isEmpty()) {
            tvCloudStatus.setText("Cloud ready — set a family code to start bridging with the other device.");
        } else {
            tvCloudStatus.setText("Connected — syncing live with family code " + cloud.getFamilyCode());
        }
    }

    private void updateRoleDisplay(UserRole role) {
        if (role == UserRole.PARENT) {
            tvActiveRoleTitle.setText("Active Role: Parent / Guardian");
            tvActiveRoleDesc.setText(R.string.role_parent_desc);
        } else {
            tvActiveRoleTitle.setText("Active Role: Child / Monitored User");
            tvActiveRoleDesc.setText(R.string.role_child_desc);
        }
    }
}
