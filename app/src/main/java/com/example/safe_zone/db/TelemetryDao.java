package com.example.safe_zone.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface TelemetryDao {
    @Query("SELECT * FROM telemetry_fixes ORDER BY timestampMs DESC LIMIT 100")
    List<TelemetryEntity> getRecentFixes();

    @Insert
    void insert(TelemetryEntity fix);

    @Query("DELETE FROM telemetry_fixes WHERE id NOT IN (SELECT id FROM telemetry_fixes ORDER BY timestampMs DESC LIMIT 1000)")
    void pruneOld();

    @Query("DELETE FROM telemetry_fixes")
    void clearAll();
}
