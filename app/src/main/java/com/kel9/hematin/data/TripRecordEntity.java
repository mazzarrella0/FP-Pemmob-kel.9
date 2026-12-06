package com.kel9.hematin.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "trip_records")
public class TripRecordEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long timestamp;

    @NonNull
    public String originName = "";

    @NonNull
    public String destinationName = "";

    public double originLat;
    public double originLng;
    public double destLat;
    public double destLng;

    public double distanceKm;
    public double durationMinutes;

    @NonNull
    public String vehicleName = "";

    @NonNull
    public String vehicleType = "";

    @NonNull
    public String fuelType = "";

    public double efficiencyKmPerLiter;
    public double fuelPricePerLiter;

    public double estimatedLiters;
    public double estimatedCostRp;
    public double roundTripCostRp;

    public int drivingScore;
    public int suddenAccelCount;
    public int harshBrakingCount;

    @NonNull
    public String drivingSummary = "";

    public TripRecordEntity() {
    }
}
