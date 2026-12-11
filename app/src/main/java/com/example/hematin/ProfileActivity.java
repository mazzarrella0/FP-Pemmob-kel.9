package com.example.hematin;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.NumberFormat;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    private EditText etProfileName, etProfileEmail;
    private EditText etVehicleName, etFuelEfficiency, etFuelPrice;

    private Spinner spVehicleType, spFuelType;

    private TextView txtProfileName, txtProfileEmail;
    private TextView txtDisplayName, txtDisplayEmail;
    private TextView txtDisplayVehicleType, txtDisplayVehicleName;
    private TextView txtDisplayEfficiency, txtDisplayFuelType;
    private TextView txtDisplayFuelPrice;

    private LinearLayout layoutProfileDisplay, layoutProfileEdit;

    private SharedPreferences preferences;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        preferences = getSharedPreferences(
                "HEMATIN_PROFILE",
                MODE_PRIVATE
        );

        initializeViews();
        setupSpinners();
        loadProfile();
        setupListeners();
        setupBottomNavigation();

        showDisplayMode();
    }

    private void initializeViews() {

        etProfileName = findViewById(R.id.etProfileName);
        etProfileEmail = findViewById(R.id.etProfileEmail);

        etVehicleName = findViewById(R.id.etVehicleName);
        etFuelEfficiency = findViewById(R.id.etFuelEfficiency);
        etFuelPrice = findViewById(R.id.etFuelPrice);

        spVehicleType = findViewById(R.id.spVehicleType);
        spFuelType = findViewById(R.id.spFuelType);

        txtProfileName = findViewById(R.id.txtProfileName);
        txtProfileEmail = findViewById(R.id.txtProfileEmail);

        txtDisplayName = findViewById(R.id.txtDisplayName);
        txtDisplayEmail = findViewById(R.id.txtDisplayEmail);

        txtDisplayVehicleType = findViewById(R.id.txtDisplayVehicleType);
        txtDisplayVehicleName = findViewById(R.id.txtDisplayVehicleName);
        txtDisplayEfficiency = findViewById(R.id.txtDisplayEfficiency);
        txtDisplayFuelType = findViewById(R.id.txtDisplayFuelType);
        txtDisplayFuelPrice = findViewById(R.id.txtDisplayFuelPrice);

        layoutProfileDisplay = findViewById(R.id.layoutProfileDisplay);
        layoutProfileEdit = findViewById(R.id.layoutProfileEdit);
    }

    private void setupSpinners() {

        String[] vehicleTypes = {
                "Motor",
                "Mobil"
        };

        String[] fuelTypes = {
                "Pertalite",
                "Pertamax",
                "Pertamax Turbo",
                "Solar",
                "Dexlite",
                "Pertamina Dex"
        };

        ArrayAdapter<String> vehicleAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                vehicleTypes
        );

        vehicleAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spVehicleType.setAdapter(vehicleAdapter);

        ArrayAdapter<String> fuelAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                fuelTypes
        );

        fuelAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spFuelType.setAdapter(fuelAdapter);
    }

    private void loadProfile() {

        String name = preferences.getString("name", "");
        String email = preferences.getString("email", "");

        String vehicleType = preferences.getString("vehicleType", "Motor");
        String vehicleName = preferences.getString("vehicleName", "");

        String efficiency = preferences.getString("efficiency", "");
        String fuelType = preferences.getString("fuelType", "Pertalite");
        String fuelPrice = preferences.getString("fuelPrice", "");

        etProfileName.setText(name);
        etProfileEmail.setText(email);

        etVehicleName.setText(vehicleName);
        etFuelEfficiency.setText(efficiency);
        etFuelPrice.setText(fuelPrice);

        setSpinnerSelection(spVehicleType, vehicleType);
        setSpinnerSelection(spFuelType, fuelType);

        updateDisplay();
    }

    private void setSpinnerSelection(Spinner spinner, String value) {

        ArrayAdapter adapter = (ArrayAdapter) spinner.getAdapter();

        int position = adapter.getPosition(value);

        if (position >= 0) {
            spinner.setSelection(position);
        }
    }

    private void setupListeners() {

        TextView btnBack = findViewById(R.id.btnBack);
        Button btnEditProfile = findViewById(R.id.btnEditProfile);
        Button btnSaveProfile = findViewById(R.id.btnSaveProfile);
        Button btnCancelEdit = findViewById(R.id.btnCancelEdit);

        btnBack.setOnClickListener(v -> finish());

        btnEditProfile.setOnClickListener(v -> {
            loadProfile();
            showEditMode();
        });

        btnSaveProfile.setOnClickListener(v -> saveProfile());

        btnCancelEdit.setOnClickListener(v -> {
            loadProfile();
            showDisplayMode();
        });
    }

    private void showDisplayMode() {

        layoutProfileDisplay.setVisibility(LinearLayout.VISIBLE);
        layoutProfileEdit.setVisibility(LinearLayout.GONE);
    }

    private void showEditMode() {

        layoutProfileDisplay.setVisibility(LinearLayout.GONE);
        layoutProfileEdit.setVisibility(LinearLayout.VISIBLE);
    }

    // PROFIL KENDARAAN: validasi data pengguna/kendaraan -> simpan preferensi ke SharedPreferences -> perbarui tampilan.
    private void saveProfile() {

        String name = etProfileName.getText().toString().trim();
        String email = etProfileEmail.getText().toString().trim();

        String vehicleName = etVehicleName.getText().toString().trim();
        String efficiency = etFuelEfficiency.getText().toString().trim();
        String fuelPrice = etFuelPrice.getText().toString().trim();

        if (name.isEmpty()) {
            name = "Pengguna HEMATIN";
        }

        if (!email.isEmpty() &&
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            etProfileEmail.setError("Format email tidak valid");
            etProfileEmail.requestFocus();
            return;
        }

        if (!efficiency.isEmpty()) {
            try {
                float value = Float.parseFloat(efficiency);

                if (value <= 0) {
                    etFuelEfficiency.setError(
                            "Konsumsi BBM harus lebih dari 0"
                    );
                    etFuelEfficiency.requestFocus();
                    return;
                }

            } catch (NumberFormatException e) {
                etFuelEfficiency.setError("Masukkan angka yang valid");
                etFuelEfficiency.requestFocus();
                return;
            }
        }

        if (!fuelPrice.isEmpty()) {
            try {
                long value = Long.parseLong(fuelPrice);

                if (value <= 0) {
                    etFuelPrice.setError(
                            "Harga BBM harus lebih dari 0"
                    );
                    etFuelPrice.requestFocus();
                    return;
                }

            } catch (NumberFormatException e) {
                etFuelPrice.setError("Masukkan angka yang valid");
                etFuelPrice.requestFocus();
                return;
            }
        }

        SharedPreferences.Editor editor = preferences.edit();

        editor.putString("name", name);
        editor.putString("email", email);

        editor.putString(
                "vehicleType",
                spVehicleType.getSelectedItem().toString()
        );

        editor.putString("vehicleName", vehicleName);
        editor.putString("efficiency", efficiency);

        editor.putString(
                "fuelType",
                spFuelType.getSelectedItem().toString()
        );

        editor.putString("fuelPrice", fuelPrice);

        editor.apply();

        updateDisplay();
        showDisplayMode();

        Toast.makeText(
                this,
                "Profil berhasil diperbarui",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void updateDisplay() {

        String name = preferences.getString("name", "");
        String email = preferences.getString("email", "");

        String vehicleType = preferences.getString("vehicleType", "");
        String vehicleName = preferences.getString("vehicleName", "");

        String efficiency = preferences.getString("efficiency", "");
        String fuelType = preferences.getString("fuelType", "");
        String fuelPrice = preferences.getString("fuelPrice", "");

        txtProfileName.setText(
                name.isEmpty() ? "Pengguna HEMATIN" : name
        );

        txtProfileEmail.setText(
                email.isEmpty() ? "Belum ada email" : email
        );

        txtDisplayName.setText(
                name.isEmpty() ? "Belum diatur" : name
        );

        txtDisplayEmail.setText(
                email.isEmpty() ? "Belum diatur" : email
        );

        txtDisplayVehicleType.setText(
                vehicleType.isEmpty() ? "Belum diatur" : vehicleType
        );

        txtDisplayVehicleName.setText(
                vehicleName.isEmpty() ? "Belum diatur" : vehicleName
        );

        txtDisplayEfficiency.setText(
                efficiency.isEmpty() ? "Belum diatur" : efficiency + " km/liter"
        );

        txtDisplayFuelType.setText(
                fuelType.isEmpty() ? "Belum diatur" : fuelType
        );

        if (fuelPrice.isEmpty()) {

            txtDisplayFuelPrice.setText("Belum diatur");

        } else {

            try {
                long price = Long.parseLong(fuelPrice);

                NumberFormat format = NumberFormat.getNumberInstance(
                        new Locale("in", "ID")
                );

                txtDisplayFuelPrice.setText(
                        "Rp" + format.format(price) + "/liter"
                );

            } catch (NumberFormatException e) {
                txtDisplayFuelPrice.setText(
                        "Rp" + fuelPrice + "/liter"
                );
            }
        }
    }

    private void setupBottomNavigation() {

        TextView navHome = findViewById(R.id.navHome);
        TextView navTrip = findViewById(R.id.navTrip);
        TextView navMonitor = findViewById(R.id.navMonitor);
        TextView navProfile = findViewById(R.id.navProfile);

        navHome.setOnClickListener(v -> {
            navigateTo(MainActivity.class);
        });

        navTrip.setOnClickListener(v -> {
            navigateTo(TripPlannerActivity.class);
        });

        navMonitor.setOnClickListener(v -> {
            navigateTo(DrivingMonitorActivity.class);
        });

        navProfile.setOnClickListener(v -> {
            // Sudah berada di halaman Profil
        });
    }

    private void navigateTo(Class<?> destination) {

        Intent intent = new Intent(this, destination);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        startActivity(intent);
        finish();
    }
}
