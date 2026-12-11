package com.example.hematin;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;
import android.content.Intent;

public class TripHistoryActivity extends Activity {

    private ListView listTripHistory;
    private TextView txtEmptyHistory;

    private TripHistoryDatabase historyDatabase;

    private ArrayList<HistoryItem> historyList;
    private ArrayAdapter<HistoryItem> adapter;
    private Button btnDeleteAll;
    private TextView navHome, navTrip, navMonitor, navProfile;

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_TRIP = 1;
    private static final int TYPE_MONITOR = 2;

    private static class HistoryItem {

        long id;
        int type;
        String text;

        HistoryItem(long id, int type, String text) {
            this.id = id;
            this.type = type;
            this.text = text;
        }

        @Override
        public String toString() {
            return text;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_history);

        setupFiveButtonNavigation(-1);

        listTripHistory = findViewById(R.id.listTripHistory);
        txtEmptyHistory = findViewById(R.id.txtEmptyHistory);

        historyDatabase = new TripHistoryDatabase(this);

        setupDeleteAllButton();
        setupHistoryAdapter();
        setupLongClickDelete();

        loadTripHistory();
    }


    private void setupFiveButtonNavigation(int selectedId) {

        TextView navHome = findViewById(R.id.navHome);
        TextView navTrip = findViewById(R.id.navTrip);
        TextView navAI = findViewById(R.id.navAI);
        TextView navMonitor = findViewById(R.id.navMonitor);
        TextView navProfile = findViewById(R.id.navProfile);

        TextView[] navItems = {
                navHome, navTrip, navAI, navMonitor, navProfile
        };

        // Semua tombol kembali ke warna abu-abu
        for (TextView item : navItems) {
            boolean isAiNavigation = item.getId() == R.id.navAI;
            item.setTextColor(isAiNavigation
                    ? Color.rgb(180, 244, 58)
                    : Color.rgb(148, 163, 184));
            if (!isAiNavigation) {
                item.setCompoundDrawableTintList(
                        android.content.res.ColorStateList.valueOf(
                                Color.rgb(148, 163, 184)
                        )
                );
            }
            item.setTypeface(null, android.graphics.Typeface.NORMAL);
        }

        // Beri warna hijau pada halaman yang sedang aktif
        if (selectedId != -1) {
            TextView selected = findViewById(selectedId);

            if (selected != null) {
                selected.setTextColor(Color.rgb(180, 244, 58));
                if (selected.getId() != R.id.navAI) {
                    selected.setCompoundDrawableTintList(
                            android.content.res.ColorStateList.valueOf(
                                    Color.rgb(180, 244, 58)
                            )
                    );
                }
                selected.setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                );
            }
        }

        navHome.setOnClickListener(v ->
                navigateTo(MainActivity.class));

        navTrip.setOnClickListener(v ->
                navigateTo(TripPlannerActivity.class));

        navAI.setOnClickListener(v ->
                navigateTo(AiAssistantActivity.class));

        navMonitor.setOnClickListener(v ->
                navigateTo(DrivingMonitorActivity.class));

