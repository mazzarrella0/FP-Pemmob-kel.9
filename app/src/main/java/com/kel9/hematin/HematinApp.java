package com.kel9.hematin;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.kel9.hematin.data.AppPreferences;
import com.kel9.hematin.data.HematinDatabase;

import org.osmdroid.config.Configuration;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HematinApp extends Application {

    public static final ExecutorService IO_EXECUTOR = Executors.newFixedThreadPool(4);

    @Override
    public void onCreate() {
        super.onCreate();

        // Configure OSMDroid tile cache & user agent
        Configuration.getInstance().setUserAgentValue(getPackageName() + "/1.0");
        File osmBase = new File(getCacheDir(), "osmdroid");
        File osmTiles = new File(osmBase, "tiles");
        Configuration.getInstance().setOsmdroidBasePath(osmBase);
        Configuration.getInstance().setOsmdroidTileCache(osmTiles);

        // Apply saved theme mode when manual mode is selected
        AppPreferences prefs = new AppPreferences(this);
        if (!prefs.isAutoLightThemeEnabled()) {
            AppCompatDelegate.setDefaultNightMode(prefs.getManualNightMode());
        }

        // Warm up Room database & default vehicle seed
        IO_EXECUTOR.execute(() -> HematinDatabase.getInstance(this).vehicleProfileDao().getActiveProfileSync());
    }
}
