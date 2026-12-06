package com.kel9.hematin.ui.spbu;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.kel9.hematin.HematinApp;
import com.kel9.hematin.R;
import com.kel9.hematin.domain.FormatUtils;
import com.kel9.hematin.service.NearbySpbuService;
import com.kel9.hematin.service.SpbuStation;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.List;
import java.util.Locale;

public class NearbySpbuActivity extends AppCompatActivity {

    private double userLat = -7.2819;
    private double userLng = 112.7953;

    private MapView mapView;
    private TextView tvStatus;
    private ProgressBar progressBar;
    private SpbuAdapter adapter;
    private FusedLocationProviderClient fusedLocationClient;
    private NearbySpbuService spbuService;

    private final ActivityResultLauncher<String[]> permLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> loadLocationAndStations());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_spbu);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        spbuService = new NearbySpbuService();

        tvStatus = findViewById(R.id.tv_spbu_status);
        progressBar = findViewById(R.id.progress_spbu);
        mapView = findViewById(R.id.map_spbu);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(14.5);
        mapView.getController().setCenter(new GeoPoint(userLat, userLng));

        RecyclerView rv = findViewById(R.id.rv_spbu_list);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SpbuAdapter(new SpbuAdapter.SpbuActionListener() {
            @Override
            public void onFocusMap(SpbuStation station) {
                mapView.getController().animateTo(new GeoPoint(station.latitude, station.longitude));
                mapView.getController().setZoom(16.5);
            }

            @Override
            public void onNavigate(SpbuStation station) {
                openDirectionsToStation(station);
            }
        });
        rv.setAdapter(adapter);

        findViewById(R.id.btn_spbu_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_spbu_refresh).setOnClickListener(v -> requestPermissionOrLoad());

        requestPermissionOrLoad();
    }

    private void requestPermissionOrLoad() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) {
            loadLocationAndStations();
        } else {
            permLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void loadLocationAndStations() {
        progressBar.setVisibility(View.VISIBLE);
        boolean hasPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (hasPerm) {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener(loc -> {
                        if (loc != null) {
                            userLat = loc.getLatitude();
                            userLng = loc.getLongitude();
                            fetchSpbuFromCoords(true);
                        } else {
                            fetchSpbuFromCoords(false);
                        }
                    })
                    .addOnFailureListener(e -> fetchSpbuFromCoords(false));
        } else {
            fetchSpbuFromCoords(false);
        }
    }

    private void fetchSpbuFromCoords(boolean realGpsLock) {
        HematinApp.IO_EXECUTOR.execute(() -> {
            List<SpbuStation> stations = spbuService.findNearbySpbu(userLat, userLng, 6000);
            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                adapter.setItems(stations);
                renderMarkers(stations);
                boolean live = !stations.isEmpty() && stations.get(0).fromLiveMapData;
                String originInfo = realGpsLock
                        ? String.format(Locale.US, "Posisi GPS (%.4f, %.4f)", userLat, userLng)
                        : "Titik Referensi (Sinyal/izin GPS terbatas)";
                String sourceInfo = live ? "Data Peta OpenStreetMap Daring" : "Data Referensi Luring";
                tvStatus.setText(originInfo + " • Ditemukan " + stations.size() + " SPBU (" + sourceInfo + ")");
            });
        });
    }

    private void renderMarkers(List<SpbuStation> stations) {
        mapView.getOverlays().clear();

        Marker me = new Marker(mapView);
        me.setPosition(new GeoPoint(userLat, userLng));
        me.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        me.setTitle("Posisi Anda");
        mapView.getOverlays().add(me);

        for (SpbuStation s : stations) {
            Marker m = new Marker(mapView);
            m.setPosition(new GeoPoint(s.latitude, s.longitude));
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            m.setTitle(s.name + " (" + FormatUtils.formatDistanceKm(s.distanceKm) + ")");
            m.setSubDescription(s.details);
            mapView.getOverlays().add(m);
        }

        mapView.getController().setCenter(new GeoPoint(userLat, userLng));
        mapView.invalidate();
    }

    private void openDirectionsToStation(SpbuStation s) {
        Uri navUri = Uri.parse(String.format(Locale.US, "google.navigation:q=%.6f,%.6f", s.latitude, s.longitude));
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, navUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            Uri geoUri = Uri.parse(String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)",
                    s.latitude, s.longitude, s.latitude, s.longitude, Uri.encode(s.name)));
            Intent fallback = new Intent(Intent.ACTION_VIEW, geoUri);
            if (fallback.resolveActivity(getPackageManager()) != null) {
                startActivity(fallback);
            } else {
                Toast.makeText(this,
                        "Koordinat SPBU: " + s.latitude + ", " + s.longitude + " (Aplikasi navigasi eksternal tidak ditemukan)",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }
}
