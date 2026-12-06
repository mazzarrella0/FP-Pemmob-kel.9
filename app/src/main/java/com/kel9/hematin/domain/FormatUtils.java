package com.kel9.hematin.domain;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class FormatUtils {

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    private FormatUtils() {
    }

    public static String formatRupiah(double amount) {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(LOCALE_ID);
        currencyFormat.setMaximumFractionDigits(0);
        currencyFormat.setMinimumFractionDigits(0);
        return currencyFormat.format(Math.round(amount));
    }

    public static String formatLiters(double liters) {
        return String.format(LOCALE_ID, "%.2f liter", liters);
    }

    public static String formatDistanceKm(double km) {
        return String.format(LOCALE_ID, "%.2f km", km);
    }

    public static String formatEfficiency(double kmPerLiter) {
        return String.format(LOCALE_ID, "%.1f km/liter", kmPerLiter);
    }

    public static String formatDurationMinutes(double minutes) {
        int totalMin = (int) Math.round(minutes);
        if (totalMin < 60) {
            return Math.max(1, totalMin) + " menit";
        }
        int hours = totalMin / 60;
        int remMin = totalMin % 60;
        return remMin > 0 ? (hours + " jam " + remMin + " mnt") : (hours + " jam");
    }

    public static String formatDateTime(long epochMillis) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", LOCALE_ID);
        return sdf.format(new Date(epochMillis));
    }

    public static String formatShortDate(long epochMillis) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM", LOCALE_ID);
        return sdf.format(new Date(epochMillis));
    }
}
