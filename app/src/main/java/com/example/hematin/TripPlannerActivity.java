package com.example.hematin;

import android.widget.EditText;
import android.app.AlertDialog;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Locale;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.widget.Toast;
import android.content.SharedPreferences;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;

import org.maplibre.android.maps.Style;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.PropertyFactory;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.Priority;

import android.content.Intent;
import android.provider.Settings;

import android.widget.Button;
import android.widget.TextView;

public class TripPlannerActivity extends Activity {

    private MapView mapView;
    private MapLibreMap map;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private Marker currentMarker;
    private Marker destinationMarker;
    private TextView txtDestinationStatus;
    private Button btnCreateRoute;

    private LatLng destinationPosition;

    private boolean mapReady = false;
    private boolean firstLocation = true;

    private static final int LOCATION_PERMISSION_REQUEST = 100;

    private static final String MAP_STYLE =
            "https://tiles.openfreemap.org/styles/liberty";

    private EditText etDestinationSearch;
    private Button btnSearchDestination;
    private Location lastKnownLocation;
    private TextView txtRouteInfo;
    private EditText etFuelEfficiency;
    private EditText etFuelPrice;

    private Button btnCalculateFuel;
    private TextView txtFuelEstimate;
    private double routeDistanceKm = 0;
    private double routeDurationSeconds = 0;

    private String destinationName = "Titik pilihan di peta";
    private TripHistoryDatabase historyDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MapLibre.getInstance(this);

        setContentView(R.layout.activity_trip_planner);
        setupBottomNavigation();
        historyDatabase = new TripHistoryDatabase(this);
        txtDestinationStatus = findViewById(R.id.txtDestinationStatus);
        txtRouteInfo = findViewById(R.id.txtRouteInfo);
        btnCreateRoute = findViewById(R.id.btnCreateRoute);

        etDestinationSearch = findViewById(R.id.etDestinationSearch);
        btnSearchDestination = findViewById(R.id.btnSearchDestination);

        etFuelEfficiency = findViewById(R.id.etFuelEfficiency);
        etFuelPrice = findViewById(R.id.etFuelPrice);

        loadProfileFuelData();

        btnCalculateFuel = findViewById(R.id.btnCalculateFuel);
        txtFuelEstimate = findViewById(R.id.txtFuelEstimate);

        btnCalculateFuel.setOnClickListener(v -> {
            calculateFuelEstimate();
        });

        btnSearchDestination.setOnClickListener(v -> {
            String keyword = etDestinationSearch.getText().toString().trim();

            if (keyword.isEmpty()) {
                etDestinationSearch.setError("Masukkan nama tempat terlebih dahulu");
                return;
            }

            searchDestination(keyword);
        });


        btnCreateRoute.setOnClickListener(v -> {
            calculateRoute();
        });

        mapView = findViewById(R.id.mapView);
        mapView.onCreate(savedInstanceState);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        setupLocationCallback();