        navProfile.setOnClickListener(v ->
                navigateTo(ProfileActivity.class));
    }

    private void navigateTo(Class<?> destination) {

        if (destination == getClass()) {
            return;
        }

        Intent intent = new Intent(this, destination);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        startActivity(intent);
    }


    // =====================================
    // TOMBOL HAPUS SEMUA
    // =====================================

    private void setupDeleteAllButton() {

        btnDeleteAll = findViewById(R.id.btnDeleteAll);

        btnDeleteAll.setOnClickListener(
                v -> confirmDeleteAll()
        );
    }


    // =====================================
    // ADAPTER RIWAYAT
    // =====================================


    private void setupHistoryAdapter() {

        historyList = new ArrayList<>();

        adapter = new ArrayAdapter<HistoryItem>(
                this,
                android.R.layout.simple_list_item_1,
                historyList
        ) {
            @Override
            public View getView(int position, View convertView,
                                android.view.ViewGroup parent) {

                HistoryItem item = getItem(position);

                float density = getResources()
                        .getDisplayMetrics().density;

                if (item.type == TYPE_HEADER) {

                    LinearLayout header = new LinearLayout(
                            TripHistoryActivity.this
                    );

                    header.setOrientation(LinearLayout.HORIZONTAL);
                    header.setGravity(Gravity.CENTER_VERTICAL);
                    header.setPadding(
                            2,
                            dp(18),
                            2,
                            dp(10)
                    );

                    TextView title = new TextView(
                            TripHistoryActivity.this
                    );

                    title.setText(
                            item.text.replace("=", "").trim()
                    );

                    title.setTextSize(14);
                    title.setTextColor(Color.WHITE);
                    title.setTypeface(null, Typeface.BOLD);

                    header.addView(title);

                    return header;
                }

                LinearLayout card = new LinearLayout(
                        TripHistoryActivity.this
                );

                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(
                        dp(16),
                        dp(16),
                        dp(16),
                        dp(16)
                );

                android.graphics.drawable.GradientDrawable background =
                        new android.graphics.drawable.GradientDrawable();

                background.setColor(Color.rgb(20, 34, 27));
                background.setCornerRadius(dp(20));
                background.setStroke(
                        dp(1),
                        Color.rgb(38, 61, 49)
                );

                card.setBackground(background);

                // Judul kartu dan jenis riwayat
                LinearLayout titleRow = new LinearLayout(
                        TripHistoryActivity.this
                );

                titleRow.setOrientation(LinearLayout.HORIZONTAL);
                titleRow.setGravity(Gravity.CENTER_VERTICAL);

                ImageView icon = new ImageView(
                        TripHistoryActivity.this
                );

                icon.setImageResource(
                        item.type == TYPE_TRIP
                                ? R.drawable.ic_gas_station
                                : R.drawable.ic_monitor
                );
                icon.setColorFilter(Color.rgb(180, 244, 58));
                icon.setBackgroundResource(R.drawable.bg_icon_tile);
                icon.setPadding(dp(11), dp(11), dp(11), dp(11));
                LinearLayout.LayoutParams iconParams =
                        new LinearLayout.LayoutParams(dp(46), dp(46));
                iconParams.setMargins(0, 0, dp(12), 0);
                icon.setLayoutParams(iconParams);

                TextView title = new TextView(
                        TripHistoryActivity.this
                );

                title.setText(
                        item.type == TYPE_TRIP
                                ? "Estimasi BBM"
                                : "Driving Monitor"
                );

                title.setTextSize(15);
                title.setTextColor(Color.WHITE);
                title.setTypeface(null, Typeface.BOLD);

                titleRow.addView(icon);
                titleRow.addView(title);

                // Detail riwayat
                TextView details = new TextView(
                        TripHistoryActivity.this
                );

                String detailText = item.text.replace(
                        "\n\nTekan lama untuk menghapus",
                        ""
                );

                details.setText(detailText);
                details.setTextSize(13);
                details.setTextColor(Color.rgb(148, 163, 184));
                details.setLineSpacing(dp(4), 1.0f);
                details.setPadding(0, dp(12), 0, dp(8));

                // Petunjuk hapus
                TextView hint = new TextView(
                        TripHistoryActivity.this
                );

                hint.setText("Tekan lama untuk menghapus");
                hint.setTextSize(11);
                hint.setTextColor(Color.rgb(148, 163, 184));

                card.addView(titleRow);
                card.addView(details);
                card.addView(hint);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );

                params.setMargins(0, 0, 0, dp(12));
                card.setLayoutParams(params);

                return card;
            }
        };

        listTripHistory.setDivider(null);
        listTripHistory.setAdapter(adapter);
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }


    // =====================================
    // HAPUS SATU RIWAYAT DENGAN TEKAN LAMA
    // =====================================

    private void setupLongClickDelete() {

        listTripHistory.setOnItemLongClickListener(
                (parent, view, position, id) -> {

                    if (position < 0 || position >= historyList.size()) {
                        return true;
                    }

                    HistoryItem item = historyList.get(position);

                    if (item.type == TYPE_HEADER) {
                        return true;
                    }

                    confirmDeleteItem(item);

                    return true;
                }
        );
    }

    // =====================================
    // MEMUAT DATA RIWAYAT
    // =====================================

    // RIWAYAT: baca estimasi BBM dan sesi Driving Monitor dari SQLite, lalu susun item untuk daftar layar.
    private void loadTripHistory() {

        historyList.clear();

        NumberFormat numberFormat =
                NumberFormat.getNumberInstance(
                        new Locale("id", "ID")
                );

        NumberFormat currencyFormat =
                NumberFormat.getCurrencyInstance(
                        new Locale("id", "ID")
                );

        numberFormat.setMaximumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(0);

        // RIWAYAT ESTIMASI BBM

        Cursor tripCursor = historyDatabase.getAllHistory();

        boolean hasTripHistory = false;

        if (tripCursor != null) {

            try {

                if (tripCursor.moveToFirst()) {

                    hasTripHistory = true;

                    historyList.add(new HistoryItem(
                            -1,
                            TYPE_HEADER,
                            "===== RIWAYAT ESTIMASI BBM ====="
                    ));

                    do {

                        long id = tripCursor.getLong(
                                tripCursor.getColumnIndexOrThrow("id")
                        );

                        String destination = tripCursor.getString(
                                tripCursor.getColumnIndexOrThrow("destination")
                        );

                        double distance = tripCursor.getDouble(
                                tripCursor.getColumnIndexOrThrow("distance")
                        );

                        double duration = tripCursor.getDouble(
                                tripCursor.getColumnIndexOrThrow("duration")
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

                        int durationMinutes =
                                (int) Math.round(duration / 60.0);

                        String history =
                                "Tujuan: " + destination
                                        + "\nTanggal: " + createdAt
                                        + "\nJarak: "
                                        + numberFormat.format(distance) + " km"
                                        + "\nEstimasi waktu: "
                                        + durationMinutes + " menit"
                                        + "\nKebutuhan BBM: "
                                        + numberFormat.format(fuelNeeded) + " liter"
                                        + "\nEstimasi biaya: "
                                        + currencyFormat.format(totalCost)
                                        + "\n\nTekan lama untuk menghapus";

                        historyList.add(new HistoryItem(
                                id,
                                TYPE_TRIP,
                                history
                        ));

                    } while (tripCursor.moveToNext());
                }

            } finally {
                tripCursor.close();
            }
        }

        // RIWAYAT DRIVING MONITOR

        Cursor monitorCursor =
                historyDatabase.getAllMonitoringSessions();

        boolean hasMonitorHistory = false;

        if (monitorCursor != null) {

            try {

                if (monitorCursor.moveToFirst()) {

                    hasMonitorHistory = true;

                    historyList.add(new HistoryItem(
                            -1,
                            TYPE_HEADER,
                            "===== RIWAYAT DRIVING MONITOR ====="
                    ));

                    do {

                        long id = monitorCursor.getLong(
                                monitorCursor.getColumnIndexOrThrow("id")
                        );

                        long durationSeconds = monitorCursor.getLong(
                                monitorCursor.getColumnIndexOrThrow("duration_seconds")
                        );

                        float distanceMeters = monitorCursor.getFloat(
                                monitorCursor.getColumnIndexOrThrow("distance_meters")
                        );

                        float averageSpeed = monitorCursor.getFloat(
                                monitorCursor.getColumnIndexOrThrow("average_speed")
                        );

                        float maximumSpeed = monitorCursor.getFloat(
                                monitorCursor.getColumnIndexOrThrow("maximum_speed")
                        );

                        int acceleration = monitorCursor.getInt(
                                monitorCursor.getColumnIndexOrThrow("acceleration_events")
                        );

                        int deceleration = monitorCursor.getInt(
                                monitorCursor.getColumnIndexOrThrow("deceleration_events")
                        );

// Mengambil data Eco-Driving
                        int ecoScore = monitorCursor.getInt(
                                monitorCursor.getColumnIndexOrThrow("eco_score")
                        );

                        String ecoCategory = monitorCursor.getString(
                                monitorCursor.getColumnIndexOrThrow("eco_category")
                        );

                        String ecoTip = monitorCursor.getString(
                                monitorCursor.getColumnIndexOrThrow("eco_tip")
                        );

                        String createdAt = monitorCursor.getString(
                                monitorCursor.getColumnIndexOrThrow("created_at")
                        );

                        long minutes = durationSeconds / 60;
                        long seconds = durationSeconds % 60;

                        String history =
                                "Sesi Monitoring"
                                        + "\nTanggal: " + createdAt
                                        + "\nDurasi: " + minutes + " menit "
                                        + seconds + " detik"
                                        + "\nJarak tempuh: "
                                        + numberFormat.format(
                                        distanceMeters / 1000f
                                ) + " km"
                                        + "\nKecepatan rata-rata: "
                                        + numberFormat.format(averageSpeed)
                                        + " km/jam"
                                        + "\nKecepatan maksimum: "
                                        + numberFormat.format(maximumSpeed)
                                        + " km/jam"
                                        + "\nAkselerasi: " + acceleration + " kali"
                                        + "\nDeselerasi: " + deceleration + " kali"

                                        // Laporan Eco-Driving
                                        + "\n\n--- LAPORAN ECO-DRIVING ---"
                                        + "\nSkor: "
                                        + (ecoScore >= 0 ? ecoScore + "/100" : "Data belum cukup")
                                        + "\nKategori: "
                                        + (ecoCategory != null ? ecoCategory : "Belum tersedia")
                                        + "\n\n"
                                        + (ecoTip != null ? ecoTip : "Belum tersedia")

                                        + "\n\nTekan lama untuk menghapus";

                        historyList.add(new HistoryItem(
                                id,
                                TYPE_MONITOR,
                                history
                        ));

                    } while (monitorCursor.moveToNext());
                }

            } finally {
                monitorCursor.close();
            }
        }

        // TAMPILKAN STATUS

        if (!hasTripHistory && !hasMonitorHistory) {

            txtEmptyHistory.setVisibility(View.VISIBLE);
            listTripHistory.setVisibility(View.GONE);

            txtEmptyHistory.setText(
                    "Belum ada riwayat perjalanan.\n"
                            + "Riwayat estimasi BBM dan Driving Monitor "
                            + "akan muncul di sini."
            );

        } else {

            txtEmptyHistory.setVisibility(View.GONE);
            listTripHistory.setVisibility(View.VISIBLE);
        }

        adapter.notifyDataSetChanged();
    }

    // =====================================
    // KONFIRMASI HAPUS SATU DATA
    // =====================================

    private void confirmDeleteItem(HistoryItem item) {

        String title = item.type == TYPE_TRIP
                ? "Hapus Riwayat Estimasi BBM?"
                : "Hapus Riwayat Driving Monitor?";

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(
                        "Riwayat yang dipilih akan dihapus permanen. "
                                + "Apakah kamu yakin?"
                )
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (dialog, which) -> {

                    boolean success;

                    if (item.type == TYPE_TRIP) {
                        success = historyDatabase.deleteTrip(item.id);
                    } else {
                        success = historyDatabase.deleteMonitoringSession(
                                item.id
                        );
                    }

                    if (success) {
                        Toast.makeText(
                                this,
                                "Riwayat berhasil dihapus.",
                                Toast.LENGTH_SHORT
                        ).show();
                    } else {
                        Toast.makeText(
                                this,
                                "Riwayat gagal dihapus.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    loadTripHistory();
                })
                .show();
    }

    // =====================================
    // KONFIRMASI HAPUS SEMUA
    // =====================================

    private void confirmDeleteAll() {

        if (historyList.isEmpty()) {
            Toast.makeText(
                    this,
                    "Belum ada riwayat untuk dihapus.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Hapus Semua Riwayat?")
                .setMessage(
                        "Semua riwayat estimasi BBM dan Driving Monitor "
                                + "akan dihapus permanen. "
                                + "Tindakan ini tidak dapat dibatalkan."
                )
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus Semua", (dialog, which) -> {

                    historyDatabase.deleteAllHistory();

                    Toast.makeText(
                            this,
                            "Semua riwayat berhasil dihapus.",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadTripHistory();
                })
                .show();
    }

    @Override
    protected void onDestroy() {

        if (historyDatabase != null) {
            historyDatabase.close();
        }

        super.onDestroy();
    }
}
