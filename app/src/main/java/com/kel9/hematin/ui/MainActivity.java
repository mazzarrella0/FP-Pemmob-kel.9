package com.kel9.hematin.ui;

import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.kel9.hematin.R;
import com.kel9.hematin.sensor.AmbientLightThemeManager;
import com.kel9.hematin.ui.ai.AiAssistantFragment;
import com.kel9.hematin.ui.home.HomeFragment;
import com.kel9.hematin.ui.monitor.MonitorFragment;
import com.kel9.hematin.ui.profile.ProfileFragment;
import com.kel9.hematin.ui.trip.TripFragment;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_TARGET_TAB = "extra_target_tab";

    private BottomNavigationView bottomNav;
    private AmbientLightThemeManager lightThemeManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        lightThemeManager = new AmbientLightThemeManager(this);
        bottomNav = findViewById(R.id.bottom_navigation);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment fragment;
            if (id == R.id.nav_trip) {
                fragment = new TripFragment();
            } else if (id == R.id.nav_monitor) {
                fragment = new MonitorFragment();
            } else if (id == R.id.nav_ai) {
                fragment = new AiAssistantFragment();
            } else if (id == R.id.nav_profile) {
                fragment = new ProfileFragment();
            } else {
                fragment = new HomeFragment();
            }
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            int initialTab = getIntent().getIntExtra(EXTRA_TARGET_TAB, R.id.nav_home);
            bottomNav.setSelectedItemId(initialTab);
        }
    }

    public void navigateToTab(@IdRes int menuItemId) {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(menuItemId);
        }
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
