package com.kel9.hematin.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.kel9.hematin.BuildConfig;

public class AppPreferences {

    private static final String PREF_NAME = "hematin_preferences";
    private static final String KEY_AUTO_LIGHT_THEME = "auto_light_theme";
    private static final String KEY_MANUAL_NIGHT_MODE = "manual_night_mode";
    private static final String KEY_GEMINI_API_KEY = "gemini_api_key";
    private static final String KEY_MAPS_API_KEY = "maps_api_key";
    private static final String KEY_LAST_DRIVING_SUMMARY = "last_driving_summary";
    private static final String KEY_LAST_ROUTE_SUMMARY = "last_route_summary";
    private static final String KEY_LAST_LUX = "last_lux";

    private final SharedPreferences prefs;

    public AppPreferences(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isAutoLightThemeEnabled() {
        return prefs.getBoolean(KEY_AUTO_LIGHT_THEME, false);
    }

    public void setAutoLightThemeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_LIGHT_THEME, enabled).apply();
    }

    public int getManualNightMode() {
        return prefs.getInt(KEY_MANUAL_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setManualNightMode(int mode) {
        prefs.edit().putInt(KEY_MANUAL_NIGHT_MODE, mode).apply();
    }

    public String getEffectiveGeminiApiKey() {
        String custom = prefs.getString(KEY_GEMINI_API_KEY, "");
        if (custom != null && !custom.trim().isEmpty()) {
            return custom.trim();
        }
        return BuildConfig.GEMINI_API_KEY != null ? BuildConfig.GEMINI_API_KEY.trim() : "";
    }

    public String getStoredGeminiApiKey() {
        return prefs.getString(KEY_GEMINI_API_KEY, "");
    }

    public void setGeminiApiKey(String key) {
        prefs.edit().putString(KEY_GEMINI_API_KEY, key != null ? key.trim() : "").apply();
    }

    public String getEffectiveMapsApiKey() {
        String custom = prefs.getString(KEY_MAPS_API_KEY, "");
        if (custom != null && !custom.trim().isEmpty()) {
            return custom.trim();
        }
        return BuildConfig.MAPS_API_KEY != null ? BuildConfig.MAPS_API_KEY.trim() : "";
    }

    public String getStoredMapsApiKey() {
        return prefs.getString(KEY_MAPS_API_KEY, "");
    }

    public void setMapsApiKey(String key) {
        prefs.edit().putString(KEY_MAPS_API_KEY, key != null ? key.trim() : "").apply();
    }

    public String getLastDrivingSummary() {
        return prefs.getString(KEY_LAST_DRIVING_SUMMARY, "Belum ada sesi pemantauan sensor aktif.");
    }

    public void setLastDrivingSummary(String summary) {
        prefs.edit().putString(KEY_LAST_DRIVING_SUMMARY, summary).apply();
    }

    public String getLastRouteSummary() {
        return prefs.getString(KEY_LAST_ROUTE_SUMMARY, "Belum ada rute aktif yang direncanakan.");
    }

    public void setLastRouteSummary(String summary) {
        prefs.edit().putString(KEY_LAST_ROUTE_SUMMARY, summary).apply();
    }

    public float getLastLux() {
        return prefs.getFloat(KEY_LAST_LUX, -1f);
    }

    public void setLastLux(float lux) {
        prefs.edit().putFloat(KEY_LAST_LUX, lux).apply();
    }
}
