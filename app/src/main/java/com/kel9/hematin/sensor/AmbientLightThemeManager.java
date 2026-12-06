package com.kel9.hematin.sensor;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import androidx.appcompat.app.AppCompatDelegate;

import com.kel9.hematin.data.AppPreferences;

/**
 * Mengelola pembacaan Light Sensor secara global untuk adaptasi tampilan terang/gelap otomatis
 * dengan hysteresis agar layar tidak berkedip ketika intensitas cahaya berada di batas ambang.
 */
public class AmbientLightThemeManager implements SensorEventListener {

    public interface LuxListener {
        void onLuxUpdated(float lux, boolean sensorAvailable);
    }

    private final SensorManager sensorManager;
    private final Sensor lightSensor;
    private final AppPreferences prefs;
    private LuxListener luxListener;
    private long lastThemeSwitchMs = 0L;

    public AmbientLightThemeManager(Context context) {
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.lightSensor = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) : null;
        this.prefs = new AppPreferences(context);
    }

    public boolean isLightSensorAvailable() {
        return lightSensor != null;
    }

    public void setLuxListener(LuxListener listener) {
        this.luxListener = listener;
    }

    public void register() {
        if (sensorManager != null && lightSensor != null) {
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
        } else if (luxListener != null) {
            luxListener.onLuxUpdated(-1f, false);
        }
    }

    public void unregister() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_LIGHT) {
            return;
        }
        float lux = event.values[0];
        prefs.setLastLux(lux);
        if (luxListener != null) {
            luxListener.onLuxUpdated(lux, true);
        }

        if (!prefs.isAutoLightThemeEnabled()) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastThemeSwitchMs < 3500L) {
            return;
        }

        int currentMode = AppCompatDelegate.getDefaultNightMode();
        if (lux < DrivingPatternAnalyzer.DARK_LUX_THRESHOLD && currentMode != AppCompatDelegate.MODE_NIGHT_YES) {
            lastThemeSwitchMs = now;
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if (lux > DrivingPatternAnalyzer.BRIGHT_LUX_THRESHOLD && currentMode != AppCompatDelegate.MODE_NIGHT_NO) {
            lastThemeSwitchMs = now;
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }
}
