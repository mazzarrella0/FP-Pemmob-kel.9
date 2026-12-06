package com.kel9.hematin.ui.calculator;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.kel9.hematin.HematinApp;
import com.kel9.hematin.R;
import com.kel9.hematin.data.AppPreferences;
import com.kel9.hematin.data.HematinDatabase;
import com.kel9.hematin.data.TripRecordEntity;
import com.kel9.hematin.data.VehicleProfileEntity;
import com.kel9.hematin.domain.FormatUtils;
import com.kel9.hematin.domain.FuelCalculationResult;
import com.kel9.hematin.domain.FuelCalculator;

import java.util.Locale;

public class FuelCalculatorActivity extends AppCompatActivity {

    public static final String EXTRA_DISTANCE_KM = "extra_distance_km";
    public static final String EXTRA_ROUTE_LABEL = "extra_route_label";

    private static final String[] FUEL_TYPES = new String[]{
            "Pertalite",
            "Pertamax",
            "Pertamax Turbo",
            "Solar / BioSolar",
            "Dexlite",
            "Shell Super"
    };

    private RadioButton rbMotor;
    private RadioButton rbMobil;
    private Spinner spFuelType;
    private TextInputEditText etDistance;
    private TextInputEditText etEfficiency;
    private TextInputEditText etPrice;
    private TextInputEditText etRouteNote;

    private TextView tvActiveHint;
    private TextView tvFormulaSteps;
    private TextView tvOneWayResult;
    private TextView tvRoundTripResult;
    private TextView tvAltComparison;

