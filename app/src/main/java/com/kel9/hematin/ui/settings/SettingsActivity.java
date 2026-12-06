package com.kel9.hematin.ui.settings;

import android.os.Bundle;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.kel9.hematin.R;
import com.kel9.hematin.data.AppPreferences;
import com.kel9.hematin.sensor.AmbientLightThemeManager;
import com.kel9.hematin.sensor.DrivingPatternAnalyzer;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private AmbientLightThemeManager lightThemeManager;
    private TextView tvLiveLux;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        AppPreferences prefs = new AppPreferences(this);
        tvLiveLux = findViewById(R.id.tv_settings_live_lux);
        MaterialSwitch swAutoLight = findViewById(R.id.sw_auto_light_theme);
        RadioGroup rgManualTheme = findViewById(R.id.rg_manual_theme);
        RadioButton rbSystem = findViewById(R.id.rb_theme_system);
        RadioButton rbLight = findViewById(R.id.rb_theme_light);
        RadioButton rbDark = findViewById(R.id.rb_theme_dark);

        TextInputEditText etGeminiKey = findViewById(R.id.et_settings_gemini_key);
        TextInputEditText etMapsKey = findViewById(R.id.et_settings_maps_key);

        swAutoLight.setChecked(prefs.isAutoLightThemeEnabled());
        int manualMode = prefs.getManualNightMode();
        if (manualMode == AppCompatDelegate.MODE_NIGHT_NO) {
            rbLight.setChecked(true);
        } else if (manualMode == AppCompatDelegate.MODE_NIGHT_YES) {
            rbDark.setChecked(true);
        } else {
            rbSystem.setChecked(true);
        }

        etGeminiKey.setText(prefs.getStoredGeminiApiKey());
        etMapsKey.setText(prefs.getStoredMapsApiKey());

        swAutoLight.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setAutoLightThemeEnabled(isChecked);
            if (!isChecked) {
                AppCompatDelegate.setDefaultNightMode(prefs.getManualNightMode());
            }
        });

        rgManualTheme.setOnCheckedChangeListener((group, checkedId) -> {
            int mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            if (checkedId == R.id.rb_theme_light) {
                mode = AppCompatDelegate.MODE_NIGHT_NO;
            } else if (checkedId == R.id.rb_theme_dark) {
                mode = AppCompatDelegate.MODE_NIGHT_YES;
            }
            prefs.setManualNightMode(mode);
            if (!prefs.isAutoLightThemeEnabled()) {
                AppCompatDelegate.setDefaultNightMode(mode);
            }
        });

        findViewById(R.id.btn_save_api_keys).setOnClickListener(v -> {
            prefs.setGeminiApiKey(etGeminiKey.getText() != null ? etGeminiKey.getText().toString() : "");
            prefs.setMapsApiKey(etMapsKey.getText() != null ? etMapsKey.getText().toString() : "");
            Toast.makeText(this, "Konfigurasi kunci API berhasil disimpan.", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_settings_back).setOnClickListener(v -> finish());

        lightThemeManager = new AmbientLightThemeManager(this);
        lightThemeManager.setLuxListener((lux, available) -> {
            if (!available) {
                tvLiveLux.setText("Sensor Cahaya tidak tersedia di perangkat ini (gunakan pilihan tema manual).");
            } else {
                tvLiveLux.setText(String.format(Locale.forLanguageTag("id-ID"),
                        "Intensitas cahaya saat ini: %.1f lux • %s",
                        lux, DrivingPatternAnalyzer.describeLightCondition(lux)));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lightThemeManager != null) {
            lightThemeManager.register();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (lightThemeManager != null) {
            lightThemeManager.unregister();
        }
    }
}
