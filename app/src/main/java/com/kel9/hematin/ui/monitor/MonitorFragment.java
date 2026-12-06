package com.kel9.hematin.ui.monitor;

import android.Manifest;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.kel9.hematin.HematinApp;
import com.kel9.hematin.R;
import com.kel9.hematin.data.AppPreferences;
import com.kel9.hematin.data.HematinDatabase;
import com.kel9.hematin.data.TripRecordEntity;
import com.kel9.hematin.data.VehicleProfileEntity;
import com.kel9.hematin.domain.FormatUtils;
import com.kel9.hematin.domain.FuelCalculationResult;
import com.kel9.hematin.domain.FuelCalculator;
import com.kel9.hematin.sensor.DrivingPatternAnalyzer;
import com.kel9.hematin.sensor.DrivingSensorSnapshot;
import com.kel9.hematin.sensor.MultiSensorController;
import com.kel9.hematin.ui.views.CompassDialView;

import java.util.Locale;

public class MonitorFragment extends Fragment implements MultiSensorController.Listener {

    private MultiSensorController sensorController;
    private MaterialCardView cardPattern;
    private TextView tvModeStatus;
    private TextView tvPatternLabel;
    private TextView tvScoreEvents;
    private TextView tvGpsValues;
    private TextView tvGpsMeta;
    private TextView tvAccelValues;
    private TextView tvGyroValues;
    private TextView tvCompassValues;
    private TextView tvCompassMeta;
    private TextView tvLightValues;
    private CompassDialView compassDialView;
    private MaterialButton btnToggleMonitor;
    private MaterialButton btnToggleSim;

    private VehicleProfileEntity activeProfile;

    private final ActivityResultLauncher<String[]> permLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (sensorController != null) {
                    sensorController.startMonitoring(false);
                    updateButtonLabels();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_monitor, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sensorController = new MultiSensorController(requireContext());
        sensorController.setListener(this);

        cardPattern = view.findViewById(R.id.card_driving_pattern);
        tvModeStatus = view.findViewById(R.id.tv_monitor_mode_status);
        tvPatternLabel = view.findViewById(R.id.tv_driving_pattern_label);
        tvScoreEvents = view.findViewById(R.id.tv_driving_score_events);
        tvGpsValues = view.findViewById(R.id.tv_sensor_gps_values);
        tvGpsMeta = view.findViewById(R.id.tv_sensor_gps_meta);
        tvAccelValues = view.findViewById(R.id.tv_sensor_accel_values);
        tvGyroValues = view.findViewById(R.id.tv_sensor_gyro_values);
        tvCompassValues = view.findViewById(R.id.tv_sensor_compass_values);
        tvCompassMeta = view.findViewById(R.id.tv_sensor_compass_meta);
        tvLightValues = view.findViewById(R.id.tv_sensor_light_values);
        compassDialView = view.findViewById(R.id.compass_dial_view);
        btnToggleMonitor = view.findViewById(R.id.btn_toggle_monitor);
        btnToggleSim = view.findViewById(R.id.btn_toggle_simulation);

        HematinDatabase.getInstance(requireContext()).vehicleProfileDao()
                .observeActiveProfile()
                .observe(getViewLifecycleOwner(), profile -> activeProfile = profile);

        btnToggleMonitor.setOnClickListener(v -> {
            if (sensorController.isRunning() && !sensorController.isSimulating()) {
                sensorController.stopMonitoring();
                updateButtonLabels();
            } else {
                if (sensorController.hasLocationPermission()) {
                    sensorController.startMonitoring(false);
                    updateButtonLabels();
                } else {
                    permLauncher.launch(new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    });
                }
            }
        });

        btnToggleSim.setOnClickListener(v -> {
            if (sensorController.isRunning() && sensorController.isSimulating()) {
                sensorController.stopMonitoring();
            } else {
                sensorController.startMonitoring(true);
            }
            updateButtonLabels();
        });

        view.findViewById(R.id.btn_reset_monitor).setOnClickListener(v -> {
            sensorController.resetSessionCounters();
            Toast.makeText(requireContext(), "Indikator sesi direset.", Toast.LENGTH_SHORT).show();
        });

        view.findViewById(R.id.btn_save_monitor_trip).setOnClickListener(v -> saveMonitoringSession());

