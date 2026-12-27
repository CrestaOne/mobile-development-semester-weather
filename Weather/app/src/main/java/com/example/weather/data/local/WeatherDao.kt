package com.example.weather.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    @Query("SELECT * FROM saved_cities ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeCities(): Flow<List<SavedCityEntity>>

    @Query("SELECT * FROM saved_cities WHERE id = :cityId")
    fun observeCity(cityId: Long): Flow<SavedCityEntity?>

    @Query("SELECT * FROM weather_snapshots")
    fun observeSnapshots(): Flow<List<WeatherSnapshotEntity>>

    @Query("SELECT * FROM weather_snapshots WHERE cityId = :cityId")
    fun observeSnapshot(cityId: Long): Flow<WeatherSnapshotEntity?>

    @Query("SELECT * FROM saved_cities WHERE id = :cityId")
    suspend fun getCity(cityId: Long): SavedCityEntity?

    @Query("SELECT id FROM saved_cities WHERE latitude = :latitude AND longitude = :longitude LIMIT 1")
    suspend fun findCityId(latitude: Double, longitude: Double): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCity(city: SavedCityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: WeatherSnapshotEntity)

    @Query("DELETE FROM saved_cities WHERE id = :cityId")
    suspend fun deleteCity(cityId: Long)
}
