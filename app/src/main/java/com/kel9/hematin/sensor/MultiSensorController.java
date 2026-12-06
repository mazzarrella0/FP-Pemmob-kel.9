package com.kel9.hematin.sensor;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class MultiSensorController implements SensorEventListener {

    public interface Listener {
        void onSensorSnapshotUpdated(DrivingSensorSnapshot snapshot);
    }

    private final Context context;
    private final SensorManager sensorManager;
    private final FusedLocationProviderClient fusedLocationClient;

    private final Sensor accelerometer;
    private final Sensor gyroscope;
    private final Sensor magnetometer;
    private final Sensor lightSensor;

    private final float[] gravity = new float[]{0f, 0f, 9.81f};
    private final float[] rawAccel = new float[3];
    private final float[] rawMagnetic = new float[3];
    private boolean hasAccelReading = false;
    private boolean hasMagReading = false;

    private final DrivingSensorSnapshot snapshot = new DrivingSensorSnapshot();
    private Location lastLocation;
    private boolean running = false;
    private boolean simulating = false;
    private int simTick = 0;

    private long lastEventCooldownMs = 0L;
    private Listener listener;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final LocationCallback locationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(@NonNull LocationResult result) {
            Location loc = result.getLastLocation();
            if (loc != null && !simulating) {
                onNewGpsLocation(loc);
            }
        }
    };

    private final Runnable simulationRunnable = new Runnable() {
        @Override
        public void run() {
            if (!running || !simulating) {
                return;
            }
            simTick++;
            double angle = simTick * 0.18;
            snapshot.hasGpsSignal = true;
            snapshot.latitude = -7.2819 + (simTick * 0.00014);
            snapshot.longitude = 112.7953 + (Math.sin(angle) * 0.00009);
            snapshot.gpsAccuracyMeters = 4.5f;

            // Variasi kecepatan dan manuver berkendara realistis
            float baseSpeed = 42f + (float) (Math.sin(angle) * 14f);
            float accelWave = (float) Math.cos(angle * 1.4) * 2.1f;
            float gyroWave = (float) Math.sin(angle * 0.9) * 0.7f;

            if (simTick % 14 == 0) {
                accelWave = 3.8f; // Simulasi akselerasi mendadak
            } else if (simTick % 21 == 0) {
                accelWave = -3.9f; // Simulasi pengereman mendadak
            } else if (simTick % 17 == 0) {
                gyroWave = 1.65f; // Simulasi belokan tajam
            }

            snapshot.speedKmh = Math.max(0f, baseSpeed);
            snapshot.distanceKm += (snapshot.speedKmh / 3600.0); // per 1 detik

            snapshot.linearAccelX = (float) (Math.sin(angle) * 0.5);
            snapshot.linearAccelY = accelWave;
            snapshot.linearAccelZ = 0.15f;
            snapshot.linearAccelMagnitude = (float) Math.sqrt(
                    snapshot.linearAccelX * snapshot.linearAccelX
                            + snapshot.linearAccelY * snapshot.linearAccelY
                            + snapshot.linearAccelZ * snapshot.linearAccelZ
            );
            snapshot.signedAccelDelta = accelWave;

            snapshot.gyroX = 0.08f;
            snapshot.gyroY = 0.12f;
            snapshot.gyroZ = gyroWave;
            snapshot.gyroMagnitude = (float) Math.sqrt(
                    snapshot.gyroX * snapshot.gyroX
                            + snapshot.gyroY * snapshot.gyroY
                            + snapshot.gyroZ * snapshot.gyroZ
            );

            snapshot.azimuthDegrees = (float) ((45.0 + simTick * 4.5) % 360.0);
            snapshot.cardinalDirection = DrivingPatternAnalyzer.azimuthToCardinalDirection(snapshot.azimuthDegrees);

            if (!snapshot.hasLightSensor || snapshot.ambientLux < 0) {
                snapshot.ambientLux = (simTick % 30 < 20) ? 280f : 22f;
                snapshot.lightStatusText = DrivingPatternAnalyzer.describeLightCondition(snapshot.ambientLux);
            }

            evaluateAndDispatch();
            mainHandler.postDelayed(this, 1000L);
        }
    };

    public MultiSensorController(Context context) {
        this.context = context.getApplicationContext();
        this.sensorManager = (SensorManager) this.context.getSystemService(Context.SENSOR_SERVICE);
        this.fusedLocationClient = LocationServices.getFusedLocationProviderClient(this.context);

        this.accelerometer = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) : null;
        this.gyroscope = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) : null;
        this.magnetometer = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) : null;
        this.lightSensor = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) : null;

        snapshot.hasAccelerometer = accelerometer != null;
        snapshot.hasGyroscope = gyroscope != null;
        snapshot.hasMagnetometer = magnetometer != null;
        snapshot.hasLightSensor = lightSensor != null;
        if (!snapshot.hasLightSensor) {
            snapshot.lightStatusText = "Sensor cahaya tidak tersedia di perangkat ini";
        }
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public DrivingSensorSnapshot getSnapshot() {
        return snapshot;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isSimulating() {
        return simulating;
    }

    public void startMonitoring(boolean enableSimulation) {
        if (running) {
            stopMonitoring();
        }
        running = true;
        simulating = enableSimulation;
        snapshot.simulationActive = enableSimulation;
        snapshot.gpsPermissionGranted = hasLocationPermission();

        if (sensorManager != null) {
            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
            }
            if (gyroscope != null) {
                sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_UI);
            }
            if (magnetometer != null) {
                sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
            }
            if (lightSensor != null) {
                sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_UI);
            }
        }

        if (snapshot.gpsPermissionGranted && !simulating) {
            requestGpsUpdates();
        }

        if (simulating) {
            simTick = 0;
            mainHandler.post(simulationRunnable);
        } else {
            notifyListener();
        }
    }

    public void stopMonitoring() {
        running = false;
        simulating = false;
        snapshot.simulationActive = false;
        mainHandler.removeCallbacks(simulationRunnable);
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        fusedLocationClient.removeLocationUpdates(locationCallback);
        notifyListener();
    }

    public void resetSessionCounters() {
        lastLocation = null;
        snapshot.distanceKm = 0.0;
        snapshot.speedKmh = 0f;
        snapshot.suddenAccelCount = 0;
        snapshot.harshBrakeCount = 0;
        snapshot.sharpTurnCount = 0;
        snapshot.drivingScore = 100;
        snapshot.currentPattern = DrivingPatternAnalyzer.PATTERN_STABLE;
        notifyListener();
    }

    public boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void requestGpsUpdates() {
        if (!hasLocationPermission()) {
            return;
        }
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1500L)
                .setMinUpdateIntervalMillis(1000L)
                .build();
        fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
        fusedLocationClient.getLastLocation().addOnSuccessListener(loc -> {
            if (loc != null && !simulating && lastLocation == null) {
                onNewGpsLocation(loc);
            }
        });
    }

    private void onNewGpsLocation(Location loc) {
        snapshot.hasGpsSignal = true;
        snapshot.latitude = loc.getLatitude();
        snapshot.longitude = loc.getLongitude();
        snapshot.gpsAccuracyMeters = loc.hasAccuracy() ? loc.getAccuracy() : 0f;
        if (loc.hasSpeed()) {
            snapshot.speedKmh = Math.max(0f, loc.getSpeed() * 3.6f);
        }
        if (lastLocation != null) {
            float deltaMeters = lastLocation.distanceTo(loc);
            if (deltaMeters >= 2.0f && deltaMeters < 500.0f) {
                snapshot.distanceKm += (deltaMeters / 1000.0);
            }
        }
        lastLocation = loc;
        notifyListener();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!running) {
            return;
        }
        int type = event.sensor.getType();
        if (type == Sensor.TYPE_ACCELEROMETER && !simulating) {
            final float alpha = 0.8f;
            gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0];
            gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1];
            gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2];

            snapshot.linearAccelX = event.values[0] - gravity[0];
            snapshot.linearAccelY = event.values[1] - gravity[1];
            snapshot.linearAccelZ = event.values[2] - gravity[2];
            snapshot.linearAccelMagnitude = (float) Math.sqrt(
                    snapshot.linearAccelX * snapshot.linearAccelX
                            + snapshot.linearAccelY * snapshot.linearAccelY
                            + snapshot.linearAccelZ * snapshot.linearAccelZ
            );
            snapshot.signedAccelDelta = snapshot.linearAccelY + snapshot.linearAccelZ * 0.5f;

            System.arraycopy(event.values, 0, rawAccel, 0, 3);
            hasAccelReading = true;
            updateCompassOrientation();
            evaluateAndDispatch();
        } else if (type == Sensor.TYPE_GYROSCOPE && !simulating) {
            snapshot.gyroX = event.values[0];
            snapshot.gyroY = event.values[1];
            snapshot.gyroZ = event.values[2];
            snapshot.gyroMagnitude = (float) Math.sqrt(
                    snapshot.gyroX * snapshot.gyroX
                            + snapshot.gyroY * snapshot.gyroY
                            + snapshot.gyroZ * snapshot.gyroZ
            );
            evaluateAndDispatch();
        } else if (type == Sensor.TYPE_MAGNETIC_FIELD && !simulating) {
            System.arraycopy(event.values, 0, rawMagnetic, 0, 3);
            hasMagReading = true;
            updateCompassOrientation();
            notifyListener();
        } else if (type == Sensor.TYPE_LIGHT) {
            snapshot.ambientLux = event.values[0];
            snapshot.lightStatusText = DrivingPatternAnalyzer.describeLightCondition(snapshot.ambientLux);
            notifyListener();
        }
    }

    private void updateCompassOrientation() {
        if (!hasAccelReading || !hasMagReading) {
            return;
        }
        float[] rotationMatrix = new float[9];
        float[] orientation = new float[3];
        if (SensorManager.getRotationMatrix(rotationMatrix, null, rawAccel, rawMagnetic)) {
            SensorManager.getOrientation(rotationMatrix, orientation);
            float azimuthRad = orientation[0];
            float deg = (float) Math.toDegrees(azimuthRad);
            snapshot.azimuthDegrees = ((deg % 360f) + 360f) % 360f;
            snapshot.cardinalDirection = DrivingPatternAnalyzer.azimuthToCardinalDirection(snapshot.azimuthDegrees);
        }
    }

    private void evaluateAndDispatch() {
        String pattern = DrivingPatternAnalyzer.evaluateDrivingPattern(
                snapshot.signedAccelDelta,
                snapshot.linearAccelMagnitude,
                snapshot.gyroMagnitude
        );
        snapshot.currentPattern = pattern;

        long now = System.currentTimeMillis();
        if (now - lastEventCooldownMs > 1800L) {
            if (DrivingPatternAnalyzer.PATTERN_SUDDEN_ACCEL.equals(pattern)) {
                snapshot.suddenAccelCount++;
                lastEventCooldownMs = now;
            } else if (DrivingPatternAnalyzer.PATTERN_HARSH_BRAKE.equals(pattern)) {
                snapshot.harshBrakeCount++;
                lastEventCooldownMs = now;
            } else if (DrivingPatternAnalyzer.PATTERN_DIRECTION_CHANGE.equals(pattern)) {
                snapshot.sharpTurnCount++;
                lastEventCooldownMs = now;
            }
        }

        snapshot.drivingScore = DrivingPatternAnalyzer.computeDrivingScore(
                snapshot.suddenAccelCount,
                snapshot.harshBrakeCount,
                snapshot.sharpTurnCount
        );
        notifyListener();
    }

    private void notifyListener() {
        if (listener != null) {
            listener.onSensorSnapshotUpdated(snapshot);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }
}
