package com.kel9.hematin.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.kel9.hematin.HematinApp;
import com.kel9.hematin.R;
import com.kel9.hematin.data.HematinDatabase;
import com.kel9.hematin.data.VehicleProfileDao;
import com.kel9.hematin.data.VehicleProfileEntity;
import com.kel9.hematin.domain.FuelCalculator;
import com.kel9.hematin.ui.history.HistoryStatsActivity;
import com.kel9.hematin.ui.settings.SettingsActivity;

import java.util.List;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    private static final String[] FUEL_TYPES = new String[]{
            "Pertalite",
            "Pertamax",
            "Pertamax Turbo",
            "Solar / BioSolar",
            "Dexlite",
            "Shell Super"
    };

    private TextView tvFormTitle;
    private TextInputEditText etName;
    private RadioButton rbMotor;
    private RadioButton rbMobil;
    private Spinner spFuelType;
    private TextInputEditText etEfficiency;
    private TextInputEditText etFuelPrice;
    private View btnCancelEdit;

    private Long editingId = null;
    private boolean suppressAutoPriceOnce = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvFormTitle = view.findViewById(R.id.tv_vehicle_form_title);
        etName = view.findViewById(R.id.et_vehicle_name);
        rbMotor = view.findViewById(R.id.rb_type_motor);
        rbMobil = view.findViewById(R.id.rb_type_mobil);
        spFuelType = view.findViewById(R.id.sp_fuel_type);
        etEfficiency = view.findViewById(R.id.et_vehicle_efficiency);
        etFuelPrice = view.findViewById(R.id.et_vehicle_fuel_price);
        btnCancelEdit = view.findViewById(R.id.btn_cancel_edit_vehicle);

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                FUEL_TYPES
        );
        spFuelType.setAdapter(spinnerAdapter);
        spFuelType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if (suppressAutoPriceOnce) {
                    suppressAutoPriceOnce = false;
                    return;
                }
                double refPrice = FuelCalculator.defaultPriceForFuelType(FUEL_TYPES[position]);
                etFuelPrice.setText(String.format(Locale.US, "%.0f", refPrice));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        VehicleProfileDao dao = HematinDatabase.getInstance(requireContext()).vehicleProfileDao();

        RecyclerView rv = view.findViewById(R.id.rv_vehicle_profiles);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        VehicleProfileAdapter adapter = new VehicleProfileAdapter(new VehicleProfileAdapter.ActionListener() {
            @Override
            public void onActivate(VehicleProfileEntity entity) {
                HematinApp.IO_EXECUTOR.execute(() -> {
                    dao.clearActiveFlags();
                    dao.markActive(entity.id, System.currentTimeMillis());
                });
            }

            @Override
            public void onEdit(VehicleProfileEntity entity) {
                editingId = entity.id;
                tvFormTitle.setText("Edit Profil: " + entity.name);
                etName.setText(entity.name);
                if ("Mobil".equalsIgnoreCase(entity.vehicleType)) {
                    rbMobil.setChecked(true);
                } else {
                    rbMotor.setChecked(true);
                }
                for (int i = 0; i < FUEL_TYPES.length; i++) {
                    if (FUEL_TYPES[i].equalsIgnoreCase(entity.fuelType)) {
                        suppressAutoPriceOnce = true;
                        spFuelType.setSelection(i);
                        break;
                    }
                }
                etEfficiency.setText(String.format(Locale.US, "%.1f", entity.efficiencyKmPerLiter));
                etFuelPrice.setText(String.format(Locale.US, "%.0f", entity.fuelPricePerLiter));
                btnCancelEdit.setVisibility(View.VISIBLE);
            }

            @Override
            public void onDelete(VehicleProfileEntity entity) {
                HematinApp.IO_EXECUTOR.execute(() -> {
                    dao.delete(entity);
                    List<VehicleProfileEntity> rem = dao.getAllProfilesSync();
                    if (!rem.isEmpty() && dao.getActiveProfileSync() == null) {
                        dao.markActive(rem.get(0).id, System.currentTimeMillis());
                    }
                });
            }
        });
        rv.setAdapter(adapter);

        dao.observeAllProfiles().observe(getViewLifecycleOwner(), adapter::setItems);

        btnCancelEdit.setOnClickListener(v -> resetForm());
        view.findViewById(R.id.btn_save_vehicle).setOnClickListener(v -> saveVehicle(dao));

        view.findViewById(R.id.btn_profile_history).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), HistoryStatsActivity.class)));
        view.findViewById(R.id.btn_profile_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));
    }

    private void saveVehicle(VehicleProfileDao dao) {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String effStr = etEfficiency.getText() != null ? etEfficiency.getText().toString().trim() : "";
        String priceStr = etFuelPrice.getText() != null ? etFuelPrice.getText().toString().trim() : "";

        if (name.isEmpty()) {
            etName.setError("Nama kendaraan wajib diisi");
            return;
        }
        double eff;
        double price;
        try {
            eff = Double.parseDouble(effStr.replace(',', '.'));
            price = Double.parseDouble(priceStr.replace(',', '.'));
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Masukkan angka efisiensi dan harga yang valid.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (eff <= 0 || price < 0) {
            Toast.makeText(requireContext(), "Efisiensi harus > 0 dan harga tidak boleh negatif.", Toast.LENGTH_SHORT).show();
            return;
        }

        String vType = rbMobil.isChecked() ? "Mobil" : "Motor";
        String fType = spFuelType.getSelectedItem().toString();
        Long targetId = editingId;

        HematinApp.IO_EXECUTOR.execute(() -> {
            dao.clearActiveFlags();
            VehicleProfileEntity entity = new VehicleProfileEntity(
                    name, vType, fType, eff, price, true, System.currentTimeMillis()
            );
            if (targetId != null) {
                entity.id = targetId;
                dao.update(entity);
            } else {
                dao.insert(entity);
            }
            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    resetForm();
                    Toast.makeText(requireContext(), "Profil kendaraan disimpan & diaktifkan!", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void resetForm() {
        editingId = null;
        tvFormTitle.setText("Tambah / Simpan Profil Kendaraan");
        etName.setText("");
        rbMotor.setChecked(true);
        etEfficiency.setText("45");
        etFuelPrice.setText("10000");
        btnCancelEdit.setVisibility(View.GONE);
    }
}
