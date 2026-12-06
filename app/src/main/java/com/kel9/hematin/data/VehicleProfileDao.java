package com.kel9.hematin.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface VehicleProfileDao {

    @Query("SELECT * FROM vehicle_profiles ORDER BY isActive DESC, updatedAt DESC")
    LiveData<List<VehicleProfileEntity>> observeAllProfiles();

    @Query("SELECT * FROM vehicle_profiles ORDER BY isActive DESC, updatedAt DESC")
    List<VehicleProfileEntity> getAllProfilesSync();

    @Query("SELECT * FROM vehicle_profiles WHERE isActive = 1 LIMIT 1")
    LiveData<VehicleProfileEntity> observeActiveProfile();

    @Query("SELECT * FROM vehicle_profiles WHERE isActive = 1 LIMIT 1")
    VehicleProfileEntity getActiveProfileSync();

    @Query("SELECT COUNT(*) FROM vehicle_profiles")
    int countProfilesSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(VehicleProfileEntity profile);

    @Update
    void update(VehicleProfileEntity profile);

    @Delete
    void delete(VehicleProfileEntity profile);

    @Query("UPDATE vehicle_profiles SET isActive = 0")
    void clearActiveFlags();

    @Query("UPDATE vehicle_profiles SET isActive = 1, updatedAt = :timestamp WHERE id = :profileId")
    void markActive(long profileId, long timestamp);
}
