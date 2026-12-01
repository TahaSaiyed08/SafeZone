package com.example.safe_zone.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Delete;

import java.util.List;

@Dao
public interface GeofenceDao {
    @Query("SELECT * FROM geofences")
    List<GeofenceEntity> getAllGeofences();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(GeofenceEntity geofence);

    @Delete
    void delete(GeofenceEntity geofence);

    @Query("DELETE FROM geofences WHERE id = :id")
    void deleteById(String id);
}
