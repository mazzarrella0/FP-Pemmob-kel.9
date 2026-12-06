package com.kel9.hematin.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kel9.hematin.R;
import com.kel9.hematin.data.HematinDatabase;
import com.kel9.hematin.domain.FormatUtils;
import com.kel9.hematin.sensor.AmbientLightThemeManager;
import com.kel9.hematin.sensor.DrivingPatternAnalyzer;
import com.kel9.hematin.ui.MainActivity;
import com.kel9.hematin.ui.calculator.FuelCalculatorActivity;
import com.kel9.hematin.ui.history.HistoryStatsActivity;
import com.kel9.hematin.ui.settings.SettingsActivity;
import com.kel9.hematin.ui.spbu.NearbySpbuActivity;

import java.util.Locale;

public class HomeFragment extends Fragment {

    private AmbientLightThemeManager lightManager;
    private TextView tvLightBadge;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvTotalDist = view.findViewById(R.id.tv_home_total_distance);
        TextView tvTotalCost = view.findViewById(R.id.tv_home_total_cost);
        TextView tvVehicleName = view.findViewById(R.id.tv_active_vehicle_name);
        TextView tvVehicleSpecs = view.findViewById(R.id.tv_active_vehicle_specs);
        TextView tvLatestTrip = view.findViewById(R.id.tv_latest_trip_summary);
        tvLightBadge = view.findViewById(R.id.tv_home_light_badge);

        HematinDatabase db = HematinDatabase.getInstance(requireContext());

        db.vehicleProfileDao().observeActiveProfile().observe(getViewLifecycleOwner(), profile -> {
            if (profile != null) {
                tvVehicleName.setText(profile.name);
                String specs = profile.vehicleType + " • " + profile.fuelType
                        + " • " + FormatUtils.formatEfficiency(profile.efficiencyKmPerLiter)
                        + " • " + FormatUtils.formatRupiah(profile.fuelPricePerLiter) + "/L";
                tvVehicleSpecs.setText(specs);
            } else {
                tvVehicleName.setText("Belum ada kendaraan aktif");
                tvVehicleSpecs.setText("Ketuk untuk mengatur profil kendaraan di menu Profile");
            }
        });

        db.tripRecordDao().observeTotalDistanceKm().observe(getViewLifecycleOwner(), dist ->
                tvTotalDist.setText(FormatUtils.formatDistanceKm(dist != null ? dist : 0.0)));

        db.tripRecordDao().observeTotalEstimatedCostRp().observe(getViewLifecycleOwner(), cost ->
                tvTotalCost.setText(FormatUtils.formatRupiah(cost != null ? cost : 0.0)));

        db.tripRecordDao().observeLatestTrip().observe(getViewLifecycleOwner(), trip -> {
            if (trip != null) {
                String summary = FormatUtils.formatDateTime(trip.timestamp) + "\n"
                        + trip.originName + " → " + trip.destinationName + "\n"
                        + "Jarak: " + FormatUtils.formatDistanceKm(trip.distanceKm)
                        + " • BBM: " + FormatUtils.formatLiters(trip.estimatedLiters)
                        + " • Biaya: " + FormatUtils.formatRupiah(trip.estimatedCostRp)
                        + "\nIndikator Berkendara: " + trip.drivingSummary + " (Skor " + trip.drivingScore + "/100)";
                tvLatestTrip.setText(summary);
            }
        });

        lightManager = new AmbientLightThemeManager(requireContext());
        lightManager.setLuxListener((lux, available) -> {
            if (!isAdded() || tvLightBadge == null) {
                return;
            }
            if (!available) {
                tvLightBadge.setText("Sensor Cahaya: tidak tersedia pada perangkat ini");
            } else {
                tvLightBadge.setText(String.format(Locale.forLanguageTag("id-ID"),
                        "Sensor Cahaya: %.0f lux • %s",
                        lux, DrivingPatternAnalyzer.describeLightCondition(lux)));
            }
        });

        view.findViewById(R.id.card_active_vehicle).setOnClickListener(v -> switchTab(R.id.nav_profile));
        view.findViewById(R.id.btn_quick_trip).setOnClickListener(v -> switchTab(R.id.nav_trip));
        view.findViewById(R.id.btn_quick_monitor).setOnClickListener(v -> switchTab(R.id.nav_monitor));
        view.findViewById(R.id.btn_quick_ai).setOnClickListener(v -> switchTab(R.id.nav_ai));

        view.findViewById(R.id.btn_quick_calculator).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), FuelCalculatorActivity.class)));
        view.findViewById(R.id.btn_quick_spbu).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NearbySpbuActivity.class)));
        view.findViewById(R.id.btn_quick_history).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), HistoryStatsActivity.class)));
        view.findViewById(R.id.btn_open_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));
    }

    private void switchTab(int itemId) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateToTab(itemId);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (lightManager != null) {
            lightManager.register();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (lightManager != null) {
            lightManager.unregister();
        }
    }
}
