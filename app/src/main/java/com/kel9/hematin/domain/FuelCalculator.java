package com.kel9.hematin.domain;

/**
 * Mengimplementasikan rumus kalkulasi konsumsi BBM sesuai dokumen HEMATIN planflow.md:
 *   Liter = Jarak perjalanan (km) ÷ Efisiensi kendaraan (km/liter)
 *   Biaya = Jumlah BBM (liter) × Harga BBM per liter
 */
public final class FuelCalculator {

    private FuelCalculator() {
    }

    public static FuelCalculationResult calculate(double distanceKm,
                                                  double efficiencyKmPerLiter,
                                                  double fuelPricePerLiter) {
        if (distanceKm < 0) {
            throw new IllegalArgumentException("Jarak perjalanan tidak boleh negatif.");
        }
        if (efficiencyKmPerLiter <= 0) {
            throw new IllegalArgumentException("Efisiensi kendaraan (km/liter) harus lebih besar dari 0.");
        }
        if (fuelPricePerLiter < 0) {
            throw new IllegalArgumentException("Harga BBM per liter tidak boleh negatif.");
        }

        double liters = distanceKm / efficiencyKmPerLiter;
        double cost = liters * fuelPricePerLiter;
        double roundTripLiters = liters * 2.0;
        double roundTripCost = cost * 2.0;

        return new FuelCalculationResult(
                distanceKm,
                efficiencyKmPerLiter,
                fuelPricePerLiter,
                liters,
                cost,
                roundTripLiters,
                roundTripCost
        );
    }

    public static double defaultPriceForFuelType(String fuelType) {
        if (fuelType == null) {
            return 10000.0;
        }
        String normalized = fuelType.trim().toLowerCase();
        if (normalized.contains("pertamax turbo")) {
            return 14400.0;
        } else if (normalized.contains("pertamax")) {
            return 12950.0;
        } else if (normalized.contains("dexlite")) {
            return 13400.0;
        } else if (normalized.contains("solar")) {
            return 6800.0;
        } else if (normalized.contains("shell")) {
            return 13550.0;
        }
        return 10000.0; // Pertalite default reference
    }
}
