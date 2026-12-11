package com.example.hematin;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.Locale;

public class TripHistoryDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "hematin_history.db";
    private static final int DATABASE_VERSION = 3;

    public static final String TABLE_HISTORY = "trip_history";
    public static final String TABLE_MONITORING = "monitoring_sessions";

    public TripHistoryDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String CREATE_TABLE = "CREATE TABLE " + TABLE_HISTORY + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "destination TEXT, "
                + "distance REAL, "
                + "duration REAL, "
                + "efficiency REAL, "
                + "fuel_needed REAL, "
                + "total_cost REAL, "
                + "created_at TEXT"
                + ")";

        db.execSQL(CREATE_TABLE);
        createMonitoringTable(db);
    }

    private void createMonitoringTable(SQLiteDatabase db) {

        String CREATE_MONITORING_TABLE =
                "CREATE TABLE IF NOT EXISTS " + TABLE_MONITORING + " ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "duration_seconds INTEGER, "
                        + "distance_meters REAL, "
                        + "average_speed REAL, "
                        + "maximum_speed REAL, "
                        + "acceleration_events INTEGER, "
                        + "deceleration_events INTEGER, "
                        + "eco_score INTEGER DEFAULT -1, "
                        + "eco_category TEXT, "
                        + "eco_tip TEXT, "
                        + "created_at TEXT"
                        + ")";

        db.execSQL(CREATE_MONITORING_TABLE);
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        if (oldVersion < 2) {
            createMonitoringTable(db);

        } else if (oldVersion < 3) {

            db.execSQL(
                    "ALTER TABLE " + TABLE_MONITORING
                            + " ADD COLUMN eco_score INTEGER DEFAULT -1"
            );

            db.execSQL(
                    "ALTER TABLE " + TABLE_MONITORING
                            + " ADD COLUMN eco_category TEXT"
            );

            db.execSQL(
                    "ALTER TABLE " + TABLE_MONITORING
                            + " ADD COLUMN eco_tip TEXT"
            );
        }
    }

    // =====================================
    // INSERT RIWAYAT ESTIMASI BBM
    // =====================================

    // RIWAYAT ESTIMASI BBM: simpan tujuan, rute, efisiensi, kebutuhan BBM, biaya, dan waktu ke SQLite.
    public boolean insertTrip(
            String destination,
            double distance,
            double duration,
            double efficiency,
            double fuelNeeded,
            double totalCost,
            String createdAt) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("destination", destination);
        values.put("distance", distance);
        values.put("duration", duration);
        values.put("efficiency", efficiency);
        values.put("fuel_needed", fuelNeeded);
        values.put("total_cost", totalCost);
        values.put("created_at", createdAt);

        long result = db.insert(TABLE_HISTORY, null, values);

        return result != -1;
    }

    public Cursor getAllHistory() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM " + TABLE_HISTORY + " ORDER BY id DESC",
                null
        );
    }

    // =====================================
    // INSERT RIWAYAT DRIVING MONITOR
    // =====================================

    public boolean insertMonitoringSession(
            long durationSeconds,
            float distanceMeters,
            float averageSpeed,
            float maximumSpeed,
            int accelerationEvents,
            int decelerationEvents,
            String createdAt) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("duration_seconds", durationSeconds);
        values.put("distance_meters", distanceMeters);
        values.put("average_speed", averageSpeed);
        values.put("maximum_speed", maximumSpeed);
        values.put("acceleration_events", accelerationEvents);
        values.put("deceleration_events", decelerationEvents);
        values.put("created_at", createdAt);

        long result = db.insert(TABLE_MONITORING, null, values);

        return result != -1;
    }

    // RIWAYAT DRIVING MONITOR: simpan ringkasan GPS, jumlah kejadian, skor, kategori, dan saran awal per sesi.
    public long insertMonitoringSession(
            long durationSeconds,
            float distanceMeters,
            float averageSpeed,
            float maximumSpeed,
            int accelerationEvents,
            int decelerationEvents,
            int ecoScore,
            String ecoCategory,
            String ecoTip,
            String createdAt) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("duration_seconds", durationSeconds);
        values.put("distance_meters", distanceMeters);
        values.put("average_speed", averageSpeed);
        values.put("maximum_speed", maximumSpeed);
        values.put("acceleration_events", accelerationEvents);
        values.put("deceleration_events", decelerationEvents);
        values.put("eco_score", ecoScore);
        values.put("eco_category", ecoCategory);
        values.put("eco_tip", ecoTip);
        values.put("created_at", createdAt);

        long result = db.insert(TABLE_MONITORING, null, values);

        return result;
    }

    // LAPORAN AI ECO-DRIVING: perbarui saran pada baris sesi yang sama menggunakan ID sesi.
    public boolean updateMonitoringEcoTip(long sessionId, String ecoTip) {
        ContentValues values = new ContentValues();
        values.put("eco_tip", ecoTip);

        int updatedRows = getWritableDatabase().update(
                TABLE_MONITORING,
                values,
                "id = ?",
                new String[]{String.valueOf(sessionId)}
        );

        return updatedRows > 0;
    }


    public Cursor getAllMonitoringSessions() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM " + TABLE_MONITORING + " ORDER BY id DESC",
                null
        );
    }

    // =====================================
    // HAPUS SATU RIWAYAT
    // =====================================

    public boolean deleteTrip(long id) {

        SQLiteDatabase db = getWritableDatabase();

        int result = db.delete(
                TABLE_HISTORY,
                "id = ?",
                new String[]{String.valueOf(id)}
        );

        return result > 0;
    }

    public boolean deleteMonitoringSession(long id) {

        SQLiteDatabase db = getWritableDatabase();

        int result = db.delete(
                TABLE_MONITORING,
                "id = ?",
                new String[]{String.valueOf(id)}
        );

        return result > 0;
    }

    // =====================================
    // HAPUS SEMUA RIWAYAT
    // =====================================

    public void deleteAllHistory() {

        SQLiteDatabase db = getWritableDatabase();

        db.beginTransaction();

        try {
            db.delete(TABLE_HISTORY, null, null);
            db.delete(TABLE_MONITORING, null, null);

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }
    }

    // =====================================
    // KONTEKS DATA UNTUK AI
    // =====================================

    // KONTEKS AI ASSISTANT: rangkum data riwayat aplikasi agar dapat disertakan dalam prompt pertanyaan pengguna.
    public String getAiContext() {

        StringBuilder context = new StringBuilder();

        context.append("DATA APLIKASI HEMATIN\n\n");

        // RIWAYAT ESTIMASI BBM

        context.append("RIWAYAT ESTIMASI BBM (5 TERBARU)\n");

        Cursor tripCursor = getAllHistory();

        int tripCount = 0;

        try {
            while (tripCursor.moveToNext() && tripCount < 5) {

                tripCount++;

                String destination = tripCursor.getString(
                        tripCursor.getColumnIndexOrThrow("destination")
                );

                double distance = tripCursor.getDouble(
                        tripCursor.getColumnIndexOrThrow("distance")
                );

                double duration = tripCursor.getDouble(
                        tripCursor.getColumnIndexOrThrow("duration")
                );

                double efficiency = tripCursor.getDouble(
                        tripCursor.getColumnIndexOrThrow("efficiency")
                );

                double fuelNeeded = tripCursor.getDouble(
                        tripCursor.getColumnIndexOrThrow("fuel_needed")
                );

                double totalCost = tripCursor.getDouble(
                        tripCursor.getColumnIndexOrThrow("total_cost")
                );

                String createdAt = tripCursor.getString(
                        tripCursor.getColumnIndexOrThrow("created_at")
                );

                context.append("Perjalanan ")
                        .append(tripCount).append(":\n");

                context.append("- Tujuan: ")
                        .append(destination).append("\n");

                context.append("- Jarak: ")
                        .append(String.format(Locale.US, "%.2f km", distance))
                        .append("\n");

                context.append("- Durasi: ")
                        .append(String.format(Locale.US, "%.1f menit", duration))
                        .append("\n");

                context.append("- Efisiensi: ")
                        .append(String.format(Locale.US, "%.2f km/L", efficiency))
                        .append("\n");

                context.append("- BBM dibutuhkan: ")
                        .append(String.format(Locale.US, "%.2f liter", fuelNeeded))
                        .append("\n");

                context.append("- Estimasi biaya: Rp ")
                        .append(String.format(Locale.US, "%,.0f", totalCost))
                        .append("\n");

                context.append("- Waktu: ")
                        .append(createdAt).append("\n\n");
            }

        } finally {
            tripCursor.close();
        }

        if (tripCount == 0) {
            context.append("Belum ada riwayat estimasi BBM.\n\n");
        }

        // RIWAYAT DRIVING MONITOR

        context.append("RIWAYAT DRIVING MONITOR (5 TERBARU)\n");

        Cursor monitorCursor = getAllMonitoringSessions();

        int monitorCount = 0;

        try {
            while (monitorCursor.moveToNext() && monitorCount < 5) {

                monitorCount++;

                long duration = monitorCursor.getLong(
                        monitorCursor.getColumnIndexOrThrow("duration_seconds")
                );

                double distance = monitorCursor.getDouble(
                        monitorCursor.getColumnIndexOrThrow("distance_meters")
                );

                double averageSpeed = monitorCursor.getDouble(
                        monitorCursor.getColumnIndexOrThrow("average_speed")
                );

                double maximumSpeed = monitorCursor.getDouble(
                        monitorCursor.getColumnIndexOrThrow("maximum_speed")
                );

                int accelerationEvents = monitorCursor.getInt(
                        monitorCursor.getColumnIndexOrThrow("acceleration_events")
                );

                int decelerationEvents = monitorCursor.getInt(
                        monitorCursor.getColumnIndexOrThrow("deceleration_events")
                );

                // --- DIPINDAHKAN KE SINI (BAGIAN DRIVING MONITOR) ---
                int ecoScore = monitorCursor.getInt(
                        monitorCursor.getColumnIndexOrThrow("eco_score")
                );

                String ecoCategory = monitorCursor.getString(
                        monitorCursor.getColumnIndexOrThrow("eco_category")
                );

                String ecoTip = monitorCursor.getString(
                        monitorCursor.getColumnIndexOrThrow("eco_tip")
                );
                // ----------------------------------------------------

                String createdAt = monitorCursor.getString(
                        monitorCursor.getColumnIndexOrThrow("created_at")
                );

                long minutes = duration / 60;
                long seconds = duration % 60;

                context.append("Sesi monitoring ")
                        .append(monitorCount).append(":\n");

                context.append("- Durasi: ")
                        .append(minutes).append(" menit ")
                        .append(seconds).append(" detik\n");

                context.append("- Jarak: ")
                        .append(String.format(
                                Locale.US,
                                "%.2f km",
                                distance / 1000.0
                        ))
                        .append("\n");

                context.append("- Kecepatan rata-rata: ")
                        .append(String.format(
                                Locale.US,
                                "%.2f km/jam",
                                averageSpeed
                        ))
                        .append("\n");

                context.append("- Kecepatan maksimum: ")
                        .append(String.format(
                                Locale.US,
                                "%.2f km/jam",
                                maximumSpeed
                        ))
                        .append("\n");

                context.append("- Akselerasi terdeteksi: ")
                        .append(accelerationEvents).append(" kali\n");

                context.append("- Deselerasi terdeteksi: ")
                        .append(decelerationEvents).append(" kali\n");

                // --- DIPINDAHKAN KE SINI (SETELAH DESELERASI) ---
                context.append("- Skor Pola Berkendara: ");

                if (ecoScore >= 0) {
                    context.append(ecoScore).append("/100\n");
                } else {
                    context.append("Data belum cukup\n");
                }

                context.append("- Kategori: ")
                        .append(ecoCategory != null ? ecoCategory : "Belum tersedia")
                        .append("\n");

                context.append("- Saran: ")
                        .append(ecoTip != null ? ecoTip : "Belum tersedia")
                        .append("\n");
                // -------------------------------------------------

                context.append("- Waktu: ")
                        .append(createdAt).append("\n\n");
            }

        } finally {
            monitorCursor.close();
        }

        if (monitorCount == 0) {
            context.append("Belum ada riwayat Driving Monitor.\n\n");
        }

        return context.toString();
    }
}
