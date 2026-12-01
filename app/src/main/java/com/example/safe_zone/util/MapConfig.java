package com.example.safe_zone.util;

import android.content.Context;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;

import java.io.File;

/**
 * Configures osmdroid with a compliant User-Agent (OpenStreetMap blocks generic
 * com.example.* package user-agents with HTTP 403) and an app-private cache path.
 */
public final class MapConfig {

    private static final String USER_AGENT = "SafeZone-CommuterSafety/1.0 (DouglasCollege-CSIS4175)";

    private MapConfig() {}

    public static void init(Context context) {
        Context appCtx = context.getApplicationContext();
        IConfigurationProvider config = Configuration.getInstance();
        config.setUserAgentValue(USER_AGENT);
        File basePath = new File(appCtx.getCacheDir(), "osmdroid");
        File tileCache = new File(basePath, "tiles");
        // Ensure cache directories exist in app-private storage (no storage permission needed on Android 14).
        if (!tileCache.exists()) {
            //noinspection ResultOfMethodCallIgnored
            tileCache.mkdirs();
        }
        config.setOsmdroidBasePath(basePath);
        config.setOsmdroidTileCache(tileCache);
    }
}
