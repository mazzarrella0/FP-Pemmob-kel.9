package com.kel9.hematin.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "vehicle_profiles")
public class VehicleProfileEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    @NonNull
    public String vehicleType = "Motor"; // "Motor" atau "Mobil"

    @NonNull
    public String fuelType = "Pertalite";

    public double efficiencyKmPerLiter;

    public double fuelPricePerLiter;

    public boolean isActive;

    public long updatedAt;

    public VehicleProfileEntity() {
    }

    @Ignore
    public VehicleProfileEntity(@NonNull String name,
                                @NonNull String vehicleType,
                                @NonNull String fuelType,
                                double efficiencyKmPerLiter,
                                double fuelPricePerLiter,
                                boolean isActive,
                                long updatedAt) {
        this.name = name;
        this.vehicleType = vehicleType;
        this.fuelType = fuelType;
        this.efficiencyKmPerLiter = efficiencyKmPerLiter;
        this.fuelPricePerLiter = fuelPricePerLiter;
        this.isActive = isActive;
        this.updatedAt = updatedAt;
    }
}
