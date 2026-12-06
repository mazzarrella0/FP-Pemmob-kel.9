package com.kel9.hematin.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
        entities = {VehicleProfileEntity.class, TripRecordEntity.class},
        version = 1,
        exportSchema = false
)
public abstract class HematinDatabase extends RoomDatabase {

    private static volatile HematinDatabase INSTANCE;

    public abstract VehicleProfileDao vehicleProfileDao();

    public abstract TripRecordDao tripRecordDao();

    public static HematinDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (HematinDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    HematinDatabase.class,
                                    "hematin_local.db"
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                    seedDefaultsIfEmpty(INSTANCE);
                }
            }
        }
        return INSTANCE;
    }

    private static void seedDefaultsIfEmpty(HematinDatabase db) {
        new Thread(() -> {
            VehicleProfileDao dao = db.vehicleProfileDao();
            if (dao.countProfilesSync() == 0) {
                long now = System.currentTimeMillis();
                dao.insert(new VehicleProfileEntity(
                        "Honda Vario 160 (Harian)",
                        "Motor",
                        "Pertalite",
                        45.0,
                        10000.0,
                        true,
                        now
                ));
                dao.insert(new VehicleProfileEntity(
                        "Toyota Avanza 1.5 (Keluarga)",
                        "Mobil",
                        "Pertamax",
                        14.0,
                        12950.0,
                        false,
                        now - 1000L
                ));
            }
        }).start();
    }
}
