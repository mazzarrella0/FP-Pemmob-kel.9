package com.example.hematin;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DrivingMonitorService extends Service
        implements SensorEventListener {

    public static final String ACTION_START =
            "com.example.hematin.START_MONITORING";

    public static final String ACTION_STOP =
            "com.example.hematin.STOP_MONITORING";

    public static final String ACTION_UPDATE =
            "com.example.hematin.MONITORING_UPDATE";

    public static final String EXTRA_RUNNING = "running";
    public static final String EXTRA_SPEED = "speed";
    public static final String EXTRA_DISTANCE = "distance";
    public static final String EXTRA_DURATION = "duration";
    public static final String EXTRA_ELAPSED_MILLIS = "elapsed_millis";
    public static final String EXTRA_AVERAGE = "average";
    public static final String EXTRA_MAXIMUM = "maximum";
    public static final String EXTRA_ACCELERATION_EVENTS = "acceleration_events";
    public static final String EXTRA_DECELERATION_EVENTS = "deceleration_events";
    public static final String EXTRA_ACCELEROMETER = "accelerometer";
    public static final String EXTRA_GYROSCOPE = "gyroscope";
    public static final String EXTRA_MAGNETOMETER = "magnetometer";
    public static final String EXTRA_LIGHT = "light";
    public static final String EXTRA_LIGHT_CATEGORY = "light_category";
    public static final String EXTRA_LIGHT_RECOMMENDATION =
            "light_recommendation";
    public static final String EXTRA_ANALYSIS = "analysis";
    public static final String EXTRA_SPEED_ANALYSIS = "speed_analysis";
    public static final String EXTRA_BEHAVIOR = "behavior";
    public static final String EXTRA_LINEAR_ACCELERATION = "linear_acceleration";
    public static final String EXTRA_ECO_SCORE = "eco_score";
    public static final String EXTRA_ECO_CATEGORY = "eco_category";
    public static final String EXTRA_ECO_TIP = "eco_tip";
    public static final String EXTRA_SESSION_ID = "session_id";

    private static final int NOTIFICATION_ID = 2001;
    private static final String CHANNEL_ID = "hematin_monitoring";

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor gyroscope;
    private Sensor magnetometer;
    private Sensor lightSensor;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;

    private TripHistoryDatabase historyDatabase;

    private boolean isMonitoring = false;
    private boolean sessionSaved = false;
    private long savedSessionId = -1L;

    private float[] gravity = new float[3];
    private boolean gravityInitialized = false;

    private static final float FILTER_ALPHA = 0.8f;

    private boolean isCalibrating = true;
    private long calibrationStartTime;

    private float calibrationNoiseTotal = 0f;
    private int calibrationSampleCount = 0;
    private float noiseThreshold = 0.8f;

    private float previousMagnitude = 0f;
    private boolean hasPreviousMagnitude = false;

    private float smoothedSpeed = 0f;
    private boolean isFirstSpeedReading = true;

    private static final float SPEED_SMOOTHING_ALPHA = 0.3f;

    private float previousSmoothedSpeed = 0f;
    private long previousSpeedTimestamp = 0L;

    private int accelerationEvents = 0;
    private int decelerationEvents = 0;

    private String previousDrivingState = "STABIL";
    private long lastBehaviorEventTimestamp = 0L;

    private long monitoringStartTime = 0L;
    private long totalDurationSeconds = 0L;

    private float totalDistanceMeters = 0f;
    private float averageSpeedSum = 0f;
    private int speedSampleCount = 0;
    private float maximumSpeed = 0f;

    private Location previousLocation;

    private float currentSpeed = 0f;
    private float currentLinearAcceleration = 0f;

    private String accelerometerText = "Belum ada data";
    private String gyroscopeText = "Belum ada data";
    private String magnetometerText = "Belum ada data";
    private String lightText = "Menunggu data Light Sensor...";
    private String lightCategory = "Menunggu data";
    private String lightRecommendation =
            "Rekomendasi akan muncul setelah sensor membaca kondisi pencahayaan.";

    private String drivingAnalysis = "Kalibrasi sensor...";
    private String speedAnalysis = "Mengumpulkan data GPS...";
    private String drivingBehavior = "Menunggu data monitoring...";

    private long lastBroadcastTime = 0L;
    private float currentLightLux = -1f;

    @Override
    public void onCreate() {
        super.onCreate();

        sensorManager =
                (SensorManager) getSystemService(SENSOR_SERVICE);

        accelerometer = sensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER);

        gyroscope = sensorManager.getDefaultSensor(
                Sensor.TYPE_GYROSCOPE);

        magnetometer = sensorManager.getDefaultSensor(
                Sensor.TYPE_MAGNETIC_FIELD);

        lightSensor = sensorManager.getDefaultSensor(
                Sensor.TYPE_LIGHT);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        historyDatabase = new TripHistoryDatabase(this);

        createNotificationChannel();

        locationRequest = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                1000
        )
                .setMinUpdateIntervalMillis(500)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                if (result == null || !isMonitoring) return;

                Location location = result.getLastLocation();

                if (location == null) return;

                processLocation(location);
                sendMonitoringUpdate();
            }
        };
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent == null) {
            return START_NOT_STICKY;
        }

        String action = intent.getAction();

        if (ACTION_START.equals(action)) {
            if (!isMonitoring) {
                startMonitoring();
            }
        } else if (ACTION_STOP.equals(action)) {
            stopMonitoring();
        }

        return START_NOT_STICKY;
    }

    // DRIVING MONITOR: mulai layanan foreground, daftarkan sensor yang tersedia, lalu aktifkan pembacaan GPS.
    private void startMonitoring() {

        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            stopSelf();
            return;
        }

        Notification notification =
                buildNotification("GPS dan sensor sedang aktif.");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            );
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        resetSessionData();

        isMonitoring = true;

        if (accelerometer != null) {
            sensorManager.registerListener(
                    this,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }

        if (gyroscope != null) {
            sensorManager.registerListener(
                    this,
                    gyroscope,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }

        if (magnetometer != null) {
            sensorManager.registerListener(
                    this,
                    magnetometer,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }

        if (lightSensor != null) {
            sensorManager.registerListener(
                    this,
                    lightSensor,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }

        fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
        );

        sendMonitoringUpdate();
    }

    private void resetSessionData() {

        sessionSaved = false;
        savedSessionId = -1L;

        monitoringStartTime = SystemClock.elapsedRealtime();
        totalDurationSeconds = 0L;

        totalDistanceMeters = 0f;
        averageSpeedSum = 0f;
        speedSampleCount = 0;
        maximumSpeed = 0f;

        previousLocation = null;

        smoothedSpeed = 0f;
        isFirstSpeedReading = true;

        previousSmoothedSpeed = 0f;
        previousSpeedTimestamp = 0L;

        accelerationEvents = 0;
        decelerationEvents = 0;

        previousDrivingState = "STABIL";
        lastBehaviorEventTimestamp = 0L;

        gravityInitialized = false;
        hasPreviousMagnitude = false;

        isCalibrating = true;
        calibrationStartTime = System.currentTimeMillis();

        calibrationNoiseTotal = 0f;
        calibrationSampleCount = 0;
        noiseThreshold = 0.8f;

        drivingAnalysis = "Kalibrasi sensor...";
        speedAnalysis = "Mengumpulkan data GPS...";
        drivingBehavior = "Menunggu data monitoring...";

        currentSpeed = 0f;
        currentLightLux = -1f;
        lightCategory = "Menunggu data";
        lightRecommendation =
                "Rekomendasi akan muncul setelah sensor membaca kondisi pencahayaan.";
        lightText = "Menunggu data Light Sensor...";
    }

    // GPS PERJALANAN: hitung jarak dan kecepatan dari lokasi, lalu teruskan ke analisis perilaku berkendara.
    private void processLocation(Location location) {

        float rawSpeedKmh = location.hasSpeed()
                ? location.getSpeed() * 3.6f
                : 0f;

        if (isFirstSpeedReading) {
            smoothedSpeed = rawSpeedKmh;
            isFirstSpeedReading = false;
        } else {
            smoothedSpeed =
                    SPEED_SMOOTHING_ALPHA * rawSpeedKmh
                            + (1 - SPEED_SMOOTHING_ALPHA) * smoothedSpeed;
        }

        currentSpeed = smoothedSpeed;

        long timestamp =
                location.getElapsedRealtimeNanos() / 1000000L;

        updateSpeedAnalysis(currentSpeed, timestamp);

        if (previousLocation != null) {

            float distance = previousLocation.distanceTo(location);

            if (distance >= 2f && distance <= 100f) {
                totalDistanceMeters += distance;
            }
        }

        previousLocation = new Location(location);

        if (location.hasSpeed()) {

            float raw = location.getSpeed() * 3.6f;

            if (raw >= 0f && raw <= 200f) {
                averageSpeedSum += raw;
                speedSampleCount++;

                if (raw > maximumSpeed) {
                    maximumSpeed = raw;
                }
            }
        }

        totalDurationSeconds =
                (SystemClock.elapsedRealtime() - monitoringStartTime) / 1000L;
    }

    // ANALISIS KECEPATAN GPS: perubahan kecepatan memicu hitungan akselerasi/deselerasi untuk skor Eco-Driving.
    private void updateSpeedAnalysis(
            float currentSpeed,
            long currentTimestamp) {

        if (previousSpeedTimestamp == 0L) {
            previousSmoothedSpeed = currentSpeed;
            previousSpeedTimestamp = currentTimestamp;
            speedAnalysis = "Mengumpulkan data GPS...";
            return;
        }

        float timeDifference =
                (currentTimestamp - previousSpeedTimestamp) / 1000f;

        if (timeDifference <= 0 || timeDifference > 10) {
            previousSmoothedSpeed = currentSpeed;
            previousSpeedTimestamp = currentTimestamp;
            return;
        }

        float acceleration =
                (currentSpeed - previousSmoothedSpeed) / timeDifference;

        if (Math.abs(acceleration) < 0.1f) {
            acceleration = 0f;
        }

        String state;

        if (currentSpeed < 3f) {
            speedAnalysis = "Kendaraan berhenti atau bergerak sangat lambat";
            state = "STABIL";

        } else if (acceleration > 1.5f) {
            speedAnalysis = "Akselerasi terdeteksi";
            state = "AKSELERASI";

        } else if (acceleration < -1.5f) {
            speedAnalysis = "Deselerasi terdeteksi";
            state = "DESELERASI";

        } else {
            speedAnalysis = "Kecepatan relatif stabil";
            state = "STABIL";
        }

        boolean newEvent = !state.equals(previousDrivingState);

        if (newEvent
                && (state.equals("AKSELERASI")
                || state.equals("DESELERASI"))) {

            if (lastBehaviorEventTimestamp == 0L
                    || currentTimestamp - lastBehaviorEventTimestamp >= 3000L) {

                if (state.equals("AKSELERASI")) {
                    accelerationEvents++;
                } else {
                    decelerationEvents++;
                }

                lastBehaviorEventTimestamp = currentTimestamp;
            }
        }

        previousDrivingState = state;

        updateDrivingBehavior();

        previousSmoothedSpeed = currentSpeed;
        previousSpeedTimestamp = currentTimestamp;
    }

    private void updateDrivingBehavior() {

        int total = accelerationEvents + decelerationEvents;

        String evaluation;

        if (total == 0) {
            evaluation = "Belum ada perubahan kecepatan signifikan.";
        } else if (total <= 5) {
            evaluation = "Pola perubahan kecepatan relatif stabil.";
        } else if (total <= 10) {
            evaluation = "Terdapat beberapa perubahan kecepatan.";
        } else {
            evaluation = "Perubahan kecepatan cukup sering terjadi.";
        }

        drivingBehavior =
                "Akselerasi: " + accelerationEvents
                        + " kali\nDeselerasi: " + decelerationEvents
                        + " kali\n\n" + evaluation;
    }

    // SKOR ECO-DRIVING: normalisasi jumlah kejadian per 10 km dan batasi skor minimum sesuai rumus aplikasi.
    private int calculateEcoScore() {

        float distanceKm = totalDistanceMeters / 1000f;

        // Jarak minimal untuk penilaian yang lebih masuk akal
        if (distanceKm < 1f) {
            return -1;
        }

        int totalEvents = accelerationEvents + decelerationEvents;

        // Jumlah kejadian per 10 km
        float eventsPer10Km = (totalEvents / distanceKm) * 10f;

        // Setiap kejadian per 10 km mengurangi 2 poin
        int penalty = Math.round(eventsPer10Km * 2f);

        return Math.max(40, 100 - penalty);
    }

    private String getEcoCategory(int score) {

        if (score < 0) {
            return "Data belum cukup";
        } else if (score >= 90) {
            return "Sangat Baik";
        } else if (score >= 80) {
            return "Baik";
        } else if (score >= 70) {
            return "Cukup";
        } else if (score >= 60) {
            return "Perlu Ditingkatkan";
        } else {
            return "Kurang";
        }
    }

    private String getEcoTip() {

        float distanceKm = totalDistanceMeters / 1000f;

        if (distanceKm < 1f) {
            return "Lakukan monitoring pada perjalanan minimal 1 km "
                    + "agar pola berkendara dapat dievaluasi.";
        }

        float accelerationRate =
                (accelerationEvents / distanceKm) * 10f;

        float decelerationRate =
                (decelerationEvents / distanceKm) * 10f;

        if (accelerationEvents == 0 && decelerationEvents == 0) {

            return "Belum ada perubahan kecepatan signifikan yang terdeteksi. "
                    + "Pertahankan kecepatan yang stabil dan sesuai kondisi jalan. "
                    + "Akselerasikan kendaraan secara bertahap.";
        }

        if (accelerationRate > decelerationRate
                && accelerationRate > 3f) {

            return "Akselerasi lebih sering terdeteksi pada sesi ini "
                    + "(" + accelerationEvents + " kali, dibandingkan "
                    + decelerationEvents + " kali deselerasi). "
                    + "Untuk membantu menghemat BBM, tekan pedal gas secara "
                    + "bertahap dan hindari menambah kecepatan secara mendadak. "
                    + "Pertahankan kecepatan yang stabil sesuai batas dan "
                    + "kondisi jalan.";
        }

        if (decelerationRate > accelerationRate
                && decelerationRate > 3f) {

            return "Deselerasi lebih sering terdeteksi pada sesi ini "
                    + "(" + decelerationEvents + " kali, dibandingkan "
                    + accelerationEvents + " kali akselerasi). "
                    + "Untuk membantu menghemat BBM, jaga jarak aman dan "
                    + "antisipasi lampu lalu lintas atau kepadatan dari jauh. "
                    + "Lepas pedal gas secara bertahap dan lakukan pengereman "
                    + "halus bila aman. Prioritaskan keselamatan dan kondisi jalan.";
        }

        return "Perubahan akselerasi dan deselerasi relatif seimbang pada sesi ini. "
                + "Untuk membantu menghemat BBM, usahakan kecepatan tetap stabil, "
                + "akselerasikan kendaraan secara bertahap, dan antisipasi kondisi "
                + "jalan agar tidak perlu sering mengerem. Selalu patuhi batas "
                + "kecepatan dan utamakan keselamatan.";
    }



    // SENSOR CAHAYA: ubah nilai lux menjadi kategori pencahayaan dan rekomendasi umum berbasis aturan.
    private void analyzeLightCondition(float lux) {

        currentLightLux = lux;

        String newCategory;
        String recommendation;
        String notificationText;

        if (lux <= 20f) {

            newCategory = "Sangat Rendah";

            recommendation =
                    "Pencahayaan lingkungan sangat rendah. "
                            + "Pastikan lampu kendaraan menyala dan "
                            + "perhatikan jarak pandang.";

            notificationText =
                    "Pencahayaan lingkungan sangat rendah. Pastikan lampu kendaraan menyala";

        } else if (lux <= 50f) {

            newCategory = "Rendah";

            recommendation =
                    "Pencahayaan lingkungan rendah. "
                            + "Perhatikan kondisi sekitar dan jarak pandang"
                            + ",jika diperlukan nyalakan lampu kendaraan.";

            notificationText =
                    "Pencahayaan lingkungan rendah. Perhatikan kondisi sekitar dan jarak pandang";

        } else if (lux <= 150f) {

            newCategory = "Sedang";

            recommendation =
                    "Pencahayaan lingkungan terdeteksi cukup. "
                            + "Tetap perhatikan jarak pandang dan kondisi jalan.";

            notificationText =
                    "Pencahayaan lingkungan terdeteksi cukup. Tetap perhatikan kondisi jalan.";

        } else {

            newCategory = "Terang";

            recommendation =
                    "Lingkungan cukup terang. "
                            + "Waspadai silau atau pantulan cahaya "
                            + "yang dapat mengganggu pandangan.";

            notificationText =
                    "Lingkungan terang. Waspadai silau saat berkendara";
        }

        boolean categoryChanged =
                !newCategory.equals(lightCategory);

        lightCategory = newCategory;
        lightRecommendation = recommendation;

        lightText = String.format(
                Locale.US,
                "Intensitas cahaya: %.2f lux\nKondisi: %s",
                lux,
                lightCategory
        );

        // Perbarui notifikasi hanya ketika kategori berubah.
        if (categoryChanged && isMonitoring) {
            updateForegroundNotification(notificationText);
        }
    }



    @Override
    public void onSensorChanged(SensorEvent event) {

        if (!isMonitoring) return;

        int type = event.sensor.getType();

        if (type == Sensor.TYPE_ACCELEROMETER) {

            // SENSOR ACCELEROMETER: baca sumbu X/Y/Z, pisahkan gravitasi, kalibrasi noise, lalu klasifikasikan gerakan dan percepatan linear.
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            accelerometerText = String.format(
                    Locale.US,
                    "X: %.2f m/s²\nY: %.2f m/s²\nZ: %.2f m/s²",
                    x, y, z
            );

            if (!gravityInitialized) {
                gravity[0] = x;
                gravity[1] = y;
                gravity[2] = z;
                gravityInitialized = true;
            }

            gravity[0] = FILTER_ALPHA * gravity[0]
                    + (1 - FILTER_ALPHA) * x;

            gravity[1] = FILTER_ALPHA * gravity[1]
                    + (1 - FILTER_ALPHA) * y;

            gravity[2] = FILTER_ALPHA * gravity[2]
                    + (1 - FILTER_ALPHA) * z;

            float linearX = x - gravity[0];
            float linearY = y - gravity[1];
            float linearZ = z - gravity[2];

            float magnitude = (float) Math.sqrt(
                    linearX * linearX
                            + linearY * linearY
                            + linearZ * linearZ
            );
            currentLinearAcceleration = magnitude;

            long now = System.currentTimeMillis();

            if (isCalibrating) {

                if (hasPreviousMagnitude) {
                    calibrationNoiseTotal +=
                            Math.abs(magnitude - previousMagnitude);
                    calibrationSampleCount++;
                }

                previousMagnitude = magnitude;
                hasPreviousMagnitude = true;

                if (now - calibrationStartTime >= 3000L) {

                    float averageNoise = calibrationSampleCount > 0
                            ? calibrationNoiseTotal / calibrationSampleCount
                            : 0f;

                    noiseThreshold = Math.max(
                            0.8f,
                            averageNoise * 3f
                    );

                    isCalibrating = false;
                    drivingAnalysis = "Kalibrasi selesai. Monitoring siap.";
                }

            } else {

                float change = Math.abs(magnitude - previousMagnitude);

                String analysis;

                if (change < noiseThreshold) {
                    analysis = "Kondisi: Stabil";
                } else if (change < noiseThreshold * 3f) {
                    analysis = "Kondisi: Gerakan Sedang";
                } else {
                    analysis = "Kondisi: Gerakan Kuat";
                }

                drivingAnalysis = String.format(
                        Locale.US,
                        "Percepatan linear: %.2f m/s²\n"
                                + "Perubahan percepatan: %.2f m/s²\n"
                                + "Batas toleransi: %.2f m/s²\n\n%s",
                        magnitude,
                        change,
                        noiseThreshold,
                        analysis
                );
            }

            previousMagnitude = magnitude;
            hasPreviousMagnitude = true;

        } else if (type == Sensor.TYPE_GYROSCOPE) {

            // SENSOR GYROSCOPE: tampilkan laju rotasi perangkat pada sumbu X/Y/Z; bukan sumber skor Eco-Driving.
            gyroscopeText = String.format(
                    Locale.US,
                    "X: %.2f rad/s\nY: %.2f rad/s\nZ: %.2f rad/s",
                    event.values[0],
                    event.values[1],
                    event.values[2]
            );

        } else if (type == Sensor.TYPE_MAGNETIC_FIELD) {

            // SENSOR MAGNETOMETER: tampilkan medan magnet pada sumbu X/Y/Z; tidak digunakan sebagai posisi GPS.
            magnetometerText = String.format(
                    Locale.US,
                    "X: %.2f µT\nY: %.2f µT\nZ: %.2f µT",
                    event.values[0],
                    event.values[1],
                    event.values[2]
            );

        } else if (type == Sensor.TYPE_LIGHT) {

            // SENSOR LIGHT: baca intensitas lux, lalu teruskan ke pengelompokan kondisi cahaya.
            float lux = event.values[0];

            analyzeLightCondition(lux);
        }

        if (System.currentTimeMillis() - lastBroadcastTime >= 200L) {
            lastBroadcastTime = System.currentTimeMillis();
            sendMonitoringUpdate();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    // KIRIM DATA MONITORING: broadcast metrik GPS, hasil sensor, skor, dan saran ke layar Driving Monitor.
    private void sendMonitoringUpdate() {

        float averageSpeed = speedSampleCount > 0
                ? averageSpeedSum / speedSampleCount
                : 0f;

        long elapsedMillis = monitoringStartTime > 0L
                ? SystemClock.elapsedRealtime() - monitoringStartTime
                : 0L;

        totalDurationSeconds = elapsedMillis / 1000L;

        int ecoScore = calculateEcoScore();
        String ecoCategory = getEcoCategory(ecoScore);
        String ecoTip = getEcoTip();

        Intent update = new Intent(ACTION_UPDATE);
        update.setPackage(getPackageName());

        update.putExtra(EXTRA_RUNNING, isMonitoring);
        update.putExtra(EXTRA_SPEED, currentSpeed);
        update.putExtra(EXTRA_DISTANCE, totalDistanceMeters);
        update.putExtra(EXTRA_DURATION, totalDurationSeconds);
        update.putExtra(EXTRA_ELAPSED_MILLIS, elapsedMillis);
        update.putExtra(EXTRA_AVERAGE, averageSpeed);
        update.putExtra(EXTRA_MAXIMUM, maximumSpeed);

        update.putExtra(EXTRA_ACCELERATION_EVENTS, accelerationEvents);
        update.putExtra(EXTRA_DECELERATION_EVENTS, decelerationEvents);

        update.putExtra(EXTRA_ACCELEROMETER, accelerometerText);
        update.putExtra(EXTRA_GYROSCOPE, gyroscopeText);
        update.putExtra(EXTRA_MAGNETOMETER, magnetometerText);
        update.putExtra(EXTRA_LIGHT, lightText);
        update.putExtra(
                EXTRA_LIGHT_CATEGORY,
                lightCategory
        );

        update.putExtra(
                EXTRA_LIGHT_RECOMMENDATION,
                lightRecommendation
        );

        update.putExtra(EXTRA_ANALYSIS, drivingAnalysis);
        update.putExtra(EXTRA_SPEED_ANALYSIS, speedAnalysis);
        update.putExtra(EXTRA_BEHAVIOR, drivingBehavior);
        update.putExtra(
                EXTRA_LINEAR_ACCELERATION,
                currentLinearAcceleration
        );
        update.putExtra(EXTRA_ECO_SCORE, ecoScore);
        update.putExtra(EXTRA_ECO_CATEGORY, ecoCategory);
        update.putExtra(EXTRA_ECO_TIP, ecoTip);
        update.putExtra(
                EXTRA_SESSION_ID,
                sessionSaved ? savedSessionId : -1L
        );

        sendBroadcast(update);
    }

    private void stopMonitoring() {

        if (!isMonitoring) {
            stopSelf();
            return;
        }

        isMonitoring = false;

        sensorManager.unregisterListener(this);

        fusedLocationClient.removeLocationUpdates(locationCallback);

        totalDurationSeconds =
                (SystemClock.elapsedRealtime() - monitoringStartTime) / 1000L;

        saveMonitoringSession();

        sendMonitoringUpdate();

        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    // SIMPAN SESI MONITORING: persist ringkasan perjalanan dan skor ke SQLite, lalu simpan ID sesi untuk laporan AI.
    private void saveMonitoringSession() {

        if (sessionSaved || monitoringStartTime == 0L) {
            return;
        }

        float averageSpeed = speedSampleCount > 0
                ? averageSpeedSum / speedSampleCount
                : 0f;

        String createdAt = new SimpleDateFormat(
                "dd-MM-yyyy HH:mm",
                Locale.getDefault()
        ).format(new Date());

        int ecoScore = calculateEcoScore();
        String ecoCategory = getEcoCategory(ecoScore);
        String ecoTip = getEcoTip();

        long sessionId = historyDatabase.insertMonitoringSession(
                totalDurationSeconds,
                totalDistanceMeters,
                averageSpeed,
                maximumSpeed,
                accelerationEvents,
                decelerationEvents,
                ecoScore,
                ecoCategory,
                ecoTip,
                createdAt
        );

        if (sessionId != -1L) {
            sessionSaved = true;
            savedSessionId = sessionId;
        }
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Monitoring Perjalanan HEMATIN",
                    NotificationManager.IMPORTANCE_LOW
            );

            channel.setDescription(
                    "Notifikasi saat HEMATIN memantau perjalanan."
            );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification(String contentText) {

        Intent activityIntent =
                new Intent(this, DrivingMonitorActivity.class);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                activityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        Intent stopIntent = new Intent(
                this,
                DrivingMonitorService.class
        );

        stopIntent.setAction(ACTION_STOP);

        PendingIntent stopPendingIntent = PendingIntent.getService(
                this,
                1,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("HEMATIN sedang memantau perjalanan")
                .setContentText(contentText)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentIntent(pendingIntent)
                .addAction(
                        android.R.drawable.ic_media_pause,
                        "Hentikan Monitoring",
                        stopPendingIntent
                )
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {

        if (isMonitoring) {
            sensorManager.unregisterListener(this);

            fusedLocationClient.removeLocationUpdates(locationCallback);
        }

        if (historyDatabase != null) {
            historyDatabase.close();
        }

        super.onDestroy();
    }

private void updateForegroundNotification(String message) {

    if (!isMonitoring) return;

    NotificationManager manager =
            getSystemService(NotificationManager.class);

    if (manager != null) {
        manager.notify(
                NOTIFICATION_ID,
                buildNotification(message)
        );
    }
}
}
