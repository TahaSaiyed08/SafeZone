package com.example.safe_zone.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "emergency_contact")
public class EmergencyContactEntity {
    @PrimaryKey
    private int id = 1; // Single emergency contact row
    private String name;
    private String phone;

    public EmergencyContactEntity(String name, String phone) {
        this.id = 1;
        this.name = name;
        this.phone = phone;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
