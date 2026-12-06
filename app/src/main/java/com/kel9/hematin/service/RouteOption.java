package com.kel9.hematin.service;

import com.kel9.hematin.domain.FuelCalculationResult;
import com.kel9.hematin.domain.FuelCalculator;

import java.util.ArrayList;
import java.util.List;

public class RouteOption {

    public final String routeTitle;
    public final String sourceLabel;
    public final double distanceKm;
    public final double durationMinutes;
    public final List<double[]> pathLatLng; // [lat, lng]

    public double estimatedLiters;
    public double estimatedCostRp;
    public double roundTripCostRp;

    public RouteOption(String routeTitle,
                       String sourceLabel,
                       double distanceKm,
                       double durationMinutes,
                       List<double[]> pathLatLng) {
        this.routeTitle = routeTitle;
        this.sourceLabel = sourceLabel;
        this.distanceKm = distanceKm;
        this.durationMinutes = durationMinutes;
        this.pathLatLng = pathLatLng != null ? pathLatLng : new ArrayList<>();
    }

    public void applyFuelProfile(double efficiencyKmPerLiter, double fuelPricePerLiter) {
        if (efficiencyKmPerLiter > 0 && fuelPricePerLiter >= 0) {
            FuelCalculationResult res = FuelCalculator.calculate(distanceKm, efficiencyKmPerLiter, fuelPricePerLiter);
            this.estimatedLiters = res.estimatedLiters;
            this.estimatedCostRp = res.estimatedCostRp;
            this.roundTripCostRp = res.roundTripCostRp;
        }
    }
}
