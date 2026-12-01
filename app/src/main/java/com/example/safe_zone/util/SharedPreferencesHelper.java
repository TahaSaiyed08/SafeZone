package com.example.safe_zone.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.safe_zone.model.UserRole;

public class SharedPreferencesHelper {
    private static final String PREF_NAME = "safezone_prefs";
    private static final String KEY_USER_ROLE = "user_role";
    private static final String KEY_ZONE_EXIT_ALERTS = "zone_exit_alerts";
    private static final String KEY_TRANSIT_ALERTS = "transit_alerts";
    private static final String KEY_DEV_MODE = "dev_mode";
    private static final String KEY_FAMILY_CODE = "family_code";
    private static final String KEY_CHILD_NAME = "child_name";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_USER_EMAIL = "user_email";

    private final SharedPreferences prefs;

    public SharedPreferencesHelper(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public UserRole getUserRole() {
        String roleStr = prefs.getString(KEY_USER_ROLE, UserRole.PARENT.name());
        try {
            return UserRole.valueOf(roleStr);
        } catch (Exception e) {
            return UserRole.PARENT;
        }
    }

    public void setUserRole(UserRole role) {
        prefs.edit().putString(KEY_USER_ROLE, role.name()).apply();
    }

    public boolean isZoneExitAlertsEnabled() {
        return prefs.getBoolean(KEY_ZONE_EXIT_ALERTS, true);
    }

    public void setZoneExitAlertsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ZONE_EXIT_ALERTS, enabled).apply();
    }

    public boolean isTransitAlertsEnabled() {
        return prefs.getBoolean(KEY_TRANSIT_ALERTS, true);
    }

    public void setTransitAlertsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TRANSIT_ALERTS, enabled).apply();
    }

    public boolean isDevMode() {
        return prefs.getBoolean(KEY_DEV_MODE, false);
    }

    public void setDevMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DEV_MODE, enabled).apply();
    }

    /** Display name of the monitored child (previously hardcoded as "Alex"). */
    public String getChildName() {
        String name = prefs.getString(KEY_CHILD_NAME, "Alex");
        return name == null || name.trim().isEmpty() ? "Alex" : name;
    }

    public void setChildName(String name) {
        prefs.edit().putString(KEY_CHILD_NAME, name != null ? name.trim() : "").apply();
    }

    /** Shared pairing code: the Parent and Child devices must enter the same code
     *  so CloudSyncManager knows which Firebase Realtime Database path to bridge. */
    public String getFamilyCode() {
        return prefs.getString(KEY_FAMILY_CODE, "");
    }

    public void setFamilyCode(String code) {
        prefs.edit().putString(KEY_FAMILY_CODE, code != null ? code.trim().toUpperCase(java.util.Locale.ROOT) : "").apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, false);
    }

    public void setLoggedIn(boolean loggedIn) {
        prefs.edit().putBoolean(KEY_LOGGED_IN, loggedIn).apply();
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    public void setUserEmail(String email) {
        prefs.edit().putString(KEY_USER_EMAIL, email != null ? email.trim() : "").apply();
    }
}