    private FuelCalculationResult lastResult;
    private String currentVehicleName = "Kalkulasi Manual";
    private boolean suppressFirstFuelSpinner = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fuel_calculator);

        rbMotor = findViewById(R.id.rb_calc_motor);
        rbMobil = findViewById(R.id.rb_calc_mobil);
        spFuelType = findViewById(R.id.sp_calc_fuel_type);
        etDistance = findViewById(R.id.et_calc_distance);
        etEfficiency = findViewById(R.id.et_calc_efficiency);
        etPrice = findViewById(R.id.et_calc_price);
        etRouteNote = findViewById(R.id.et_calc_route_note);

        tvActiveHint = findViewById(R.id.tv_calc_active_vehicle_hint);
        tvFormulaSteps = findViewById(R.id.tv_calc_formula_steps);
        tvOneWayResult = findViewById(R.id.tv_calc_one_way_result);
        tvRoundTripResult = findViewById(R.id.tv_calc_round_trip_result);
        tvAltComparison = findViewById(R.id.tv_calc_alt_comparison);

        spFuelType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, FUEL_TYPES));
        spFuelType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressFirstFuelSpinner) {
                    suppressFirstFuelSpinner = false;
                    return;
                }
                double ref = FuelCalculator.defaultPriceForFuelType(FUEL_TYPES[position]);
                etPrice.setText(String.format(Locale.US, "%.0f", ref));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        if (getIntent().hasExtra(EXTRA_DISTANCE_KM)) {
            double incomingDist = getIntent().getDoubleExtra(EXTRA_DISTANCE_KM, 25.0);
            etDistance.setText(String.format(Locale.US, "%.2f", incomingDist));
        }
        if (getIntent().hasExtra(EXTRA_ROUTE_LABEL)) {
            etRouteNote.setText(getIntent().getStringExtra(EXTRA_ROUTE_LABEL));
        }

        HematinApp.IO_EXECUTOR.execute(() -> {
            VehicleProfileEntity profile = HematinDatabase.getInstance(this).vehicleProfileDao().getActiveProfileSync();
            runOnUiThread(() -> {
                if (profile != null) {
                    currentVehicleName = profile.name;
                    tvActiveHint.setText("Profil Aktif: " + profile.name + " (" + profile.vehicleType + ")");
                    if ("Mobil".equalsIgnoreCase(profile.vehicleType)) {
                        rbMobil.setChecked(true);
                    } else {
                        rbMotor.setChecked(true);
                    }
                    for (int i = 0; i < FUEL_TYPES.length; i++) {
                        if (FUEL_TYPES[i].equalsIgnoreCase(profile.fuelType)) {
                            suppressFirstFuelSpinner = true;
                            spFuelType.setSelection(i);
                            break;
                        }
                    }
                    etEfficiency.setText(String.format(Locale.US, "%.1f", profile.efficiencyKmPerLiter));
                    etPrice.setText(String.format(Locale.US, "%.0f", profile.fuelPricePerLiter));
                }
                performCalculation();
            });
        });

        findViewById(R.id.btn_calc_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_calculate_fuel).setOnClickListener(v -> performCalculation());
        findViewById(R.id.btn_save_calc_history).setOnClickListener(v -> saveCalculationToHistory());
    }

    private void performCalculation() {
        try {
            double dist = Double.parseDouble(getTextClean(etDistance));
            double eff = Double.parseDouble(getTextClean(etEfficiency));
            double price = Double.parseDouble(getTextClean(etPrice));

            if (dist <= 0 || eff <= 0 || price < 0) {
                Toast.makeText(this, "Jarak & efisiensi harus > 0, harga >= 0.", Toast.LENGTH_SHORT).show();
                return;
            }

            lastResult = FuelCalculator.calculate(dist, eff, price);

            String formula = String.format(Locale.forLanguageTag("id-ID"),
                    "Rumus HEMATIN:\n"
                            + "• Liter = %.2f km ÷ %.1f km/liter = %.2f liter\n"
                            + "• Biaya = %.2f liter × %s = %s",
                    dist, eff, lastResult.estimatedLiters,
                    lastResult.estimatedLiters, FormatUtils.formatRupiah(price),
                    FormatUtils.formatRupiah(lastResult.estimatedCostRp));
            tvFormulaSteps.setText(formula);

            tvOneWayResult.setText("Sekali Jalan: "
                    + FormatUtils.formatLiters(lastResult.estimatedLiters)
                    + " • " + FormatUtils.formatRupiah(lastResult.estimatedCostRp));

            tvRoundTripResult.setText("Pulang-Pergi (PP): "
                    + FormatUtils.formatLiters(lastResult.roundTripLiters)
                    + " • " + FormatUtils.formatRupiah(lastResult.roundTripCostRp));

            // Perbandingan biaya alternatif rute (Jalur Pintas -10% vs Utama vs Rute Memutar +15%)
            FuelCalculationResult shortAlt = FuelCalculator.calculate(dist * 0.90, eff, price);
            FuelCalculationResult detourAlt = FuelCalculator.calculate(dist * 1.15, eff, price);
            String altText = "Perbandingan Biaya Berdasarkan Alternatif Rute:\n"
                    + "• Rute Pintas (-10% / " + FormatUtils.formatDistanceKm(shortAlt.distanceKm) + "): "
                    + FormatUtils.formatLiters(shortAlt.estimatedLiters) + " → " + FormatUtils.formatRupiah(shortAlt.estimatedCostRp) + "\n"
                    + "• Rute Utama (" + FormatUtils.formatDistanceKm(lastResult.distanceKm) + "): "
                    + FormatUtils.formatLiters(lastResult.estimatedLiters) + " → " + FormatUtils.formatRupiah(lastResult.estimatedCostRp) + "\n"
                    + "• Rute Alternatif Memutar (+15% / " + FormatUtils.formatDistanceKm(detourAlt.distanceKm) + "): "
                    + FormatUtils.formatLiters(detourAlt.estimatedLiters) + " → " + FormatUtils.formatRupiah(detourAlt.estimatedCostRp);
            tvAltComparison.setText(altText);

            new AppPreferences(this).setLastRouteSummary(
                    "Kalkulasi BBM: Jarak " + FormatUtils.formatDistanceKm(dist)
                            + ", Kebutuhan " + FormatUtils.formatLiters(lastResult.estimatedLiters)
                            + ", Biaya " + FormatUtils.formatRupiah(lastResult.estimatedCostRp)
                            + " (PP " + FormatUtils.formatRupiah(lastResult.roundTripCostRp) + ")"
            );
        } catch (Exception e) {
            Toast.makeText(this, "Periksa kembali angka jarak, efisiensi, dan harga BBM.", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveCalculationToHistory() {
        if (lastResult == null) {
            performCalculation();
        }
        if (lastResult == null) {
            return;
        }
        String note = etRouteNote.getText() != null ? etRouteNote.getText().toString().trim() : "";
        String origin = "Kalkulator BBM";
        String dest = note.isEmpty() ? ("Estimasi " + FormatUtils.formatDistanceKm(lastResult.distanceKm)) : note;
        if (note.contains("→")) {
            String[] split = note.split("→", 2);
            origin = split[0].trim();
            dest = split[1].trim();
        }

        TripRecordEntity trip = new TripRecordEntity();
        trip.timestamp = System.currentTimeMillis();
        trip.originName = origin;
        trip.destinationName = dest;
        trip.distanceKm = lastResult.distanceKm;
        trip.durationMinutes = (lastResult.distanceKm / 38.0) * 60.0;
        trip.vehicleName = currentVehicleName;
        trip.vehicleType = rbMobil.isChecked() ? "Mobil" : "Motor";
        trip.fuelType = spFuelType.getSelectedItem().toString();
        trip.efficiencyKmPerLiter = lastResult.efficiencyKmPerLiter;
        trip.fuelPricePerLiter = lastResult.fuelPricePerLiter;
        trip.estimatedLiters = lastResult.estimatedLiters;
        trip.estimatedCostRp = lastResult.estimatedCostRp;
        trip.roundTripCostRp = lastResult.roundTripCostRp;
        trip.drivingScore = 100;
        trip.drivingSummary = "Perhitungan Kalkulator BBM";

        HematinApp.IO_EXECUTOR.execute(() -> {
            HematinDatabase.getInstance(this).tripRecordDao().insert(trip);
            runOnUiThread(() -> Toast.makeText(this, "Estimasi BBM disimpan ke Riwayat!", Toast.LENGTH_SHORT).show());
        });
    }

    private String getTextClean(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim().replace(',', '.') : "0";
    }
}
