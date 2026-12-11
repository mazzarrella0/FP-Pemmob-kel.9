package com.example.hematin;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.app.Activity;
import android.os.Bundle;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Looper;
import android.util.Log;

import android.graphics.Color;
import android.database.sqlite.SQLiteException;

import androidx.core.app.ActivityCompat;

import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;

import java.util.Locale;
import java.util.ArrayList;

public class DrivingMonitorActivity extends Activity
        implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor gyroscope;
    private Sensor magnetometer;
    private Sensor lightSensor;

    private TextView txtMonitoringStatus;
    private TextView txtAccelerometer;
    private TextView txtDrivingAnalysis;

    private Button btnStartMonitoring;
    private Button btnStopMonitoring;

    private boolean isMonitoring = false;
    private float previousMagnitude = 0;
    private boolean hasPreviousMagnitude = false;
    private float[] gravity = new float[3];
    private boolean gravityInitialized = false;

    private static final float FILTER_ALPHA = 0.8f;
    private boolean isCalibrating = false;

    private long calibrationStartTime = 0;

    private float calibrationNoiseTotal = 0;
    private int calibrationSampleCount = 0;

    private float noiseThreshold = 0.8f;
    private LineChart accelerationChart;
    private LineDataSet accelerationDataSet;
    private LineData accelerationData;
    private LineChart speedChart;
    private float lastAccelerationChartX = -1f;
    private float lastSpeedChartX = -1f;
    private LineDataSet speedDataSet;
    private LineData speedData;

    private float speedChartTime = 0;
    private long lastSpeedChartUpdateTime = 0;

    private float chartTime = 0;
    private long chartStartTime = 0;
    private long lastChartUpdateTime = 0;
    private TextView txtGpsSpeed;
    private TextView txtSpeedAnalysis;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;
    private float smoothedSpeed = 0f;
    private boolean isFirstSpeedReading = true;
    private static final float SPEED_SMOOTHING_ALPHA = 0.3f;
    private float previousSmoothedSpeed = 0f;
    private long previousSpeedTimestamp = 0L;
    private TextView txtDrivingBehavior;

    private int accelerationEvents = 0;
    private int decelerationEvents = 0;

    private String previousDrivingState = "STABIL";
    private long lastBehaviorEventTimestamp = 0L;

    private TextView txtSessionSummary;

    private long monitoringStartTime = 0L;
    private long totalDurationSeconds = 0L;

    private float totalDistanceMeters = 0f;
    private float averageSpeedSum = 0f;
    private int speedSampleCount = 0;

    private float maximumSpeed = 0f;
    private Location previousLocation;
    private TripHistoryDatabase historyDatabase;
    private boolean sessionSaved = false;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 1002;

    private boolean notificationPermissionRequested = false;

    private BroadcastReceiver monitoringReceiver;
    private TextView txtEcoScore;
    private TextView txtEcoCategory;
    private TextView txtEcoTip;
    private TextView txtLightAnalysis;
    private TextView txtLightRecommendation;
    private GenerativeModelFutures ecoAdviceModel;
    private long requestedEcoAdviceSessionId = -1L;
    private static final String TAG = "DrivingMonitorActivity";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driving_monitor);
        setupFiveButtonNavigation(R.id.navMonitor);
        historyDatabase = new TripHistoryDatabase(this);
        initializeEcoAdviceModel();
        txtGpsSpeed = findViewById(R.id.txtGpsSpeed);
        txtSpeedAnalysis = findViewById(R.id.txtSpeedAnalysis);
        txtDrivingBehavior = findViewById(R.id.txtDrivingBehavior);
        txtSessionSummary = findViewById(R.id.txtSessionSummary);
        txtEcoScore = findViewById(R.id.txtEcoScore);
        txtEcoCategory = findViewById(R.id.txtEcoCategory);
        txtEcoTip = findViewById(R.id.txtEcoTip);
        txtLightAnalysis = findViewById(R.id.txtLightAnalysis);
        txtLightRecommendation =
                findViewById(R.id.txtLightRecommendation);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        setupGpsLocation();
        accelerationChart = findViewById(R.id.accelerationChart);
        setupAccelerationChart();

        speedChart = findViewById(R.id.speedChart);
        setupSpeedChart();

        // Menghubungkan komponen XML
        txtMonitoringStatus = findViewById(R.id.txtMonitoringStatus);
        txtAccelerometer = findViewById(R.id.txtAccelerometer);
        txtDrivingAnalysis = findViewById(R.id.txtDrivingAnalysis);

        btnStartMonitoring = findViewById(R.id.btnStartMonitoring);
        btnStopMonitoring = findViewById(R.id.btnStopMonitoring);

        // Cek ketersediaan sensor untuk UI; listener pembacaan aktif didaftarkan oleh DrivingMonitorService.
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        accelerometer = sensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER
        );

        gyroscope = sensorManager.getDefaultSensor(
                Sensor.TYPE_GYROSCOPE
        );
        magnetometer = sensorManager.getDefaultSensor(
                Sensor.TYPE_MAGNETIC_FIELD
        );
        lightSensor = sensorManager.getDefaultSensor(
                Sensor.TYPE_LIGHT
        );

        btnStartMonitoring.setOnClickListener(v -> startMonitoring());

        btnStopMonitoring.setOnClickListener(v -> stopMonitoring());

        if (accelerometer == null) {
            txtMonitoringStatus.setText(
                    "Accelerometer tidak tersedia di perangkat."
            );
            btnStartMonitoring.setEnabled(false);
        }
        if (gyroscope == null) {
            ((TextView) findViewById(R.id.txtGyroscope)).setText(
                    "Gyroscope tidak tersedia di perangkat."
            );
        }
        if (magnetometer == null) {
            ((TextView) findViewById(R.id.txtMagnetometer)).setText(
                    "Magnetometer tidak tersedia di perangkat."
            );
        }
        if (lightSensor == null) {
            ((TextView) findViewById(R.id.txtLightSensor)).setText(
                    "Light Sensor tidak tersedia di perangkat."
            );
        }

        btnStopMonitoring.setEnabled(false);
        setupMonitoringReceiver();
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



    private void setupGpsLocation() {

        locationRequest = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                1000
        )
                .setMinUpdateIntervalMillis(500)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) return;

                Location location =
                        locationResult.getLastLocation();

                if (location != null) {

                    float rawSpeedKmh = location.hasSpeed()
                            ? location.getSpeed() * 3.6f
                            : 0f;

                    if (isFirstSpeedReading) {
                        smoothedSpeed = rawSpeedKmh;
                        isFirstSpeedReading = false;
                    } else {
                        smoothedSpeed = (SPEED_SMOOTHING_ALPHA * rawSpeedKmh)
                                + ((1 - SPEED_SMOOTHING_ALPHA) * smoothedSpeed);
                    }

                    float speedKmh = smoothedSpeed;

                    long currentTimestamp =
                            location.getElapsedRealtimeNanos() / 1000000L;

                    updateSpeedAnalysis(speedKmh, currentTimestamp);

                    txtGpsSpeed.setText(
                            String.format(
                                    Locale.US,
                                    "Kecepatan GPS\n%.1f km/jam",
                                    speedKmh
                            )
                    );

                    // Memasukkan data kecepatan ke grafik
                    if (isMonitoring && speedData != null) {

                        float elapsedSeconds =
                                (System.currentTimeMillis() - chartStartTime) / 1000f;

                        speedData.addEntry(
                                new Entry(elapsedSeconds, speedKmh),
                                0
                        );

                        speedData.notifyDataChanged();
                        speedChart.notifyDataSetChanged();

                        speedChart.setVisibleXRangeMaximum(20);
                        speedChart.moveViewToX(elapsedSeconds);
                        speedChart.invalidate();
                    }
                }

                if (isMonitoring) {

                    if (previousLocation != null) {
                        float distance = previousLocation.distanceTo(location);

                        // Abaikan perpindahan yang terlalu kecil atau tidak wajar
                        if (distance >= 2f && distance <= 100f) {
                            totalDistanceMeters += distance;
                        }
                    }

                    previousLocation = new Location(location);

                    if (location.hasSpeed()) {
                        float currentRawSpeed = location.getSpeed() * 3.6f;

                        if (currentRawSpeed >= 0f && currentRawSpeed <= 200f) {
                            averageSpeedSum += currentRawSpeed;
                            speedSampleCount++;

                            if (currentRawSpeed > maximumSpeed) {
                                maximumSpeed = currentRawSpeed;
                            }
                        }
                    }

                    totalDurationSeconds =
                            (System.currentTimeMillis() - monitoringStartTime) / 1000L;
                }
            }
        };
    }

    private void updateSpeedAnalysis(float currentSpeed, long currentTimestamp) {

        if (previousSpeedTimestamp == 0L) {
            previousSmoothedSpeed = currentSpeed;
            previousSpeedTimestamp = currentTimestamp;

            txtSpeedAnalysis.setText(
                    "Analisis Kecepatan\nMengumpulkan data GPS..."
            );
            return;
        }

        float timeDifference =
                (currentTimestamp - previousSpeedTimestamp) / 1000f;

        if (timeDifference <= 0 || timeDifference > 10) {
            previousSmoothedSpeed = currentSpeed;
            previousSpeedTimestamp = currentTimestamp;

            txtSpeedAnalysis.setText(
                    "Analisis Kecepatan\nMenunggu pembacaan GPS berikutnya..."
            );
            return;
        }

        float speedDifference =
                currentSpeed - previousSmoothedSpeed;

        float acceleration = speedDifference / timeDifference;

        if (Math.abs(acceleration) < 0.1f) {
            acceleration = 0f;
        }

        String analysis;
        String currentDrivingState;

        if (currentSpeed < 3f) {
            acceleration = 0f;
            analysis = "Kendaraan berhenti atau bergerak sangat lambat";
            currentDrivingState = "STABIL";

        } else if (acceleration > 1.5f) {
            analysis = "Akselerasi terdeteksi";
            currentDrivingState = "AKSELERASI";

        } else if (acceleration < -1.5f) {
            analysis = "Deselerasi terdeteksi";
            currentDrivingState = "DESELERASI";

        } else {
            analysis = "Kecepatan relatif stabil";
            currentDrivingState = "STABIL";
        }

        txtSpeedAnalysis.setText(String.format(
                Locale.US,
                "Analisis Kecepatan\n%s\nPerubahan: %.2f km/jam per detik",
                analysis,
                acceleration
        ));

        // Menghitung peristiwa akselerasi dan deselerasi
        boolean newBehaviorEvent =
                !currentDrivingState.equals(previousDrivingState);

        boolean isAccelerationOrDeceleration =
                currentDrivingState.equals("AKSELERASI")
                        || currentDrivingState.equals("DESELERASI");

        if (newBehaviorEvent && isAccelerationOrDeceleration) {

            if (lastBehaviorEventTimestamp == 0L
                    || currentTimestamp - lastBehaviorEventTimestamp >= 3000L) {

                if (currentDrivingState.equals("AKSELERASI")) {
                    accelerationEvents++;
                } else {
                    decelerationEvents++;
                }

                lastBehaviorEventTimestamp = currentTimestamp;
            }
        }

        previousDrivingState = currentDrivingState;

        updateDrivingBehaviorCard();

        previousSmoothedSpeed = currentSpeed;
        previousSpeedTimestamp = currentTimestamp;
    }

    private void updateDrivingBehaviorCard() {

        String evaluation;

        int totalEvents = accelerationEvents + decelerationEvents;

        if (totalEvents == 0) {
            evaluation = "Belum ada perubahan kecepatan signifikan.";

        } else if (totalEvents <= 5) {
            evaluation = "Pola perubahan kecepatan relatif stabil.";

        } else if (totalEvents <= 10) {
            evaluation = "Terdapat beberapa perubahan kecepatan.";

        } else {
            evaluation = "Perubahan kecepatan cukup sering terjadi.";
        }

        txtDrivingBehavior.setText(String.format(
                Locale.US,
                "Evaluasi Pola Berkendara\n"
                        + "Akselerasi: %d kali\n"
                        + "Deselerasi: %d kali\n\n"
                        + "%s",
                accelerationEvents,
                decelerationEvents,
                evaluation
        ));
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
        );
    }

    private void stopLocationUpdates() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    private void setupAccelerationChart() {

        accelerationDataSet = new LineDataSet(
                new ArrayList<>(),
                "Percepatan Linear"
        );

        accelerationDataSet.setColor(
                android.graphics.Color.rgb(180, 244, 58)
        );

        accelerationDataSet.setLineWidth(2f);
        accelerationDataSet.setDrawCircles(false);
        accelerationDataSet.setDrawValues(false);
        accelerationDataSet.setDrawFilled(true);
        accelerationDataSet.setFillColor(Color.rgb(34, 197, 94));
        accelerationDataSet.setFillAlpha(28);
        accelerationDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        accelerationDataSet.setCubicIntensity(0.15f);

        accelerationData = new LineData(accelerationDataSet);

        accelerationChart.setData(accelerationData);

        Description description = new Description();
        description.setText("Perubahan percepatan perangkat");
        accelerationChart.setDescription(description);

        accelerationChart.getXAxis().setPosition(
                XAxis.XAxisPosition.BOTTOM
        );
        accelerationChart.getXAxis().setGranularity(5f);
        accelerationChart.getXAxis().setGranularityEnabled(true);
        accelerationChart.getXAxis().setLabelCount(5, false);

        accelerationChart.getAxisRight().setEnabled(false);

        accelerationChart.getLegend().setEnabled(true);
        applyDarkChartStyle(accelerationChart);

        accelerationChart.invalidate();
    }

    private void setupSpeedChart() {

        speedDataSet = new LineDataSet(
                new ArrayList<>(),
                "Kecepatan GPS"
        );

        speedDataSet.setColor(
                android.graphics.Color.rgb(34, 197, 94)
        );

        speedDataSet.setLineWidth(2f);
        speedDataSet.setDrawCircles(false);
        speedDataSet.setDrawValues(false);
        speedDataSet.setDrawFilled(true);
        speedDataSet.setFillColor(Color.rgb(180, 244, 58));
        speedDataSet.setFillAlpha(24);
        speedDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        speedDataSet.setCubicIntensity(0.15f);

        speedData = new LineData(speedDataSet);

        speedChart.setData(speedData);

        Description description = new Description();
        description.setText("Perubahan kecepatan kendaraan");
        speedChart.setDescription(description);

        speedChart.getXAxis().setPosition(
                XAxis.XAxisPosition.BOTTOM
        );

        speedChart.getXAxis().setGranularity(5f);
        speedChart.getXAxis().setGranularityEnabled(true);
        speedChart.getXAxis().setLabelCount(5, false);

        speedChart.getAxisRight().setEnabled(false);
        speedChart.getAxisLeft().setValueFormatter(
                new com.github.mikephil.charting.formatter.ValueFormatter() {
                    @Override
                    public String getFormattedValue(float value) {
                        return String.format(Locale.US, "%.1f", value);
                    }
                }
        );
        speedChart.getLegend().setEnabled(true);

        speedChart.getAxisLeft().setAxisMinimum(0f);

        applyDarkChartStyle(speedChart);
        speedChart.invalidate();
    }

    private void applyDarkChartStyle(LineChart chart) {
        int labels = Color.rgb(148, 163, 184);
        int grid = Color.rgb(38, 61, 49);

        chart.setNoDataTextColor(labels);
        chart.getDescription().setTextColor(labels);
        chart.getLegend().setTextColor(labels);
        chart.getXAxis().setTextColor(labels);
        chart.getXAxis().setGridColor(grid);
        chart.getAxisLeft().setTextColor(labels);
        chart.getAxisLeft().setGridColor(grid);
        chart.getAxisRight().setTextColor(labels);
        chart.getAxisRight().setGridColor(grid);
    }

    private void resetMonitoringCharts() {

        // Buat ulang dataset acceleration
        setupAccelerationChart();

        // Buat ulang dataset speed
        setupSpeedChart();

        // Reset posisi waktu grafik
        lastAccelerationChartX = -1f;
        lastSpeedChartX = -1f;

        // Atur tampilan grafik
        accelerationChart.setVisibleXRangeMaximum(20f);
        speedChart.setVisibleXRangeMaximum(20f);

        accelerationChart.moveViewToX(0f);
        speedChart.moveViewToX(0f);

        accelerationChart.invalidate();
        speedChart.invalidate();
    }

    // DRIVING MONITOR - MULAI: cek izin lokasi/notifikasi, reset grafik, lalu mulai DrivingMonitorService.
    private void startMonitoring() {

        // Meminta izin notifikasi pada Android 13 ke atas
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
                && !notificationPermissionRequested) {

            notificationPermissionRequested = true;

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.POST_NOTIFICATIONS
                    },
                    NOTIFICATION_PERMISSION_REQUEST_CODE
            );

            return;
        }

        // Memastikan izin lokasi tersedia
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST_CODE
            );

            return;
        }
        resetMonitoringCharts();
        txtEcoScore.setText("--");
        txtEcoCategory.setText("Monitoring sedang berlangsung");
        txtEcoTip.setText(
                "Saran berkendara akan dibuat berdasarkan hasil monitoring."
        );

        Intent serviceIntent = new Intent(
                this,
                DrivingMonitorService.class
        );

        serviceIntent.setAction(
                DrivingMonitorService.ACTION_START
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        chartStartTime = System.currentTimeMillis();

        txtMonitoringStatus.setText(
                "Memulai monitoring..."
        );

        btnStartMonitoring.setEnabled(false);
        btnStopMonitoring.setEnabled(true);
    }

    // DRIVING MONITOR - BERHENTI: minta Service menghentikan GPS/sensor dan menyimpan ringkasan sesi.
    private void stopMonitoring() {

        Intent serviceIntent = new Intent(
                this,
                DrivingMonitorService.class
        );

        serviceIntent.setAction(
                DrivingMonitorService.ACTION_STOP
        );

        startService(serviceIntent);

        txtMonitoringStatus.setText(
                "Menghentikan monitoring..."
        );

        btnStopMonitoring.setEnabled(false);
    }


    private void updateSessionSummary() {

        float averageSpeed = speedSampleCount > 0
                ? averageSpeedSum / speedSampleCount
                : 0f;

        float distanceKm = totalDistanceMeters / 1000f;

        long minutes = totalDurationSeconds / 60;
        long seconds = totalDurationSeconds % 60;

        txtSessionSummary.setText(String.format(
                Locale.US,
                "Ringkasan Sesi Monitoring\n"
                        + "Durasi: %d menit %d detik\n"
                        + "Jarak tempuh: %.2f km\n"
                        + "Kecepatan rata-rata: %.1f km/jam\n"
                        + "Kecepatan maksimum: %.1f km/jam",
                minutes,
                seconds,
                distanceKm,
                averageSpeed,
                maximumSpeed
        ));
    }

    // CALLBACK SENSOR LAMA: tidak didaftarkan di Activity; alur aktif membaca sensor ada di DrivingMonitorService.onSensorChanged().
    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {

            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            String sensorData = String.format(
                    Locale.US,
                    "X: %.2f m/s²\nY: %.2f m/s²\nZ: %.2f m/s²",
                    x, y, z
            );

            txtAccelerometer.setText(sensorData);

            // Memulai estimasi gravitasi dari pembacaan pertama
            if (!gravityInitialized) {
                gravity[0] = x;
                gravity[1] = y;
                gravity[2] = z;
                gravityInitialized = true;
            }

// Memisahkan gravitasi menggunakan Low-Pass Filter
            gravity[0] = FILTER_ALPHA * gravity[0]
                    + (1 - FILTER_ALPHA) * x;

            gravity[1] = FILTER_ALPHA * gravity[1]
                    + (1 - FILTER_ALPHA) * y;

            gravity[2] = FILTER_ALPHA * gravity[2]
                    + (1 - FILTER_ALPHA) * z;

// Menghitung estimasi percepatan linear
            float linearX = x - gravity[0];
            float linearY = y - gravity[1];
            float linearZ = z - gravity[2];

            double linearMagnitude = Math.sqrt(
                    linearX * linearX
                            + linearY * linearY
                            + linearZ * linearZ
            );
            // Menambahkan data percepatan ke grafik
            // Memperbarui grafik setiap 200 milidetik
            long currentTime = System.currentTimeMillis();

            if (currentTime - lastChartUpdateTime >= 200) {

                float elapsedSeconds =
                        (currentTime - chartStartTime) / 1000f;

                accelerationData.addEntry(
                        new Entry(elapsedSeconds, (float) linearMagnitude),
                        0
                );

                lastChartUpdateTime = currentTime;

                accelerationData.notifyDataChanged();
                accelerationChart.notifyDataSetChanged();

                // Menampilkan 20 detik data terakhir
                accelerationChart.setVisibleXRangeMaximum(20);
                accelerationChart.moveViewToX(elapsedSeconds);
                accelerationChart.invalidate();
            }

// Membandingkan perubahan percepatan linear
            // Proses kalibrasi awal
            if (isCalibrating) {

                if (hasPreviousMagnitude) {
                    float change = Math.abs(
                            (float) linearMagnitude - previousMagnitude
                    );

                    calibrationNoiseTotal += change;
                    calibrationSampleCount++;
                }

                previousMagnitude = (float) linearMagnitude;
                hasPreviousMagnitude = true;

                long elapsedTime = System.currentTimeMillis()
                        - calibrationStartTime;

                txtDrivingAnalysis.setText(
                        "Kalibrasi sensor sedang berlangsung...\n"
                                + "Mohon letakkan HP dalam kondisi diam."
                );

                if (elapsedTime >= 3000) {

                    float averageNoise = 0;

                    if (calibrationSampleCount > 0) {
                        averageNoise = calibrationNoiseTotal
                                / calibrationSampleCount;
                    }

                    noiseThreshold = Math.max(
                            0.8f,
                            averageNoise * 3.0f
                    );

                    isCalibrating = false;

                    txtDrivingAnalysis.setText(
                            "Kalibrasi selesai!\nMonitoring siap digunakan."
                    );
                }

                return;
            }

// Analisis gerakan setelah kalibrasi
            if (hasPreviousMagnitude) {

                float change = Math.abs(
                        (float) linearMagnitude - previousMagnitude
                );

                String analysis;

                if (change < noiseThreshold) {

                    analysis = "Kondisi: Stabil\n"
                            + "Perubahan gerakan masih dalam batas toleransi.";

                } else if (change < noiseThreshold * 3.0f) {

                    analysis = "Kondisi: Gerakan Sedang\n"
                            + "Terdeteksi perubahan gerakan perangkat.";

                } else {

                    analysis = "Kondisi: Gerakan Kuat\n"
                            + "Terdeteksi perubahan gerakan yang besar.";
                }

                txtDrivingAnalysis.setText(
                        String.format(
                                Locale.US,
                                "Percepatan linear: %.2f m/s²\n"
                                        + "Perubahan percepatan: %.2f m/s²\n"
                                        + "Batas toleransi: %.2f m/s²\n\n%s",
                                linearMagnitude,
                                change,
                                noiseThreshold,
                                analysis
                        )
                );
            }

            previousMagnitude = (float) linearMagnitude;
            hasPreviousMagnitude = true;
        }
        if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            String sensorData = String.format(
                    Locale.US,
                    "X: %.2f rad/s\nY: %.2f rad/s\nZ: %.2f rad/s",
                    x, y, z
            );

            TextView txtGyroscope = findViewById(R.id.txtGyroscope);
            txtGyroscope.setText(sensorData);
        }
        if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            String sensorData = String.format(
                    Locale.US,
                    "X: %.2f µT\nY: %.2f µT\nZ: %.2f µT",
                    x, y, z
            );

            ((TextView) findViewById(R.id.txtMagnetometer))
                    .setText(sensorData);
        }
        if (event.sensor.getType() == Sensor.TYPE_LIGHT) {
            float lightValue = event.values[0];

            String sensorData = String.format(
                    Locale.US,
                    "Intensitas cahaya: %.2f lux",
                    lightValue
            );

            ((TextView) findViewById(R.id.txtLightSensor))
                    .setText(sensorData);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Tidak ada tindakan khusus untuk perubahan akurasi.
    }


    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == NOTIFICATION_PERMISSION_REQUEST_CODE) {

            // Monitoring tetap dapat dimulai jika izin notifikasi ditolak.
            startMonitoring();

        } else if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {

            boolean locationGranted = false;

            for (int result : grantResults) {
                if (result == PackageManager.PERMISSION_GRANTED) {
                    locationGranted = true;
                    break;
                }
            }

            if (locationGranted) {
                startMonitoring();
            } else {

                txtGpsSpeed.setText(
                        "Kecepatan GPS\nIzin lokasi belum diberikan."
                );

                Toast.makeText(
                        this,
                        "Izin lokasi diperlukan untuk monitoring.",
                        Toast.LENGTH_LONG
                ).show();

                btnStartMonitoring.setEnabled(true);
            }
        }
    }


    private void saveMonitoringSession() {

        if (sessionSaved || monitoringStartTime == 0L) {
            return;
        }

        float averageSpeed = speedSampleCount > 0
                ? averageSpeedSum / speedSampleCount
                : 0f;

        String createdAt = new java.text.SimpleDateFormat(
                "dd-MM-yyyy HH:mm",
                Locale.getDefault()
        ).format(new java.util.Date());

        boolean success = historyDatabase.insertMonitoringSession(
                totalDurationSeconds,
                totalDistanceMeters,
                averageSpeed,
                maximumSpeed,
                accelerationEvents,
                decelerationEvents,
                createdAt
        );

        if (success) {
            sessionSaved = true;

            Toast.makeText(
                    this,
                    "Hasil monitoring berhasil disimpan!",
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            Toast.makeText(
                    this,
                    "Gagal menyimpan hasil monitoring.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    private void initializeEcoAdviceModel() {
        try {
            GenerativeModel firebaseAI = FirebaseAI.getInstance(
                    GenerativeBackend.googleAI()
            ).generativeModel("gemini-3.5-flash-lite");
            ecoAdviceModel = GenerativeModelFutures.from(firebaseAI);
        } catch (IllegalStateException error) {
            Log.e(TAG, "Firebase AI tidak dapat diinisialisasi.", error);
        }
    }

    // SARAN ECO-DRIVING AI: kirim ringkasan sesi tersimpan ke Firebase AI; skor tetap dihitung lokal oleh Service.
    private void requestEcoAdvice(
            long sessionId,
            int ecoScore,
            String ecoCategory,
            float distanceMeters,
            long durationSeconds,
            float averageSpeed,
            float maximumSpeed,
            int accelerationCount,
            int decelerationCount,
            String fallbackTip) {

        if (sessionId == requestedEcoAdviceSessionId) {
            return;
        }
        requestedEcoAdviceSessionId = sessionId;

        String fallbackReport = buildFallbackEcoReport(
                ecoScore,
                ecoCategory,
                distanceMeters,
                accelerationCount,
                decelerationCount,
                fallbackTip
        );

        if (ecoAdviceModel == null) {
            showEcoAdviceFailure(
                    fallbackReport,
                    new IllegalStateException("Model AI belum siap.")
            );
            return;
        }

        txtEcoTip.setText(
                fallbackReport + "\n\nAnalisis AI sedang disusun..."
        );

        String prompt = "Buat laporan Eco-Driving dalam bahasa Indonesia berdasarkan "
                + "hanya metrik sesi di bawah. Jangan hitung ulang atau mengubah skor "
                + "dan kategori. Jangan menyimpulkan konsumsi BBM aktual, kondisi jalan, "
                + "atau penyebab yang tidak ada di data. Jangan mengklaim perbandingan "
                + "dengan perjalanan sebelumnya. Utamakan keselamatan dan jangan "
                + "menyarankan tindakan yang melanggar aturan lalu lintas.\n\n"
                + "Gunakan format teks biasa berikut, dengan judul persis seperti ini:\n"
                + "Analisis perjalanan\n"
                + "[Ringkas pola berdasarkan skor dan jumlah kejadian dalam 1-2 kalimat. "
                + "Jelaskan bahwa skor mencerminkan pola perubahan kecepatan, bukan "
                + "pengukuran BBM aktual.]\n\n"
                + "Saran untuk perjalanan berikutnya:\n"
                + "• [Saran praktis dan spesifik]\n"
                + "• [Saran praktis dan aman]\n"
                + "• [Saran tambahan bila relevan]\n"
                + "Jangan gunakan markdown, jangan mengarang angka, dan buat saran "
                + "yang relevan dengan metrik. Jika pola tidak cukup jelas, berikan "
                + "saran berkendara hemat yang umum dan aman.\n\n"
                + "Skor Eco-Driving: " + ecoScore + "/100\n"
                + "Kategori: " + ecoCategory + "\n"
                + String.format(
                        Locale.US,
                        "Jarak: %.2f km\nDurasi: %d detik\n"
                                + "Kecepatan rata-rata: %.1f km/jam\n"
                                + "Kecepatan maksimum: %.1f km/jam\n",
                        distanceMeters / 1000f,
                        durationSeconds,
                        averageSpeed,
                        maximumSpeed
                )
                + "Jumlah akselerasi terdeteksi: " + accelerationCount + "\n"
                + "Jumlah deselerasi terdeteksi: " + decelerationCount;

        Content content = new Content.Builder()
                .addText(prompt)
                .build();

        ListenableFuture<GenerateContentResponse> response;
        try {
            response = ecoAdviceModel.generateContent(content);
        } catch (IllegalStateException error) {
            showEcoAdviceFailure(fallbackReport, error);
            return;
        }

        Futures.addCallback(
                response,
                new FutureCallback<GenerateContentResponse>() {
                    @Override
                    public void onSuccess(GenerateContentResponse result) {
                        String report = result == null ? null : result.getText();
                        if (report == null
                                || report.trim().isEmpty()
                                || report.trim().length() > 900
                                || !report.contains("Analisis perjalanan")
                                || !report.contains(
                                        "Saran untuk perjalanan berikutnya"
                                )) {
                            showEcoAdviceFailure(
                                    fallbackReport,
                                    new IllegalStateException(
                                            "Respons analisis AI tidak lengkap atau "
                                                    + "terlalu panjang."
                                    )
                            );
                            return;
                        }

                        String cleanReport = report.trim();
                        boolean saved = saveEcoAdviceToHistory(
                                sessionId,
                                cleanReport
                        );
                        if (!saved) {
                            Log.e(
                                    TAG,
                                    "Analisis AI untuk sesi " + sessionId
                                            + " tidak berhasil disimpan."
                            );
                        }

                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed() || txtEcoTip == null) {
                                return;
                            }
                            String reportText = saved
                                    ? cleanReport
                                    : "Analisis AI belum tersimpan.\n\n" + cleanReport;
                            txtEcoTip.setText(reportText);
                        });
                    }

                    @Override
                    public void onFailure(Throwable error) {
                        showEcoAdviceFailure(fallbackReport, error);
                    }
                },
                MoreExecutors.directExecutor()
        );
    }

    private String buildFallbackEcoReport(
            int ecoScore,
            String ecoCategory,
            float distanceMeters,
            int accelerationCount,
            int decelerationCount,
            String fallbackTip) {

        String analysis = String.format(
                Locale.getDefault(),
                "Selama %.2f km terdeteksi %d akselerasi dan %d deselerasi. "
                        + "Skor %d/100 (%s) menggambarkan pola perubahan kecepatan, "
                        + "bukan pengukuran konsumsi BBM aktual.",
                distanceMeters / 1000f,
                accelerationCount,
                decelerationCount,
                ecoScore,
                ecoCategory
        );

        return "Analisis perjalanan\n"
                + analysis
                + "\n\nSaran untuk perjalanan berikutnya:\n• "
                + fallbackTip;
    }

    private boolean saveEcoAdviceToHistory(long sessionId, String report) {
        TripHistoryDatabase database =
                new TripHistoryDatabase(getApplicationContext());
        try {
            return database.updateMonitoringEcoTip(sessionId, report);
        } catch (SQLiteException error) {
            Log.e(TAG, "Gagal menyimpan analisis AI ke riwayat.", error);
            return false;
        } finally {
            database.close();
        }
    }

    private void showEcoAdviceFailure(String fallbackReport, Throwable error) {
        Log.e(TAG, "Gagal membuat analisis Eco-Driving dengan AI.", error);
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed() || txtEcoTip == null) {
                return;
            }
            txtEcoTip.setText(
                    fallbackReport
                            + "\n\nAnalisis AI tidak tersedia; laporan lokal tetap ditampilkan."
            );
        });
    }


    // PENERIMA DATA MONITORING: baca broadcast Service untuk memperbarui kartu sensor, metrik, grafik, dan laporan AI.
    private void setupMonitoringReceiver() {

        monitoringReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {

                if (!DrivingMonitorService.ACTION_UPDATE.equals(
                        intent.getAction())) {
                    return;
                }

                isMonitoring = intent.getBooleanExtra(
                        DrivingMonitorService.EXTRA_RUNNING, false);

                float speed = intent.getFloatExtra(
                        DrivingMonitorService.EXTRA_SPEED, 0f);

                float distance = intent.getFloatExtra(
                        DrivingMonitorService.EXTRA_DISTANCE, 0f);

                long duration = intent.getLongExtra(
                        DrivingMonitorService.EXTRA_DURATION, 0L);

                float average = intent.getFloatExtra(
                        DrivingMonitorService.EXTRA_AVERAGE, 0f);

                float maximum = intent.getFloatExtra(
                        DrivingMonitorService.EXTRA_MAXIMUM, 0f);

                int accelerationCount = intent.getIntExtra(
                        DrivingMonitorService.EXTRA_ACCELERATION_EVENTS, 0);

                int decelerationCount = intent.getIntExtra(
                        DrivingMonitorService.EXTRA_DECELERATION_EVENTS, 0);

                int ecoScore = intent.getIntExtra(
                        DrivingMonitorService.EXTRA_ECO_SCORE,
                        -1
                );

                String ecoCategory = intent.getStringExtra(
                        DrivingMonitorService.EXTRA_ECO_CATEGORY
                );

                String ecoTip = intent.getStringExtra(
                        DrivingMonitorService.EXTRA_ECO_TIP
                );
                long sessionId = intent.getLongExtra(
                        DrivingMonitorService.EXTRA_SESSION_ID,
                        -1L
                );

                if (ecoScore >= 0) {
                    txtEcoScore.setText(ecoScore + "/100");
                } else {
                    txtEcoScore.setText("--");
                }

                txtEcoCategory.setText(
                        ecoCategory != null
                                ? ecoCategory
                                : "Data belum tersedia"
                );

                txtEcoTip.setText(
                        ecoTip != null
                                ? ecoTip
                                : "Belum ada saran."
                );

                txtGpsSpeed.setText(String.format(
                        Locale.US,
                        "Kecepatan GPS\n%.1f km/jam",
                        speed
                ));

                txtAccelerometer.setText(
                        intent.getStringExtra(
                                DrivingMonitorService.EXTRA_ACCELEROMETER)
                );

                ((TextView) findViewById(R.id.txtGyroscope)).setText(
                        intent.getStringExtra(
                                DrivingMonitorService.EXTRA_GYROSCOPE)
                );

                ((TextView) findViewById(R.id.txtMagnetometer)).setText(
                        intent.getStringExtra(
                                DrivingMonitorService.EXTRA_MAGNETOMETER)
                );

                ((TextView) findViewById(R.id.txtLightSensor)).setText(
                        intent.getStringExtra(
                                DrivingMonitorService.EXTRA_LIGHT)
                );
                String lightCategory = intent.getStringExtra(
                        DrivingMonitorService.EXTRA_LIGHT_CATEGORY
                );

                String lightRecommendation = intent.getStringExtra(
                        DrivingMonitorService.EXTRA_LIGHT_RECOMMENDATION
                );

                if (lightCategory != null) {
                    txtLightAnalysis.setText(
                            "Kondisi pencahayaan: " + lightCategory
                    );
                }

                if (lightRecommendation != null) {
                    txtLightRecommendation.setText(
                            lightRecommendation
                    );
                }

                txtDrivingAnalysis.setText(
                        intent.getStringExtra(
                                DrivingMonitorService.EXTRA_ANALYSIS)
                );

                txtSpeedAnalysis.setText(
                        "Analisis Kecepatan\n"
                                + intent.getStringExtra(
                                DrivingMonitorService.EXTRA_SPEED_ANALYSIS)
                );

                accelerationEvents = accelerationCount;
                decelerationEvents = decelerationCount;

                txtDrivingBehavior.setText(
                        "Evaluasi Pola Berkendara\n"
                                + "Akselerasi: " + accelerationCount + " kali\n"
                                + "Deselerasi: " + decelerationCount + " kali\n\n"
                                + intent.getStringExtra(
                                DrivingMonitorService.EXTRA_BEHAVIOR)
                );

                long minutes = duration / 60;
                long seconds = duration % 60;

                txtSessionSummary.setText(String.format(
                        Locale.US,
                        "Ringkasan Sesi Monitoring\n"
                                + "Durasi: %d menit %d detik\n"
                                + "Jarak tempuh: %.2f km\n"
                                + "Kecepatan rata-rata: %.1f km/jam\n"
                                + "Kecepatan maksimum: %.1f km/jam",
                        minutes,
                        seconds,
                        distance / 1000f,
                        average,
                        maximum
                ));

                if (!isMonitoring
                        && sessionId > 0L
                        && ecoScore >= 0
                        && ecoTip != null) {
                    requestEcoAdvice(
                            sessionId,
                            ecoScore,
                            ecoCategory,
                            distance,
                            duration,
                            average,
                            maximum,
                            accelerationCount,
                            decelerationCount,
                            ecoTip
                    );
                }

                if (isMonitoring) {

                    txtMonitoringStatus.setText(
                            "Monitoring sedang berjalan"
                    );

                    btnStartMonitoring.setEnabled(false);
                    btnStopMonitoring.setEnabled(true);

                    // Waktu sesi dengan presisi milidetik
                    long elapsedMillis = intent.getLongExtra(
                            DrivingMonitorService.EXTRA_ELAPSED_MILLIS,
                            0L
                    );

                    float elapsed = elapsedMillis / 1000f;

                    float linearAcceleration = intent.getFloatExtra(
                            DrivingMonitorService.EXTRA_LINEAR_ACCELERATION,
                            0f
                    );

                    if (elapsed > lastAccelerationChartX) {

                        accelerationData.addEntry(
                                new Entry(elapsed, linearAcceleration),
                                0
                        );

                        lastAccelerationChartX = elapsed;
                    }

                    accelerationData.notifyDataChanged();
                    accelerationChart.notifyDataSetChanged();
                    accelerationChart.setVisibleXRangeMaximum(20);
                    accelerationChart.moveViewToX(elapsed);
                    accelerationChart.postInvalidate();

                    if (elapsed > lastSpeedChartX) {

                        speedData.addEntry(
                                new Entry(elapsed, speed),
                                0
                        );

                        lastSpeedChartX = elapsed;
                    }

                    speedData.notifyDataChanged();
                    speedChart.notifyDataSetChanged();
                    speedChart.setVisibleXRangeMaximum(20);
                    speedChart.moveViewToX(elapsed);
                    speedChart.postInvalidate();

                    accelerationChart.getDescription().setText(
                            "Jumlah data: " + accelerationData.getEntryCount()
                                    + "\nX terakhir: " + elapsed
                                    + "\nY terakhir: " + linearAcceleration
                    );

                    speedChart.getDescription().setText(
                            "Jumlah data: " + speedData.getEntryCount()
                                    + "\nX terakhir: " + elapsed
                                    + "\nY terakhir: " + speed
                    );

                } else {

                    txtMonitoringStatus.setText(
                            "Monitoring dihentikan"
                    );

                    btnStartMonitoring.setEnabled(true);
                    btnStopMonitoring.setEnabled(false);
                }
            }
        };
    }

    @Override
    protected void onStart() {
        super.onStart();

        IntentFilter filter = new IntentFilter(
                DrivingMonitorService.ACTION_UPDATE
        );

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                    monitoringReceiver,
                    filter,
                    Context.RECEIVER_NOT_EXPORTED
            );
        } else {
            registerReceiver(monitoringReceiver, filter);
        }

    }

    @Override
    protected void onStop() {
        try {
            unregisterReceiver(monitoringReceiver);
        } catch (IllegalArgumentException ignored) {
        }

        super.onStop();
    }


    @Override
    protected void onDestroy() {
        if (historyDatabase != null) {
            historyDatabase.close();
        }

        super.onDestroy();
    }
}
