package com.example.hematin;

import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;

public class MainActivity extends AppCompatActivity {

    private TextView btnTripPlanner;
    private TextView btnFuelCalculator;
    private TextView btnMonitor;
    private TextView btnAI;
    private TextView btnSPBU;
    private TextView btnHistory;

    private TextView navHome;
    private TextView navTrip;
    private TextView navAI;
    private TextView navMonitor;
    private TextView navProfile;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Initialize Firebase
        FirebaseApp.initializeApp(this);

// Configure App Check for debug builds
        if (BuildConfig.DEBUG) {
            FirebaseAppCheck firebaseAppCheck =
                    FirebaseAppCheck.getInstance();

            firebaseAppCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
            );
        }
        setContentView(R.layout.activity_main);

        initializeViews();
        setupClickListeners();
    }

    private void initializeViews() {

        btnTripPlanner = findViewById(R.id.btnTripPlanner);
        btnFuelCalculator = findViewById(R.id.btnFuelCalculator);
        btnMonitor = findViewById(R.id.btnMonitor);
        btnAI = findViewById(R.id.btnAI);
        btnSPBU = findViewById(R.id.btnSPBU);
        btnHistory = findViewById(R.id.btnHistory);

        navHome = findViewById(R.id.navHome);
        navTrip = findViewById(R.id.navTrip);
        navAI = findViewById(R.id.navAI);
        navMonitor = findViewById(R.id.navMonitor);
        navProfile = findViewById(R.id.navProfile);
    }

    private void setupClickListeners() {

        btnTripPlanner.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    TripPlannerActivity.class
            );
            startActivity(intent);
        });

        btnFuelCalculator.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this,
                    FuelCalculatorActivity.class);
            startActivity(intent);
        });

        btnMonitor.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, DrivingMonitorActivity.class);
            startActivity(intent);
        });

        btnAI.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    AiAssistantActivity.class
            );
            startActivity(intent);
        });

        btnSPBU.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    SpbuActivity.class
            );

            startActivity(intent);
        });

        btnHistory.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    TripHistoryActivity.class
            );
            startActivity(intent);
        });

        navHome.setOnClickListener(v -> {
            // Tetap di halaman Home
        });

        navTrip.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    TripPlannerActivity.class
            ));
        });

        navAI.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    AiAssistantActivity.class
            );
            startActivity(intent);
        });

        navMonitor.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    DrivingMonitorActivity.class
            ));
        });

        navProfile.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    ProfileActivity.class
            ));
        });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
