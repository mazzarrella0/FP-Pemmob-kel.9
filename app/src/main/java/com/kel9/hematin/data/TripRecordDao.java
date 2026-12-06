package com.kel9.hematin.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface TripRecordDao {

    @Query("SELECT * FROM trip_records ORDER BY timestamp DESC")
    LiveData<List<TripRecordEntity>> observeAllTrips();

    @Query("SELECT * FROM trip_records ORDER BY timestamp DESC")
    List<TripRecordEntity> getAllTripsSync();

    @Query("SELECT * FROM trip_records WHERE timestamp >= :sinceMillis ORDER BY timestamp DESC")
    List<TripRecordEntity> getTripsSinceSync(long sinceMillis);

    @Query("SELECT * FROM trip_records ORDER BY timestamp DESC LIMIT 1")
    LiveData<TripRecordEntity> observeLatestTrip();

    @Query("SELECT * FROM trip_records ORDER BY timestamp DESC LIMIT 1")
    TripRecordEntity getLatestTripSync();

    @Query("SELECT COALESCE(SUM(distanceKm), 0) FROM trip_records")
    LiveData<Double> observeTotalDistanceKm();

    @Query("SELECT COALESCE(SUM(estimatedCostRp), 0) FROM trip_records")
    LiveData<Double> observeTotalEstimatedCostRp();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(TripRecordEntity trip);

    @Delete
    void delete(TripRecordEntity trip);

    @Query("DELETE FROM trip_records")
    void deleteAll();
}
