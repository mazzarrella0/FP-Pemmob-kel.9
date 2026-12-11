package com.example.hematin;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import android.graphics.Color;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public class SpbuActivity extends Activity {

    private static final int LOCATION_PERMISSION_REQUEST = 101;
    private static final double SEARCH_RADIUS = 5000;

    private FusedLocationProviderClient fusedLocationClient;

    private TextView txtLocationStatus;
    private TextView txtResultStatus;
    private Button btnSearchSpbu;
    private LinearLayout spbuContainer;
    private TextView navHome, navTrip, navMonitor, navProfile;

    private boolean isSearching = false;

    private static class SpbuItem {
        String name;
        double latitude;
        double longitude;
        float distance;

        SpbuItem(String name, double latitude, double longitude,
                 float distance) {
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
            this.distance = distance;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_spbu);

        setupFiveButtonNavigation(R.id.navAI);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        txtLocationStatus = findViewById(R.id.txtLocationStatus);
        txtResultStatus = findViewById(R.id.txtResultStatus);
        btnSearchSpbu = findViewById(R.id.btnSearchSpbu);
        spbuContainer = findViewById(R.id.spbuContainer);

        btnSearchSpbu.setOnClickListener(v -> {
            checkLocationPermission();
        });
    }

    private void checkLocationPermission() {

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST
            );

            return;
        }

        getCurrentLocation();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                getCurrentLocation();

            } else if (grantResults.length > 1
                    && grantResults[1] == PackageManager.PERMISSION_GRANTED) {

                getCurrentLocation();

            } else {
                txtLocationStatus.setText(
                        "Izin lokasi diperlukan untuk mencari SPBU terdekat."
                );
            }
        }
    }

    // SPBU TERDEKAT - LOKASI: ambil lokasi perangkat, lalu teruskan koordinat ke pencarian SPBU.
    private void getCurrentLocation() {

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        txtLocationStatus.setText("Sedang mendapatkan lokasi...");
        btnSearchSpbu.setEnabled(false);

        CancellationTokenSource tokenSource =
                new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                tokenSource.getToken()
        ).addOnSuccessListener(location -> {

            btnSearchSpbu.setEnabled(true);

            if (location == null) {
                txtLocationStatus.setText(
                        "Lokasi belum tersedia. Pastikan GPS aktif lalu coba lagi."
                );
                return;
            }

            txtLocationStatus.setText(
                    "Lokasi berhasil ditemukan."
            );

            searchNearbySpbu(location);

        }).addOnFailureListener(error -> {

            btnSearchSpbu.setEnabled(true);

            txtLocationStatus.setText(
                    "Gagal mendapatkan lokasi. Periksa GPS dan coba lagi."
            );
        });
    }


    // SPBU TERDEKAT - PENCARIAN: minta data amenity=fuel dalam radius 5 km, hitung jarak, lalu tampilkan hasil.
    private void searchNearbySpbu(Location location) {

        if (isSearching) {
            return;
        }

        isSearching = true;

        btnSearchSpbu.setEnabled(false);
        txtResultStatus.setText("Sedang mencari SPBU di sekitar Anda...");
        spbuContainer.removeAllViews();

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        new Thread(() -> {

            try {

                String query =
                        "[out:json][timeout:20];"
                                + "("
                                + "node[\"amenity\"=\"fuel\"](around:5000,"
                                + latitude + "," + longitude + ");"
                                + "way[\"amenity\"=\"fuel\"](around:5000,"
                                + latitude + "," + longitude + ");"
                                + "relation[\"amenity\"=\"fuel\"](around:5000,"
                                + latitude + "," + longitude + ");"
                                + ");"
                                + "out center tags;";

                // Mencoba beberapa server jika server sebelumnya gagal
                String response = requestOverpass(query);

                JSONObject jsonResponse = new JSONObject(response);
                JSONArray elements = jsonResponse.getJSONArray("elements");

                ArrayList<SpbuItem> results = new ArrayList<>();

                for (int i = 0; i < elements.length(); i++) {

                    JSONObject element = elements.getJSONObject(i);

                    double spbuLatitude;
                    double spbuLongitude;

                    if (element.has("lat") && element.has("lon")) {

                        spbuLatitude = element.getDouble("lat");
                        spbuLongitude = element.getDouble("lon");

                    } else if (element.has("center")) {

                        JSONObject center = element.getJSONObject("center");

                        spbuLatitude = center.getDouble("lat");
                        spbuLongitude = center.getDouble("lon");

                    } else {
                        continue;
                    }

                    JSONObject tags = element.optJSONObject("tags");

                    String name = "";

                    if (tags != null) {
                        name = tags.optString("name", "");

                        if (name.isEmpty()) {
                            name = tags.optString("brand", "");
                        }

                        if (name.isEmpty()) {
                            name = tags.optString("operator", "");
                        }
                    }

                    if (name.isEmpty()) {
                        name = "SPBU tanpa nama";
                    }

                    float[] distance = new float[1];

                    Location.distanceBetween(
                            latitude,
                            longitude,
                            spbuLatitude,
                            spbuLongitude,
                            distance
                    );

                    results.add(
                            new SpbuItem(
                                    name,
                                    spbuLatitude,
                                    spbuLongitude,
                                    distance[0]
                            )
                    );
                }

                Collections.sort(
                        results,
                        Comparator.comparingDouble(item -> item.distance)
                );

                runOnUiThread(() -> displayResults(results));

            } catch (Exception error) {

                android.util.Log.e(
                        "HEMATIN_SPBU",
                        "Gagal mencari SPBU",
                        error
                );

                runOnUiThread(() -> {

                    txtResultStatus.setText(
                            "Pencarian SPBU gagal. Silakan coba kembali."
                    );

                    Toast.makeText(
                            this,
                            error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                isSearching = false;

                runOnUiThread(() ->
                        btnSearchSpbu.setEnabled(true)
                );
            }

        }).start();
    }


// =====================================
// OVERPASS SERVER FALLBACK
// =====================================


    private String requestOverpass(String query) throws Exception {

        String[] endpoints = {
                "https://ovp.dresel.systems/api-as/interpreter",
                "https://maps.vk.com/osm/tools/overpass/api/",
                "https://overpass-api.de/api/interpreter"
        };

        String lastError = "Tidak ada server yang memberikan respons.";

        String requestData =
                "data=" + URLEncoder.encode(query, "UTF-8");

        for (String endpoint : endpoints) {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(endpoint);

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(25000);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/x-www-form-urlencoded; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                connection.setRequestProperty(
                        "User-Agent",
                        "HEMATIN/1.0 Android Student Project"
                );

                try (java.io.OutputStream output =
                             connection.getOutputStream()) {

                    output.write(requestData.getBytes("UTF-8"));
                    output.flush();
                }

                int responseCode = connection.getResponseCode();

                java.io.InputStream inputStream;

                if (responseCode >= 200 && responseCode < 300) {
                    inputStream = connection.getInputStream();
                } else {
                    inputStream = connection.getErrorStream();
                }

                StringBuilder response = new StringBuilder();

                if (inputStream != null) {

                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(inputStream))) {

                        String line;

                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }

                String responseText = response.toString().trim();

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    lastError = endpoint + " HTTP " + responseCode;
                    continue;
                }

                // Pastikan respons merupakan JSON
                if (!responseText.startsWith("{")) {

                    lastError = endpoint
                            + " tidak mengembalikan JSON. Respons: "
                            + responseText;

                    android.util.Log.e(
                            "HEMATIN_SPBU",
                            lastError
                    );

                    continue;
                }

                // Validasi JSON sebelum dikirim ke pemanggil
                new JSONObject(responseText);

                return responseText;

            } catch (Exception error) {

                lastError = endpoint + ": " + error.getMessage();

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        }

        throw new Exception(
                "Semua server gagal memberikan data JSON. " + lastError
        );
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




    private void displayResults(ArrayList<SpbuItem> results) {

        spbuContainer.removeAllViews();

        if (results.isEmpty()) {
            txtResultStatus.setText(
                    "Belum ditemukan SPBU dalam radius 5 km. Coba cari kembali beberapa saat lagi."
            );
            return;
        }

        txtResultStatus.setText(
                "Ditemukan " + results.size()
                        + " lokasi SPBU. Diurutkan dari yang terdekat."
        );

        float density = getResources().getDisplayMetrics().density;

        int cardPadding = (int) (18 * density);
        int cardBottomMargin = (int) (14 * density);

        for (int i = 0; i < results.size(); i++) {

            SpbuItem item = results.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(
                    cardPadding,
                    cardPadding,
                    cardPadding,
                    cardPadding
            );
            card.setBackgroundResource(R.drawable.bg_glass_card);
            card.setElevation(5 * density);

            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            cardParams.setMargins(0, 0, 0, cardBottomMargin);
            card.setLayoutParams(cardParams);

            // Nama SPBU dan label terdekat
            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView name = new TextView(this);
            name.setText(item.name);
            name.setTextSize(16);
            name.setTextColor(0xFFFFFFFF);
            name.setTypeface(null, android.graphics.Typeface.BOLD);
            name.setMaxLines(2);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);

            LinearLayout.LayoutParams nameParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1
                    );

            name.setLayoutParams(nameParams);
            titleRow.addView(name);

            if (i == 0) {
                TextView nearestLabel = new TextView(this);
                nearestLabel.setText("TERDEKAT");
                nearestLabel.setTextSize(10);
                nearestLabel.setTextColor(0xFFB4F43A);
                nearestLabel.setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                );
                nearestLabel.setPadding(
                        (int) (8 * density),
                        (int) (5 * density),
                        (int) (8 * density),
                        (int) (5 * density)
                );

                android.graphics.drawable.GradientDrawable labelBackground =
                        new android.graphics.drawable.GradientDrawable();

                labelBackground.setColor(0xFF1F3629);
                labelBackground.setStroke(
                        Math.max(1, (int) density),
                        0xFF263D31
                );
                labelBackground.setCornerRadius(20 * density);

                nearestLabel.setBackground(labelBackground);
                titleRow.addView(nearestLabel);
            }

            // Keterangan SPBU
            TextView subtitle = new TextView(this);
            subtitle.setText("Lokasi pengisian bahan bakar");
            subtitle.setTextSize(12);
            subtitle.setTextColor(0xFF94A3B8);
            subtitle.setPadding(0, (int) (5 * density), 0, 0);

            // Jarak dari pengguna
            TextView distance = new TextView(this);

            String distanceText;

            if (item.distance < 1000) {
                distanceText = String.format(
                        Locale.getDefault(),
                        "%.0f meter dari lokasi Anda",
                        item.distance
                );
            } else {
                distanceText = String.format(
                        Locale.getDefault(),
                        "%.2f km dari lokasi Anda",
                        item.distance / 1000.0
                );
            }

            distance.setText(distanceText);
            distance.setTextSize(13);
            distance.setTextColor(0xFFB4F43A);
            distance.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
            distance.setPadding(
                    0,
                    (int) (12 * density),
                    0,
                    (int) (10 * density)
            );

            // Tombol navigasi
            Button navigateButton = new Button(this);
            navigateButton.setText("Navigasi ke SPBU");
            navigateButton.setAllCaps(false);
            navigateButton.setTextSize(13);
            navigateButton.setTextColor(0xFF09100C);
            navigateButton.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(0xFFB4F43A)
            );

            LinearLayout.LayoutParams buttonParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            (int) (44 * density)
                    );

            navigateButton.setLayoutParams(buttonParams);

            navigateButton.setOnClickListener(v -> {

                Uri mapUri = Uri.parse(
                        "https://www.google.com/maps/dir/?api=1&destination="
                                + item.latitude + "," + item.longitude
                );

                Intent intent = new Intent(
                        Intent.ACTION_VIEW,
                        mapUri
                );

                startActivity(intent);
            });

            card.addView(titleRow);
            card.addView(subtitle);
            card.addView(distance);
            card.addView(navigateButton);

            spbuContainer.addView(card);
        }
    }

}
