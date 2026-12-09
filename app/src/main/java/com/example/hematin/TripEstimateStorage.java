package com.example.hematin;

import android.content.Context;
import android.content.SharedPreferences;

public final class TripEstimateStorage {

    private static final String PREFERENCES_NAME = "HEMATIN_TRIP_ESTIMATE";
    private static final String KEY_LATEST_COST = "latest_total_cost";

    private TripEstimateStorage() {
    }

    public static void saveLatestCost(Context context, double totalCost) {
        SharedPreferences preferences = context.getSharedPreferences(
                PREFERENCES_NAME,
                Context.MODE_PRIVATE
        );
        preferences.edit()
                .putLong(KEY_LATEST_COST, Double.doubleToRawLongBits(totalCost))
                .apply();
    }

    public static Double getLatestCost(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(
                PREFERENCES_NAME,
                Context.MODE_PRIVATE
        );
        if (!preferences.contains(KEY_LATEST_COST)) {
            return null;
        }
        return Double.longBitsToDouble(
                preferences.getLong(KEY_LATEST_COST, 0L)
        );
    }
}
