package com.example.safe_zone.db;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {GeofenceEntity.class, TelemetryEntity.class, EmergencyContactEntity.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract GeofenceDao geofenceDao();
    public abstract TelemetryDao telemetryDao();
    public abstract EmergencyContactDao emergencyContactDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "safezone_database"
                    ).allowMainThreadQueries() // Simple thread access for fast response
                    .addCallback(new RoomDatabase.Callback() {
                        @Override
                        public void onCreate(@NonNull SupportSQLiteDatabase db) {
                            super.onCreate(db);
                            db.execSQL("INSERT OR IGNORE INTO emergency_contact (id, name, phone) VALUES (1, 'Mom (Sarah)', '+1 (604) 555-0199')");
                        }
                    })
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
