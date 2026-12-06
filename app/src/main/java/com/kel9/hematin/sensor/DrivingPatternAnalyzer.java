package com.kel9.hematin.sensor;

public final class DrivingPatternAnalyzer {

    // Ambang batas indikator gerakan perangkat (m/s^2 dan rad/s)
    public static final float SUDDEN_ACCEL_THRESHOLD_MS2 = 3.2f;
    public static final float HARSH_BRAKE_THRESHOLD_MS2 = 3.4f;
    public static final float SHARP_ROTATION_THRESHOLD_RADS = 1.4f;

    public static final float DARK_LUX_THRESHOLD = 35.0f;
    public static final float BRIGHT_LUX_THRESHOLD = 95.0f;

    public static final String PATTERN_STABLE = "Perjalanan relatif stabil";
    public static final String PATTERN_SUDDEN_ACCEL = "Akselerasi mendadak terdeteksi";
    public static final String PATTERN_HARSH_BRAKE = "Perlambatan mendadak terdeteksi";
    public static final String PATTERN_DIRECTION_CHANGE = "Perubahan arah terdeteksi";

    private DrivingPatternAnalyzer() {
    }

    public static String evaluateDrivingPattern(float signedLongitudinalDelta,
                                                float linearMagnitude,
                                                float gyroMagnitude) {
        if (signedLongitudinalDelta >= SUDDEN_ACCEL_THRESHOLD_MS2 || linearMagnitude >= 5.0f) {
            return PATTERN_SUDDEN_ACCEL;
        }
        if (signedLongitudinalDelta <= -HARSH_BRAKE_THRESHOLD_MS2) {
            return PATTERN_HARSH_BRAKE;
        }
        if (gyroMagnitude >= SHARP_ROTATION_THRESHOLD_RADS) {
            return PATTERN_DIRECTION_CHANGE;
        }
        return PATTERN_STABLE;
    }

    public static int computeDrivingScore(int suddenAccelCount, int harshBrakeCount, int sharpTurnCount) {
        int penalty = (suddenAccelCount * 5) + (harshBrakeCount * 6) + (sharpTurnCount * 3);
        return Math.max(25, Math.min(100, 100 - penalty));
    }

    public static String azimuthToCardinalDirection(float azimuthDeg) {
        float normalized = ((azimuthDeg % 360f) + 360f) % 360f;
        if (normalized >= 337.5f || normalized < 22.5f) {
            return "Utara (U)";
        } else if (normalized < 67.5f) {
            return "Timur Laut (TL)";
        } else if (normalized < 112.5f) {
            return "Timur (T)";
        } else if (normalized < 157.5f) {
            return "Tenggara (TG)";
        } else if (normalized < 202.5f) {
            return "Selatan (S)";
        } else if (normalized < 247.5f) {
            return "Barat Daya (BD)";
        } else if (normalized < 292.5f) {
            return "Barat (B)";
        } else {
            return "Barat Laut (BL)";
        }
    }

    public static String describeLightCondition(float lux) {
        if (lux < 0) {
            return "Sensor cahaya tidak tersedia";
        } else if (lux < DARK_LUX_THRESHOLD) {
            return "Redup / Malam (Rekomendasi: Mode Gelap)";
        } else if (lux < BRIGHT_LUX_THRESHOLD) {
            return "Dalam Ruangan / Teduh (Nyaman)";
        } else if (lux < 1000f) {
            return "Terang (Rekomendasi: Mode Terang)";
        } else {
            return "Cahaya Luar Ruangan Kuat (Mode Terang Kontras Tinggi)";
        }
    }
}
