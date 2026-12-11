package com.example.hematin;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.util.Locale;

public class FuelCalculatorActivity extends Activity {

    EditText inputDistance, inputEfficiency, inputFuelPrice;
    TextView txtResult;
    Button btnCalculate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fuel_calculator);

        inputDistance = findViewById(R.id.inputDistance);
        inputEfficiency = findViewById(R.id.inputEfficiency);
        inputFuelPrice = findViewById(R.id.inputFuelPrice);
        txtResult = findViewById(R.id.txtResult);
        btnCalculate = findViewById(R.id.btnCalculate);

        btnCalculate.setOnClickListener(v -> calculateFuel());
    }

    // KALKULATOR BBM: validasi input -> hitung liter dan biaya -> simpan biaya terakhir untuk Dashboard.
    private void calculateFuel() {
        String distanceText = inputDistance.getText().toString().trim();
        String efficiencyText = inputEfficiency.getText().toString().trim();
        String priceText = inputFuelPrice.getText().toString().trim();

        if (distanceText.isEmpty() || efficiencyText.isEmpty()
                || priceText.isEmpty()) {
            Toast.makeText(this, "Isi semua data terlebih dahulu!",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double distance = Double.parseDouble(distanceText);
            double efficiency = Double.parseDouble(efficiencyText);
            double fuelPrice = Double.parseDouble(priceText);

            if (distance <= 0 || efficiency <= 0 || fuelPrice <= 0) {
                Toast.makeText(this, "Semua nilai harus lebih dari 0!",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            double fuelNeeded = distance / efficiency;
            double totalCost = fuelNeeded * fuelPrice;
            TripEstimateStorage.saveLatestCost(this, totalCost);

            NumberFormat decimalFormat =
                    NumberFormat.getNumberInstance(new Locale("id", "ID"));
            decimalFormat.setMaximumFractionDigits(2);

            NumberFormat rupiahFormat =
                    NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
            rupiahFormat.setMaximumFractionDigits(0);

            String result = "HASIL ESTIMASI\n\n"
                    + "Jarak perjalanan: " + decimalFormat.format(distance) + " km\n"
                    + "Kebutuhan BBM: " + decimalFormat.format(fuelNeeded) + " liter\n"
                    + "Harga per liter: " + rupiahFormat.format(fuelPrice) + "\n\n"
                    + "Total estimasi biaya:\n"
                    + rupiahFormat.format(totalCost);

            txtResult.setText(result);

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Masukkan angka yang valid!",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
