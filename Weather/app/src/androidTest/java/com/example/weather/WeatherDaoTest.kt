package com.example.weather

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weather.data.local.SavedCityEntity
import com.example.weather.data.local.WeatherDao
import com.example.weather.data.local.WeatherDatabase
import com.example.weather.data.local.WeatherSnapshotEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeatherDaoTest {
    private lateinit var database: WeatherDatabase
    private lateinit var dao: WeatherDao

    @Before
    fun createDb() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, WeatherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.weatherDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    private fun city(name: String, latitude: Double, longitude: Double) = SavedCityEntity(
        name = name,
        admin1 = "Регион",
        country = "Россия",
        latitude = latitude,
        longitude = longitude
    )

    @Test
    fun insertCity_generatesIdAndCanBeFoundByCoordinates() = runBlocking {
        val id = dao.insertCity(city("Москва", 55.75, 37.62))

        assertTrue(id > 0L)
        assertEquals("Москва", dao.getCity(id)?.name)
        assertEquals(id, dao.findCityId(55.75, 37.62))
    }

    @Test
    fun insertCity_ignoresDuplicateCoordinates() = runBlocking {
        val firstId = dao.insertCity(city("Москва", 55.75, 37.62))
        val secondId = dao.insertCity(city("Дубль", 55.75, 37.62))

        assertEquals(-1L, secondId)
        assertEquals(firstId, dao.findCityId(55.75, 37.62))
        assertEquals(1, dao.observeCities().first().size)
    }

    @Test
    fun observeCities_returnsCitiesSortedByName() = runBlocking {
        dao.insertCity(city("Сочи", 43.58, 39.73))
        dao.insertCity(city("Казань", 55.79, 49.12))
        dao.insertCity(city("Москва", 55.75, 37.62))

        assertEquals(
            listOf("Казань", "Москва", "Сочи"),
            dao.observeCities().first().map { it.name }
        )
    }

    @Test
    fun upsertSnapshot_replacesCachedPayloadAndTimestamp() = runBlocking {
        val cityId = dao.insertCity(city("Москва", 55.75, 37.62))
        dao.upsertSnapshot(WeatherSnapshotEntity(cityId, "{\"old\":true}", 100L))
        dao.upsertSnapshot(WeatherSnapshotEntity(cityId, "{\"new\":true}", 200L))

        val snapshot = dao.observeSnapshot(cityId).first()
        assertNotNull(snapshot)
        assertEquals("{\"new\":true}", snapshot?.payload)
        assertEquals(200L, snapshot?.updatedAt)
        assertEquals(1, dao.observeSnapshots().first().size)
    }

    @Test
    fun deleteCity_cascadesSnapshotAndRemovesCityFromFlows() = runBlocking {
        val cityId = dao.insertCity(city("Казань", 55.79, 49.12))
        dao.upsertSnapshot(WeatherSnapshotEntity(cityId, "{}", 300L))

        dao.deleteCity(cityId)

        assertNull(dao.observeCity(cityId).first())
        assertNull(dao.observeSnapshot(cityId).first())
        assertTrue(dao.observeCities().first().isEmpty())
        assertTrue(dao.observeSnapshots().first().isEmpty())
    }
}
