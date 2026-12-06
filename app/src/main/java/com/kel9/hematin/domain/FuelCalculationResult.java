package com.kel9.hematin.domain;

public class FuelCalculationResult {

    public final double distanceKm;
    public final double efficiencyKmPerLiter;
    public final double fuelPricePerLiter;
    public final double estimatedLiters;
    public final double estimatedCostRp;
    public final double roundTripLiters;
    public final double roundTripCostRp;

    public FuelCalculationResult(double distanceKm,
                                 double efficiencyKmPerLiter,
                                 double fuelPricePerLiter,
                                 double estimatedLiters,
                                 double estimatedCostRp,
                                 double roundTripLiters,
                                 double roundTripCostRp) {
        this.distanceKm = distanceKm;
        this.efficiencyKmPerLiter = efficiencyKmPerLiter;
        this.fuelPricePerLiter = fuelPricePerLiter;
        this.estimatedLiters = estimatedLiters;
        this.estimatedCostRp = estimatedCostRp;
        this.roundTripLiters = roundTripLiters;
        this.roundTripCostRp = roundTripCostRp;
    }
}