        mapView.getMapAsync(mapInstance -> {
            map = mapInstance;

            map.setStyle(MAP_STYLE, style -> {
                mapReady = true;
                map.addOnMapClickListener(point -> {

                    setDestination(point, "Titik pilihan di peta");

                    return true;
                });

                if (hasLocationPermission()) {
                    startLocationUpdates();
                } else {
                    requestLocationPermission();
                }
            });
        });
    }


    private void setupBottomNavigation() {

        TextView navHome = findViewById(R.id.navHome);
        TextView navTrip = findViewById(R.id.navTrip);
        TextView navMonitor = findViewById(R.id.navMonitor);
        TextView navProfile = findViewById(R.id.navProfile);

        // Kembali ke Home
        navHome.setOnClickListener(v -> {
            navigateTo(MainActivity.class);
        });

        // Sudah berada di halaman Trip
        navTrip.setOnClickListener(v -> {
            // Tidak perlu berpindah halaman
        });

        // Membuka Driving Monitor
        navMonitor.setOnClickListener(v -> {
            navigateTo(DrivingMonitorActivity.class);
        });

        // Membuka Profil
        navProfile.setOnClickListener(v -> {
            navigateTo(ProfileActivity.class);
        });
    }

    private void navigateTo(Class<?> destination) {

        Intent intent = new Intent(this, destination);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        startActivity(intent);
        finish();
    }



    // TRIP PLANNER - CARI TUJUAN: kirim kata kunci ke Nominatim, lalu tampilkan pilihan lokasi.
    private void searchDestination(String keyword) {

        btnSearchDestination.setEnabled(false);
        btnSearchDestination.setText("Mencari...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                String encodedKeyword =
                        URLEncoder.encode(keyword, "UTF-8");

                String urlString =
                        "https://nominatim.openstreetmap.org/search"
                                + "?q=" + encodedKeyword
                                + "&format=jsonv2"
                                + "&limit=5"
                                + "&countrycodes=id"
                                + "&accept-language=id";

                URL url = new URL(urlString);

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setRequestProperty(
                        "User-Agent",
                        "HEMATIN/1.0 (Android student project)"
                );
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                int responseCode = connection.getResponseCode();

                if (responseCode != 200) {
                    throw new Exception("Server memberikan kode: " + responseCode);
                }

                StringBuilder response = new StringBuilder();

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream())
                );

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONArray results = new JSONArray(response.toString());

                ArrayList<String> placeNames = new ArrayList<>();
                ArrayList<LatLng> placeCoordinates = new ArrayList<>();

                for (int i = 0; i < results.length(); i++) {

                    JSONObject place = results.getJSONObject(i);

                    String name = place.getString("display_name");

                    double latitude =
                            Double.parseDouble(place.getString("lat"));

                    double longitude =
                            Double.parseDouble(place.getString("lon"));

                    placeNames.add(name);

                    placeCoordinates.add(
                            new LatLng(latitude, longitude)
                    );
                }

                runOnUiThread(() -> {

                    if (placeNames.isEmpty()) {

                        Toast.makeText(
                                this,
                                "Tempat tidak ditemukan. Coba kata kunci lain.",
                                Toast.LENGTH_LONG
                        ).show();

                    } else {

                        showDestinationResults(
                                placeNames,
                                placeCoordinates
                        );
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Pencarian gagal: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }

                runOnUiThread(() -> {
                    btnSearchDestination.setEnabled(true);
                    btnSearchDestination.setText("Cari Tempat");
                });
            }

        }).start();
    }


    private void showDestinationResults(
            ArrayList<String> placeNames,
            ArrayList<LatLng> placeCoordinates) {

        String[] names = placeNames.toArray(new String[0]);

        AlertDialog.Builder builder =
                new AlertDialog.Builder(this);

        builder.setTitle("Pilih Tempat Tujuan");

        builder.setItems(names, (dialog, which) -> {

            LatLng selectedPosition =
                    placeCoordinates.get(which);

            setDestination(
                    selectedPosition,
                    placeNames.get(which)
            );
        });

        builder.setNegativeButton("Batal", null);

        builder.show();
    }


    private void setDestination(LatLng position, String placeName) {

        destinationPosition = position;
        destinationName = placeName;

        if (destinationMarker != null) {
            map.removeMarker(destinationMarker);
        }

        destinationMarker = map.addMarker(
                new MarkerOptions()
                        .position(position)
                        .title("Tujuan Perjalanan")
                        .snippet(placeName)
        );

        String coordinateText = String.format(
                Locale.US,
                "%.5f, %.5f",
                position.getLatitude(),
                position.getLongitude()
        );

        txtDestinationStatus.setText(
                "Tujuan: " + placeName
                        + "\nKoordinat: " + coordinateText
        );

        btnCreateRoute.setEnabled(true);

        map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(position, 16)
        );
    }


    private void setupLocationCallback() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                if (result == null) return;

                Location location = result.getLastLocation();

                if (location != null) {
                    lastKnownLocation = location;
                    updateUserLocation(location);
                }
            }
        };
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(
                Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        requestPermissions(
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                LOCATION_PERMISSION_REQUEST
        );
    }



    // TRIP PLANNER - RUTE: gunakan lokasi awal GPS dan tujuan terpilih untuk meminta rute.
    private void calculateRoute() {

        if (lastKnownLocation == null || destinationPosition == null) {
            Toast.makeText(this,
                    "Lokasi awal atau tujuan belum tersedia.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnCreateRoute.setEnabled(false);
        btnCreateRoute.setText("Menghitung Rute...");

        double startLat = lastKnownLocation.getLatitude();
        double startLon = lastKnownLocation.getLongitude();

        double endLat = destinationPosition.getLatitude();
        double endLon = destinationPosition.getLongitude();

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                String urlString = String.format(
                        Locale.US,
                        "https://routing.openstreetmap.de/routed-car/route/v1/driving/%f,%f;%f,%f?overview=full&geometries=geojson",
                        startLon, startLat,
                        endLon, endLat
                );

                URL url = new URL(urlString);

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "User-Agent",
                        "HEMATIN/1.0 (Android student project)"
                );

                connection.setConnectTimeout(20000);
                connection.setReadTimeout(20000);

                int responseCode = connection.getResponseCode();

                if (responseCode != 200) {
                    throw new Exception("Server routing: " + responseCode);
                }

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONObject json = new JSONObject(response.toString());

                if (!"Ok".equals(json.getString("code"))) {
                    throw new Exception("Rute tidak ditemukan.");
                }

                JSONArray routes = json.getJSONArray("routes");

                if (routes.length() == 0) {
                    throw new Exception("Tidak ada rute yang tersedia.");
                }

                JSONObject route = routes.getJSONObject(0);

                double distance = route.getDouble("distance");
                double duration = route.getDouble("duration");

                JSONObject geometry = route.getJSONObject("geometry");

                String geoJson = new JSONObject()
                        .put("type", "Feature")
                        .put("geometry", geometry)
                        .put("properties", new JSONObject())
                        .toString();

                runOnUiThread(() -> {

                    displayRoute(geoJson, distance, duration);

                    btnCreateRoute.setEnabled(true);
                    btnCreateRoute.setText("Buat Rute");

                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            "Gagal menghitung rute: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    btnCreateRoute.setEnabled(true);
                    btnCreateRoute.setText("Buat Rute");
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // TRIP PLANNER - TAMPILKAN RUTE: gambar GeoJSON pada peta dan simpan jarak/durasi rute.
    private void displayRoute(
            String geoJson,
            double distance,
            double duration) {

        map.getStyle(style -> {

            String sourceId = "hematin-route-source";
            String layerId = "hematin-route-layer";

            GeoJsonSource source =
                    (GeoJsonSource) style.getSource(sourceId);

            if (source == null) {

                source = new GeoJsonSource(sourceId, geoJson);
                style.addSource(source);

                LineLayer routeLayer =
                        new LineLayer(layerId, sourceId);

                routeLayer.withProperties(
                        PropertyFactory.lineColor("#B4F43A"),
                        PropertyFactory.lineWidth(5f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                );

                style.addLayer(routeLayer);

            } else {

                source.setGeoJson(geoJson);
            }

            double distanceKm = distance / 1000.0;
            routeDurationSeconds = duration;

            routeDistanceKm = distanceKm;

            btnCalculateFuel.setEnabled(true);

            long totalMinutes = Math.round(duration / 60.0);

            long hours = totalMinutes / 60;
            long minutes = totalMinutes % 60;

            String timeText;

            if (hours > 0) {
                timeText = hours + " jam " + minutes + " menit";
            } else {
                timeText = minutes + " menit";
            }

            String result = String.format(
                    Locale.US,
                    "Jarak: %.2f km\nEstimasi waktu: %s",
                    distanceKm,
                    timeText
            );

            txtRouteInfo.setText(result);
            txtRouteInfo.setVisibility(android.view.View.VISIBLE);

            Toast.makeText(
                    this,
                    "Rute berhasil ditemukan!",
                    Toast.LENGTH_SHORT
            ).show();

        });
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            if (hasLocationPermission()) {
                startLocationUpdates();
            } else {
                Toast.makeText(this,
                        "Izin lokasi diperlukan untuk menggunakan GPS.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void startLocationUpdates() {

        if (!hasLocationPermission() || !mapReady) {
            return;
        }

        LocationRequest locationRequest =
                new LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        5000
                )
                        .setMinUpdateIntervalMillis(3000)
                        .build();

        try {
            fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    Looper.getMainLooper()
            );

        } catch (SecurityException e) {
            Toast.makeText(this,
                    "Tidak dapat mengakses lokasi GPS.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUserLocation(Location location) {

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        LatLng userPosition = new LatLng(latitude, longitude);

        if (currentMarker == null) {

            currentMarker = map.addMarker(
                    new MarkerOptions()
                            .position(userPosition)
                            .title("Lokasi Saya")
                            .snippet("Posisi GPS HEMATIN")
            );

        } else {

            currentMarker.setPosition(userPosition);
        }

        if (firstLocation) {

            map.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                            userPosition, 16
                    )
            );

            firstLocation = false;

            Toast.makeText(this,
                    "Lokasi GPS berhasil ditemukan!",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void stopLocationUpdates() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    private void loadProfileFuelData() {

        SharedPreferences preferences = getSharedPreferences(
                "HEMATIN_PROFILE",
                MODE_PRIVATE
        );

        String efficiency = preferences.getString(
                "efficiency",
                ""
        );

        String fuelPrice = preferences.getString(
                "fuelPrice",
                ""
        );

        // Mengisi konsumsi BBM dari Profil
        if (!efficiency.isEmpty()) {
            etFuelEfficiency.setText(efficiency);
        }

        // Mengisi harga BBM dari Profil
        if (!fuelPrice.isEmpty()) {
            etFuelPrice.setText(fuelPrice);
        }
    }

    // ESTIMASI BBM RUTE: jarak rute dibagi efisiensi, lalu dikali harga per liter; hasil ditampilkan dan disimpan.
    private void calculateFuelEstimate() {

        String efficiencyText =
                etFuelEfficiency.getText().toString().trim();

        String priceText =
                etFuelPrice.getText().toString().trim();

        if (efficiencyText.isEmpty()) {
            etFuelEfficiency.setError("Masukkan konsumsi BBM kendaraan");
            return;
        }

        if (priceText.isEmpty()) {
            etFuelPrice.setError("Masukkan harga BBM per liter");
            return;
        }

        try {

            double efficiency = Double.parseDouble(
                    efficiencyText.replace(",", ".")
            );

            double fuelPrice = Double.parseDouble(
                    priceText.replace(",", ".")
            );

            if (efficiency <= 0 || fuelPrice <= 0) {
                Toast.makeText(this,
                        "Nilai harus lebih besar dari nol.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (routeDistanceKm <= 0) {
                Toast.makeText(this,
                        "Hitung rute terlebih dahulu.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Menghitung kebutuhan BBM
            double fuelNeeded = routeDistanceKm / efficiency;

            // Menghitung estimasi biaya
            double totalCost = fuelNeeded * fuelPrice;
            TripEstimateStorage.saveLatestCost(this, totalCost);

            java.text.NumberFormat numberFormat =
                    java.text.NumberFormat.getNumberInstance(
                            new Locale("id", "ID")
                    );

            numberFormat.setMaximumFractionDigits(2);
            numberFormat.setMinimumFractionDigits(2);

            java.text.NumberFormat currencyFormat =
                    java.text.NumberFormat.getCurrencyInstance(
                            new Locale("id", "ID")
                    );

            currencyFormat.setMaximumFractionDigits(0);

            String result =
                    "Estimasi Kebutuhan BBM\n"
                            + numberFormat.format(fuelNeeded) + " liter\n\n"
                            + "Estimasi Biaya Perjalanan\n"
                            + currencyFormat.format(totalCost) + "\n\n"
                            + "Berdasarkan jarak rute "
                            + numberFormat.format(routeDistanceKm)
                            + " km.";

            txtFuelEstimate.setText(result);

            txtFuelEstimate.setVisibility(
                    android.view.View.VISIBLE
            );
            String createdAt = new java.text.SimpleDateFormat(
                    "dd-MM-yyyy HH:mm",
                    new java.util.Locale("id", "ID")
            ).format(new java.util.Date());

            boolean saved = historyDatabase.insertTrip(
                    destinationName,
                    routeDistanceKm,
                    routeDurationSeconds,
                    efficiency,
                    fuelNeeded,
                    totalCost,
                    createdAt
            );

            if (saved) {
                Toast.makeText(this,
                        "Riwayat perjalanan berhasil disimpan!",
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this,
                        "Gagal menyimpan riwayat perjalanan.",
                        Toast.LENGTH_SHORT).show();
            }

        } catch (NumberFormatException e) {

            Toast.makeText(this,
                    "Masukkan angka yang valid.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        mapView.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();

        if (mapReady && hasLocationPermission()) {
            startLocationUpdates();
        }
    }

    @Override
    protected void onPause() {
        stopLocationUpdates();
        mapView.onPause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        mapView.onStop();
        super.onStop();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mapView.onLowMemory();
    }

    @Override
    protected void onDestroy() {
        stopLocationUpdates();
        mapView.onDestroy();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        mapView.onSaveInstanceState(outState);
    }
}
