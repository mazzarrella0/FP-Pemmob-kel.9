package com.kel9.hematin.service;

public class SpbuStation {

    public final String name;
    public final String brand;
    public final String details;
    public final double latitude;
    public final double longitude;
    public final double distanceKm;
    public final boolean fromLiveMapData;

    public SpbuStation(String name,
                       String brand,
                       String details,
                       double latitude,
                       double longitude,
                       double distanceKm,
                       boolean fromLiveMapData) {
        this.name = name;
        this.brand = brand;
        this.details = details;
        this.latitude = latitude;
        this.longitude = longitude;
        this.distanceKm = distanceKm;
        this.fromLiveMapData = fromLiveMapData;
    }
}
