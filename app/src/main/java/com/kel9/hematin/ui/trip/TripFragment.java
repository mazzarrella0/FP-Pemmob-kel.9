package com.kel9.hematin.ui.trip;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;
import com.kel9.hematin.HematinApp;
import com.kel9.hematin.R;
import com.kel9.hematin.data.AppPreferences;
import com.kel9.hematin.data.HematinDatabase;
import com.kel9.hematin.data.TripRecordEntity;
import com.kel9.hematin.data.VehicleProfileEntity;
import com.kel9.hematin.domain.FormatUtils;
import com.kel9.hematin.service.RouteOption;
import com.kel9.hematin.service.RoutingAndGeocodingService;
import com.kel9.hematin.ui.calculator.FuelCalculatorActivity;
import com.kel9.hematin.ui.spbu.NearbySpbuActivity;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TripFragment extends Fragment {

    // Titik awal default (Kampus ITS Surabaya) jika izin GPS ditolak atau sinyal emulator belum aktif
    private double originLat = -7.2819;
    private double originLng = 112.7953;
    private String originLabel = "Kampus ITS Surabaya (Default)";

    private double destLat = Double.NaN;
    private double destLng = Double.NaN;
    private String destLabel = "";

    private MapView mapView;
    private TextView tvOriginStatus;
    private TextInputEditText etDestination;
    private ProgressBar progressBar;
    private RouteOptionAdapter routeAdapter;

    private FusedLocationProviderClient fusedLocationClient;
    private RoutingAndGeocodingService routingService;
    private VehicleProfileEntity activeProfile;
    private final List<RouteOption> currentRoutes = new ArrayList<>();

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarse = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                    fetchCurrentGpsOrigin();
                } else {
                    if (tvOriginStatus != null) {
                        tvOriginStatus.setText("Izin lokasi belum diberikan • Menggunakan titik awal default: " + originLabel);
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_trip, container, false);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext());
        routingService = new RoutingAndGeocodingService(requireContext());

        tvOriginStatus = view.findViewById(R.id.tv_trip_origin_status);
        etDestination = view.findViewById(R.id.et_destination);
        progressBar = view.findViewById(R.id.progress_trip);
        mapView = view.findViewById(R.id.map_trip);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(13.5);
        mapView.getController().setCenter(new GeoPoint(originLat, originLng));

        // Agar geser peta di dalam NestedScrollView tetap mulus
        mapView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            } else if (event.getAction() == MotionEvent.ACTION_UP) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });

        RecyclerView rvRoutes = view.findViewById(R.id.rv_route_options);
        rvRoutes.setLayoutManager(new LinearLayoutManager(requireContext()));
        routeAdapter = new RouteOptionAdapter((index, option) -> renderMapOverlays(index));
        rvRoutes.setAdapter(routeAdapter);

        HematinDatabase.getInstance(requireContext()).vehicleProfileDao()
                .observeActiveProfile()
                .observe(getViewLifecycleOwner(), profile -> {
                    activeProfile = profile;
                    if (!currentRoutes.isEmpty() && profile != null) {
                        for (RouteOption r : currentRoutes) {
                            r.applyFuelProfile(profile.efficiencyKmPerLiter, profile.fuelPricePerLiter);
                        }
                        routeAdapter.setRoutes(currentRoutes);
                    }
                });

        bindPresetChip(view.findViewById(R.id.chip_dest_tp), "Tunjungan Plaza Surabaya");
        bindPresetChip(view.findViewById(R.id.chip_dest_juanda), "Bandara Internasional Juanda");
        bindPresetChip(view.findViewById(R.id.chip_dest_gubeng), "Stasiun Surabaya Gubeng");
        bindPresetChip(view.findViewById(R.id.chip_dest_malang), "Kota Malang");

        view.findViewById(R.id.btn_refresh_gps).setOnClickListener(v -> ensureLocationAndFetch());
        view.findViewById(R.id.btn_plan_route).setOnClickListener(v -> planTripToDestination());
        view.findViewById(R.id.btn_save_trip).setOnClickListener(v -> saveSelectedTripToRoom());
        view.findViewById(R.id.btn_open_gmaps_nav).setOnClickListener(v -> openExternalMapNavigation());
        view.findViewById(R.id.btn_trip_to_spbu).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NearbySpbuActivity.class)));
        view.findViewById(R.id.btn_trip_to_calc).setOnClickListener(v -> {
            Intent i = new Intent(requireContext(), FuelCalculatorActivity.class);
            RouteOption selected = routeAdapter.getSelectedRoute();
            if (selected != null) {
                i.putExtra(FuelCalculatorActivity.EXTRA_DISTANCE_KM, selected.distanceKm);
                i.putExtra(FuelCalculatorActivity.EXTRA_ROUTE_LABEL, originLabel + " → " + destLabel);
            }
            startActivity(i);
        });

        renderOriginOnlyMarker();
        ensureLocationAndFetch();
    }

    private void bindPresetChip(Chip chip, String query) {
        chip.setOnClickListener(v -> {
            etDestination.setText(query);
            planTripToDestination();
        });
    }

    private void ensureLocationAndFetch() {
        boolean fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) {
            fetchCurrentGpsOrigin();
        } else {
            locationPermLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void fetchCurrentGpsOrigin() {
        tvOriginStatus.setText("Lokasi Awal: mencari sinyal GPS perangkat...");
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(loc -> {
                    if (!isAdded()) {
                        return;
                    }
                    if (loc != null) {
                        originLat = loc.getLatitude();
                        originLng = loc.getLongitude();
                        originLabel = String.format(Locale.US, "Posisi GPS (%.4f, %.4f)", originLat, originLng);
                        tvOriginStatus.setText("Lokasi Awal: " + originLabel + " (±" + Math.round(loc.getAccuracy()) + " m)");
                        if (Double.isNaN(destLat)) {
                            renderOriginOnlyMarker();
                        }
                    } else {
                        tvOriginStatus.setText("Sinyal GPS belum dikunci • Menggunakan titik awal: " + originLabel);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        tvOriginStatus.setText("GPS tidak tersedia • Menggunakan titik awal: " + originLabel);
                    }
                });
    }

    private void planTripToDestination() {
        String query = etDestination.getText() != null ? etDestination.getText().toString().trim() : "";
        if (query.isEmpty()) {
            etDestination.setError("Masukkan lokasi tujuan terlebih dahulu");
            return;
        }
        progressBar.setVisibility(View.VISIBLE);

        double eff = activeProfile != null ? activeProfile.efficiencyKmPerLiter : 40.0;
        double price = activeProfile != null ? activeProfile.fuelPricePerLiter : 10000.0;

        HematinApp.IO_EXECUTOR.execute(() -> {
            RoutingAndGeocodingService.GeoPlace place = routingService.resolveDestination(query);
            if (place == null) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(),
                                "Lokasi tujuan tidak ditemukan. Coba nama kota/tempat atau format 'lat, lng'.",
                                Toast.LENGTH_LONG).show();
                    });
                }
                return;
            }

            List<RouteOption> routes = routingService.fetchRoutes(
                    originLat, originLng, place.latitude, place.longitude, eff, price
            );

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    destLat = place.latitude;
                    destLng = place.longitude;
                    destLabel = place.displayName;
                    currentRoutes.clear();
                    currentRoutes.addAll(routes);
                    routeAdapter.setRoutes(currentRoutes);
                    renderMapOverlays(0);
                    persistRouteContextSummary();
                });
            }
        });
    }

    private void persistRouteContextSummary() {
        if (currentRoutes.isEmpty() || !isAdded()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(originLabel).append(" -> ").append(destLabel).append(". ");
        for (int i = 0; i < currentRoutes.size(); i++) {
            RouteOption r = currentRoutes.get(i);
            sb.append("[").append(r.routeTitle).append(": ")
                    .append(FormatUtils.formatDistanceKm(r.distanceKm)).append(", ")
                    .append(FormatUtils.formatDurationMinutes(r.durationMinutes)).append(", ")
                    .append(FormatUtils.formatLiters(r.estimatedLiters)).append(", ")
                    .append(FormatUtils.formatRupiah(r.estimatedCostRp)).append("] ");
        }
        new AppPreferences(requireContext()).setLastRouteSummary(sb.toString());
    }

    private void renderOriginOnlyMarker() {
        if (mapView == null) {
            return;
        }
        mapView.getOverlays().clear();
        Marker mOrigin = new Marker(mapView);
        mOrigin.setPosition(new GeoPoint(originLat, originLng));
        mOrigin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mOrigin.setTitle("Lokasi Awal: " + originLabel);
        mapView.getOverlays().add(mOrigin);
        mapView.getController().setCenter(new GeoPoint(originLat, originLng));
        mapView.invalidate();
    }

    private void renderMapOverlays(int highlightedIndex) {
        if (mapView == null) {
            return;
        }
        mapView.getOverlays().clear();

        // Gambar rute alternatif terlebih dahulu, lalu rute terpilih di paling atas
        int[] colors = new int[]{
                Color.parseColor("#0F766E"),
                Color.parseColor("#2563EB"),
                Color.parseColor("#D97706")
        };

        for (int i = currentRoutes.size() - 1; i >= 0; i--) {
            if (i == highlightedIndex) {
                continue;
            }
            drawRoutePolyline(currentRoutes.get(i), Color.parseColor("#94A3B8"), 7f);
        }
        if (highlightedIndex >= 0 && highlightedIndex < currentRoutes.size()) {
            int color = colors[highlightedIndex % colors.length];
            drawRoutePolyline(currentRoutes.get(highlightedIndex), color, 12f);
        }

        Marker mOrigin = new Marker(mapView);
        mOrigin.setPosition(new GeoPoint(originLat, originLng));
        mOrigin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mOrigin.setTitle("Asal: " + originLabel);
        mapView.getOverlays().add(mOrigin);

        if (!Double.isNaN(destLat) && !Double.isNaN(destLng)) {
            Marker mDest = new Marker(mapView);
            mDest.setPosition(new GeoPoint(destLat, destLng));
            mDest.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            mDest.setTitle("Tujuan: " + destLabel);
            mapView.getOverlays().add(mDest);

            double minLat = Math.min(originLat, destLat) - 0.015;
            double maxLat = Math.max(originLat, destLat) + 0.015;
            double minLng = Math.min(originLng, destLng) - 0.015;
            double maxLng = Math.max(originLng, destLng) + 0.015;
            mapView.post(() -> mapView.zoomToBoundingBox(new BoundingBox(maxLat, maxLng, minLat, minLng), true));
        }
        mapView.invalidate();
    }

    private void drawRoutePolyline(RouteOption option, int color, float widthPx) {
        if (option.pathLatLng.isEmpty()) {
            return;
        }
        Polyline polyline = new Polyline();
        List<GeoPoint> pts = new ArrayList<>();
        for (double[] coord : option.pathLatLng) {
            pts.add(new GeoPoint(coord[0], coord[1]));
        }
        polyline.setPoints(pts);
        polyline.getOutlinePaint().setColor(color);
        polyline.getOutlinePaint().setStrokeWidth(widthPx);
        polyline.setTitle(option.routeTitle + " (" + FormatUtils.formatDistanceKm(option.distanceKm) + ")");
        mapView.getOverlays().add(polyline);
    }

    private void saveSelectedTripToRoom() {
        RouteOption selected = routeAdapter.getSelectedRoute();
        if (selected == null) {
            Toast.makeText(requireContext(), "Rencanakan rute terlebih dahulu sebelum menyimpan.", Toast.LENGTH_SHORT).show();
            return;
        }
        TripRecordEntity record = new TripRecordEntity();
        record.timestamp = System.currentTimeMillis();
        record.originName = originLabel;
        record.destinationName = destLabel;
        record.originLat = originLat;
        record.originLng = originLng;
        record.destLat = destLat;
        record.destLng = destLng;
        record.distanceKm = selected.distanceKm;
        record.durationMinutes = selected.durationMinutes;
        record.vehicleName = activeProfile != null ? activeProfile.name : "Kendaraan Default";
        record.vehicleType = activeProfile != null ? activeProfile.vehicleType : "Motor";
        record.fuelType = activeProfile != null ? activeProfile.fuelType : "Pertalite";
        record.efficiencyKmPerLiter = activeProfile != null ? activeProfile.efficiencyKmPerLiter : 40.0;
        record.fuelPricePerLiter = activeProfile != null ? activeProfile.fuelPricePerLiter : 10000.0;
        record.estimatedLiters = selected.estimatedLiters;
        record.estimatedCostRp = selected.estimatedCostRp;
        record.roundTripCostRp = selected.roundTripCostRp;
        record.drivingScore = 100;
        record.drivingSummary = "Rencana perjalanan (" + selected.routeTitle + ")";

        HematinApp.IO_EXECUTOR.execute(() -> {
            HematinDatabase.getInstance(requireContext()).tripRecordDao().insert(record);
            if (isAdded()) {
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(), "Perjalanan berhasil disimpan ke Riwayat!", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void openExternalMapNavigation() {
        if (Double.isNaN(destLat) || Double.isNaN(destLng)) {
            Toast.makeText(requireContext(), "Tentukan tujuan terlebih dahulu.", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri gmmUri = Uri.parse(String.format(Locale.US, "google.navigation:q=%.6f,%.6f", destLat, destLng));
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        if (mapIntent.resolveActivity(requireContext().getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            Uri geoUri = Uri.parse(String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)",
                    destLat, destLng, destLat, destLng, Uri.encode(destLabel)));
            Intent fallback = new Intent(Intent.ACTION_VIEW, geoUri);
            if (fallback.resolveActivity(requireContext().getPackageManager()) != null) {
                startActivity(fallback);
            } else {
                Toast.makeText(requireContext(), "Aplikasi peta eksternal tidak ditemukan di perangkat ini.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }
}
