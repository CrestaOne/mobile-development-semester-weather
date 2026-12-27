package com.example.weather.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Последний успешный ответ API для города. Хранится как JSON, чтобы
 * приложение могло показать прогноз без сети и затем обновить его.
 */
@Entity(
    tableName = "weather_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = SavedCityEntity::class,
            parentColumns = ["id"],
            childColumns = ["cityId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cityId")]
)
data class WeatherSnapshotEntity(
    @PrimaryKey
    val cityId: Long,
    val payload: String,
    val updatedAt: Long
)
