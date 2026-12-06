package com.kel9.hematin.ui.history;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.kel9.hematin.HematinApp;
import com.kel9.hematin.R;
import com.kel9.hematin.data.HematinDatabase;
import com.kel9.hematin.data.TripRecordDao;
import com.kel9.hematin.data.TripRecordEntity;
import com.kel9.hematin.domain.FormatUtils;
import com.kel9.hematin.domain.FuelCalculationResult;
import com.kel9.hematin.domain.FuelCalculator;
import com.kel9.hematin.ui.views.FuelExpenseChartView;

import java.util.ArrayList;
import java.util.List;

public class HistoryStatsActivity extends AppCompatActivity {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_WEEKLY = 1;
    private static final int FILTER_MONTHLY = 2;

    private int activeFilter = FILTER_ALL;
    private List<TripRecordEntity> allTrips = new ArrayList<>();

    private TextView tvTotalKm;
    private TextView tvTotalLiters;
    private TextView tvTotalCost;
    private TextView tvEmpty;
    private FuelExpenseChartView chartView;
    private TripHistoryAdapter adapter;

    private Chip chipAll;
    private Chip chipWeekly;
    private Chip chipMonthly;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history_stats);

        tvTotalKm = findViewById(R.id.tv_stats_total_km);
        tvTotalLiters = findViewById(R.id.tv_stats_total_liters);
        tvTotalCost = findViewById(R.id.tv_stats_total_cost);
        tvEmpty = findViewById(R.id.tv_hist_empty);
        chartView = findViewById(R.id.chart_fuel_expense);

        chipAll = findViewById(R.id.chip_filter_all);
        chipWeekly = findViewById(R.id.chip_filter_weekly);
        chipMonthly = findViewById(R.id.chip_filter_monthly);

        TripRecordDao dao = HematinDatabase.getInstance(this).tripRecordDao();

        RecyclerView rv = findViewById(R.id.rv_trip_history);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TripHistoryAdapter(trip ->
                HematinApp.IO_EXECUTOR.execute(() -> dao.delete(trip)));
        rv.setAdapter(adapter);

        dao.observeAllTrips().observe(this, list -> {
            allTrips = list != null ? list : new ArrayList<>();
            applyCurrentFilter();
        });

        chipAll.setOnClickListener(v -> selectFilter(FILTER_ALL));
        chipWeekly.setOnClickListener(v -> selectFilter(FILTER_WEEKLY));
        chipMonthly.setOnClickListener(v -> selectFilter(FILTER_MONTHLY));

        findViewById(R.id.btn_hist_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_seed_sample_history).setOnClickListener(v -> seedSampleTrips(dao));
    }

    private void selectFilter(int filter) {
        activeFilter = filter;
        chipAll.setChecked(filter == FILTER_ALL);
        chipWeekly.setChecked(filter == FILTER_WEEKLY);
        chipMonthly.setChecked(filter == FILTER_MONTHLY);
        applyCurrentFilter();
    }

    private void applyCurrentFilter() {
        long now = System.currentTimeMillis();
        long minTimestamp = 0L;
        if (activeFilter == FILTER_WEEKLY) {
            minTimestamp = now - (7L * 24 * 60 * 60 * 1000);
        } else if (activeFilter == FILTER_MONTHLY) {
            minTimestamp = now - (30L * 24 * 60 * 60 * 1000);
        }

        List<TripRecordEntity> filtered = new ArrayList<>();
        double sumKm = 0.0;
        double sumLiters = 0.0;
        double sumCost = 0.0;

        for (TripRecordEntity t : allTrips) {
            if (t.timestamp >= minTimestamp) {
                filtered.add(t);
                sumKm += t.distanceKm;
                sumLiters += t.estimatedLiters;
                sumCost += t.estimatedCostRp;
            }
        }

        tvTotalKm.setText(FormatUtils.formatDistanceKm(sumKm));
        tvTotalLiters.setText(FormatUtils.formatLiters(sumLiters));
        tvTotalCost.setText(FormatUtils.formatRupiah(sumCost));
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);

        adapter.setItems(filtered);
        chartView.setTrips(filtered);
    }

    private void seedSampleTrips(TripRecordDao dao) {
        HematinApp.IO_EXECUTOR.execute(() -> {
            long now = System.currentTimeMillis();
            long dayMs = 24L * 60 * 60 * 1000;

            insertSample(dao, now - 4 * dayMs, "Kampus ITS", "Tunjungan Plaza", 11.4, "Honda Vario 160", "Motor", "Pertalite", 45.0, 10000, 94, "Perjalanan relatif stabil");
            insertSample(dao, now - 2 * dayMs, "Kampus ITS", "Bandara Juanda", 18.6, "Toyota Avanza 1.5", "Mobil", "Pertamax", 14.0, 12950, 88, "Aksel:1, Rem:0");
            insertSample(dao, now - 1 * dayMs, "Stasiun Gubeng", "Kampus ITS", 8.9, "Honda Vario 160", "Motor", "Pertalite", 45.0, 10000, 97, "Perjalanan relatif stabil");

            runOnUiThread(() -> Toast.makeText(this, "3 contoh riwayat perjalanan ditambahkan.", Toast.LENGTH_SHORT).show());
        });
    }

    private void insertSample(TripRecordDao dao,
                              long ts,
                              String origin,
                              String dest,
                              double km,
                              String vName,
                              String vType,
                              String fType,
                              double eff,
                              double price,
                              int score,
                              String summary) {
        FuelCalculationResult res = FuelCalculator.calculate(km, eff, price);
        TripRecordEntity e = new TripRecordEntity();
        e.timestamp = ts;
        e.originName = origin;
        e.destinationName = dest;
        e.distanceKm = km;
        e.durationMinutes = (km / 36.0) * 60.0;
        e.vehicleName = vName;
        e.vehicleType = vType;
        e.fuelType = fType;
        e.efficiencyKmPerLiter = eff;
        e.fuelPricePerLiter = price;
        e.estimatedLiters = res.estimatedLiters;
        e.estimatedCostRp = res.estimatedCostRp;
        e.roundTripCostRp = res.roundTripCostRp;
        e.drivingScore = score;
        e.drivingSummary = summary;
        dao.insert(e);
    }
}