        // Render initial hardware availability state immediately
        onSensorSnapshotUpdated(sensorController.getSnapshot());
    }

    private void updateButtonLabels() {
        boolean runningReal = sensorController.isRunning() && !sensorController.isSimulating();
        boolean runningSim = sensorController.isRunning() && sensorController.isSimulating();
        btnToggleMonitor.setText(runningReal ? "Hentikan Sensor" : "Mulai Sensor");
        btnToggleSim.setText(runningSim ? "Stop Simulasi" : "Simulasi Berkendara");
    }

    @Override
    public void onSensorSnapshotUpdated(DrivingSensorSnapshot s) {
        if (!isAdded()) {
            return;
        }
        Locale id = Locale.forLanguageTag("id-ID");

        if (!sensorController.isRunning()) {
            tvModeStatus.setText("Status Pemantauan: Siaga (Tekan 'Mulai Sensor' atau 'Simulasi Berkendara')");
        } else if (s.simulationActive) {
            tvModeStatus.setText("Status Pemantauan: AKTIF (Mode Simulasi Pengujian Emulator)");
        } else {
            tvModeStatus.setText("Status Pemantauan: AKTIF (Membaca Sensor Perangkat Nyata)");
        }

        tvPatternLabel.setText(s.currentPattern);
        if (DrivingPatternAnalyzer.PATTERN_SUDDEN_ACCEL.equals(s.currentPattern)
                || DrivingPatternAnalyzer.PATTERN_HARSH_BRAKE.equals(s.currentPattern)) {
            cardPattern.setCardBackgroundColor(Color.parseColor("#B91C1C"));
        } else if (DrivingPatternAnalyzer.PATTERN_DIRECTION_CHANGE.equals(s.currentPattern)) {
            cardPattern.setCardBackgroundColor(Color.parseColor("#B45309"));
        } else {
            cardPattern.setCardBackgroundColor(Color.parseColor("#115E59"));
        }

        String scoreSummary = String.format(id,
                "Skor Indikator: %d/100 • Aksel Mendadak: %d • Rem Mendadak: %d • Rotasi Tajam: %d",
                s.drivingScore, s.suddenAccelCount, s.harshBrakeCount, s.sharpTurnCount);
        tvScoreEvents.setText(scoreSummary);

        // 1. GPS
        tvGpsValues.setText(String.format(id, "Kecepatan: %.1f km/jam • Jarak Sesi: %.2f km", s.speedKmh, s.distanceKm));
        if (s.simulationActive) {
            tvGpsMeta.setText(String.format(Locale.US, "Koordinat Simulasi: %.5f, %.5f (±%.1f m)",
                    s.latitude, s.longitude, s.gpsAccuracyMeters));
        } else if (!s.gpsPermissionGranted) {
            tvGpsMeta.setText("Izin lokasi GPS belum diaktifkan — berikan izin lokasi untuk membaca kecepatan & jarak.");
        } else if (!s.hasGpsSignal) {
            tvGpsMeta.setText("Izin aktif • Menunggu penguncian satelit GPS...");
        } else {
            tvGpsMeta.setText(String.format(Locale.US, "Posisi GPS: %.5f, %.5f • Akurasi ±%.0f m",
                    s.latitude, s.longitude, s.gpsAccuracyMeters));
        }

        // 2. Accelerometer
        if (!s.hasAccelerometer && !s.simulationActive) {
            tvAccelValues.setText("Sensor Accelerometer tidak tersedia pada perangkat ini.");
        } else {
            tvAccelValues.setText(String.format(id,
                    "X: %.2f | Y: %.2f | Z: %.2f m/s² • Magnitudo |a|: %.2f m/s²",
                    s.linearAccelX, s.linearAccelY, s.linearAccelZ, s.linearAccelMagnitude));
        }

        // 3. Gyroscope
        if (!s.hasGyroscope && !s.simulationActive) {
            tvGyroValues.setText("Sensor Gyroscope tidak tersedia pada perangkat ini.");
        } else {
            tvGyroValues.setText(String.format(id,
                    "X: %.2f | Y: %.2f | Z: %.2f rad/s • Laju Rotasi |ω|: %.2f rad/s",
                    s.gyroX, s.gyroY, s.gyroZ, s.gyroMagnitude));
        }

        // 4. Magnetometer / Compass
        if ((!s.hasMagnetometer || !s.hasAccelerometer) && !s.simulationActive) {
            tvCompassValues.setText("Sensor Magnetometer/Kompas tidak tersedia pada perangkat ini.");
            tvCompassMeta.setText("Orientasi kompas memerlukan sensor Magnetometer & Accelerometer.");
        } else {
            tvCompassValues.setText(String.format(id, "Arah: %s • Azimuth: %.0f°",
                    s.cardinalDirection, s.azimuthDegrees));
            tvCompassMeta.setText("Menunjukkan arah mata angin perangkat secara real-time");
            compassDialView.setAzimuthDegrees(s.azimuthDegrees);
        }

        // 5. Light Sensor
        if (!s.hasLightSensor && s.ambientLux < 0) {
            tvLightValues.setText("Sensor Cahaya (Light Sensor) tidak tersedia pada perangkat ini.");
        } else {
            tvLightValues.setText(String.format(id, "Intensitas: %.1f lux • %s",
                    Math.max(0f, s.ambientLux), s.lightStatusText));
        }

        // Simpan ringkasan konteks untuk AI Assistant
        if (sensorController.isRunning()) {
            String aiSummary = String.format(id,
                    "Pola: %s, Skor: %d/100, Kecepatan: %.1f km/jam, Jarak dipantau: %.2f km, Aksel mendadak: %d kali, Rem mendadak: %d kali, Rotasi tajam: %d kali.",
                    s.currentPattern, s.drivingScore, s.speedKmh, s.distanceKm,
                    s.suddenAccelCount, s.harshBrakeCount, s.sharpTurnCount);
            new AppPreferences(requireContext()).setLastDrivingSummary(aiSummary);
        }
    }

    private void saveMonitoringSession() {
        DrivingSensorSnapshot s = sensorController.getSnapshot();
        double dist = Math.max(0.25, s.distanceKm);
        double eff = activeProfile != null ? activeProfile.efficiencyKmPerLiter : 40.0;
        double price = activeProfile != null ? activeProfile.fuelPricePerLiter : 10000.0;
        FuelCalculationResult calc = FuelCalculator.calculate(dist, eff, price);

        TripRecordEntity trip = new TripRecordEntity();
        trip.timestamp = System.currentTimeMillis();
        trip.originName = s.simulationActive ? "Titik Awal Simulasi" : "Lokasi Awal Pemantauan GPS";
        trip.destinationName = "Lokasi Akhir Pemantauan (" + s.cardinalDirection + ")";
        trip.originLat = s.latitude;
        trip.originLng = s.longitude;
        trip.destLat = s.latitude;
        trip.destLng = s.longitude;
        trip.distanceKm = dist;
        trip.durationMinutes = Math.max(2.0, (dist / Math.max(20.0, s.speedKmh)) * 60.0);
        trip.vehicleName = activeProfile != null ? activeProfile.name : "Kendaraan Default";
        trip.vehicleType = activeProfile != null ? activeProfile.vehicleType : "Motor";
        trip.fuelType = activeProfile != null ? activeProfile.fuelType : "Pertalite";
        trip.efficiencyKmPerLiter = eff;
        trip.fuelPricePerLiter = price;
        trip.estimatedLiters = calc.estimatedLiters;
        trip.estimatedCostRp = calc.estimatedCostRp;
        trip.roundTripCostRp = calc.roundTripCostRp;
        trip.drivingScore = s.drivingScore;
        trip.suddenAccelCount = s.suddenAccelCount;
        trip.harshBrakingCount = s.harshBrakeCount;
        trip.drivingSummary = s.currentPattern + " (Aksel:" + s.suddenAccelCount + ", Rem:" + s.harshBrakeCount + ")";

        HematinApp.IO_EXECUTOR.execute(() -> {
            HematinDatabase.getInstance(requireContext()).tripRecordDao().insert(trip);
            if (isAdded()) {
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(),
                                "Sesi berkendara (" + FormatUtils.formatDistanceKm(dist) + ") disimpan ke Riwayat!",
                                Toast.LENGTH_SHORT).show());
            }
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        if (sensorController != null && sensorController.isRunning()) {
            sensorController.stopMonitoring();
            updateButtonLabels();
        }
    }
}
