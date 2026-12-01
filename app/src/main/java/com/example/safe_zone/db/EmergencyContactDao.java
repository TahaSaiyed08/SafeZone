package com.example.safe_zone.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface EmergencyContactDao {
    @Query("SELECT * FROM emergency_contact WHERE id = 1 LIMIT 1")
    EmergencyContactEntity getContact();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void setContact(EmergencyContactEntity contact);
}
