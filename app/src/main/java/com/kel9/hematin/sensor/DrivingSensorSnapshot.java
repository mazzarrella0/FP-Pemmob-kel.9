package com.kel9.hematin.sensor;

public class DrivingSensorSnapshot {

    // Availability
    public boolean gpsPermissionGranted;
    public boolean hasGpsSignal;
    public boolean hasAccelerometer;
    public boolean hasGyroscope;
    public boolean hasMagnetometer;
    public boolean hasLightSensor;
    public boolean simulationActive;

    // 1. GPS
    public double latitude;
    public double longitude;
    public float speedKmh;
    public double distanceKm;
    public float gpsAccuracyMeters;

    // 2. Accelerometer (linear filtered m/s^2)
    public float linearAccelX;
    public float linearAccelY;
    public float linearAccelZ;
    public float linearAccelMagnitude;
    public float signedAccelDelta;

    // 3. Gyroscope (rad/s)
    public float gyroX;
    public float gyroY;
    public float gyroZ;
    public float gyroMagnitude;

    // 4. Magnetometer / Compass
    public float azimuthDegrees;
    public String cardinalDirection = "Utara (U)";

    // 5. Light Sensor
    public float ambientLux = -1f;
    public String lightStatusText = "Menunggu pembacaan...";

    // Aggregated Driving Indicators
    public String currentPattern = DrivingPatternAnalyzer.PATTERN_STABLE;
    public int drivingScore = 100;
    public int suddenAccelCount;
    public int harshBrakeCount;
    public int sharpTurnCount;
}
