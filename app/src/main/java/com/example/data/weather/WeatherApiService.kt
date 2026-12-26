package com.example.data.weather

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val current: CurrentWeatherDto? = null,
    val hourly: HourlyWeatherDto? = null,
    val daily: DailyWeatherDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    @param:Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @param:Json(name = "relative_humidity_2m") val humidity: Int = 0,
    @param:Json(name = "apparent_temperature") val feelsLike: Double = 0.0,
    @param:Json(name = "weather_code") val weatherCode: Int = 0,
    @param:Json(name = "wind_speed_10m") val windSpeed: Double = 0.0,
    @param:Json(name = "is_day") val isDay: Int = 1,
    @param:Json(name = "time") val time: String? = null
)

@JsonClass(generateAdapter = true)
data class HourlyWeatherDto(
    val time: List<String> = emptyList(),
    @param:Json(name = "temperature_2m") val temperatures: List<Double> = emptyList(),
    @param:Json(name = "weather_code") val weatherCodes: List<Int> = emptyList(),
    @param:Json(name = "precipitation_probability") val precipProbs: List<Int>? = null
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    val time: List<String> = emptyList(),
    @param:Json(name = "weather_code") val weatherCodes: List<Int> = emptyList(),
    @param:Json(name = "temperature_2m_max") val maxTemps: List<Double> = emptyList(),
    @param:Json(name = "temperature_2m_min") val minTemps: List<Double> = emptyList(),
    @param:Json(name = "precipitation_probability_max") val precipProbMax: List<Int>? = null,
    @param:Json(name = "uv_index_max") val uvIndexMax: List<Double>? = null,
    val sunrise: List<String>? = null,
    val sunset: List<String>? = null
)

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,is_day",
        @Query("hourly") hourly: String = "temperature_2m,weather_code,precipitation_probability",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,uv_index_max,sunrise,sunset",
        @Query("timezone") timezone: String = "Asia/Kolkata",
        @Query("forecast_days") forecastDays: Int = 7
    ): OpenMeteoResponse
}

data class HourlyForecastItem(
    val label: String,
    val tempC: Int,
    val weatherCode: Int,
    val rainChancePercent: Int = 0
)

data class DailyForecastItem(
    val dayLabel: String,
    val weatherCode: Int,
    val condition: String,
    val minC: Int,
    val maxC: Int,
    val rainChancePercent: Int = 0
)

data class WeatherSnapshot(
    val cityName: String,
    val stateName: String,
    val tempC: Int,
    val feelsLikeC: Int,
    val humidityPercent: Int,
    val windKmh: Int,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDay: Boolean,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>,
    val updatedAtMillis: Long,
    val isFromCache: Boolean = false,
    val rainChanceTodayPercent: Int = 0,
    val uvIndexMax: Int = 0,
    val sunriseText: String = "",
    val sunsetText: String = ""
)

object WeatherCodeMapper {
    fun describe(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mainly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Light Drizzle"
        61, 63 -> "Rain"
        65 -> "Heavy Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Partly Cloudy"
    }
}

class WeatherRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("taskflow_weather_cache", Context.MODE_PRIVATE)
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(OpenMeteoResponse::class.java)

    private val api: OpenMeteoApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoApi::class.java)
    }

    private fun hasNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun fetchWeather(cityName: String): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        val city = IndianCities.findByName(cityName)
        if (!hasNetwork()) {
            val cached = loadCached(city)
            return@withContext if (cached != null) {
                Result.success(cached.copy(isFromCache = true))
            } else {
                Result.failure(Exception("No internet connection. Connect to load live weather for ${city.name}, ${city.state}."))
            }
        }
        try {
            val response = api.getForecast(latitude = city.lat, longitude = city.lon)
            saveCache(city.name, response)
            Result.success(mapSnapshot(city, response, System.currentTimeMillis(), false))
        } catch (e: Exception) {
            val cached = loadCached(city)
            if (cached != null) {
                Result.success(cached.copy(isFromCache = true))
            } else {
                Result.failure(Exception(e.localizedMessage ?: "Unable to fetch weather for ${city.name}."))
            }
        }
    }

    suspend fun fetchWeatherByCoords(
        lat: Double,
        lon: Double,
        cityLabel: String,
        stateLabel: String = "Current Location"
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        val virtualCity = IndianCity(cityLabel, stateLabel, lat, lon)
        if (!hasNetwork()) {
            return@withContext Result.failure(Exception("No internet connection for live GPS weather."))
        }
        try {
            val response = api.getForecast(latitude = lat, longitude = lon, timezone = "auto")
            saveCache(virtualCity.name, response)
            Result.success(mapSnapshot(virtualCity, response, System.currentTimeMillis(), false))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Unable to fetch local weather."))
        }
    }

    private fun saveCache(cityName: String, response: OpenMeteoResponse) {
        try {
            val json = adapter.toJson(response)
            prefs.edit()
                .putString("json_$cityName", json)
                .putLong("time_$cityName", System.currentTimeMillis())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadCached(city: IndianCity): WeatherSnapshot? {
        return try {
            val json = prefs.getString("json_${city.name}", null) ?: return null
            val ts = prefs.getLong("time_${city.name}", System.currentTimeMillis())
            val dto = adapter.fromJson(json) ?: return null
            mapSnapshot(city, dto, ts, true)
        } catch (_: Exception) {
            null
        }
    }

    private fun friendlyDayLabel(isoDate: String, idx: Int): String {
        if (idx == 0) return "Today"
        if (idx == 1) return "Tmrw"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }
            val parsed: Date = parser.parse(isoDate) ?: return isoDate.takeLast(5)
            SimpleDateFormat("EEE", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }.format(parsed)
        } catch (_: Exception) {
            isoDate.takeLast(5)
        }
    }

    private fun mapSnapshot(
        city: IndianCity,
        dto: OpenMeteoResponse,
        timestamp: Long,
        fromCache: Boolean
    ): WeatherSnapshot {
        val current = dto.current ?: CurrentWeatherDto()

        // Start hourly strip at the current IST hour instead of 00:00
        val currentHourPrefix = current.time?.take(13)
            ?: SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }.format(Date(timestamp))

        val hourlyItems = dto.hourly?.let { h ->
            val maxLen = minOf(h.time.size, h.temperatures.size, h.weatherCodes.size)
            val startIdx = h.time.indexOfFirst { it.startsWith(currentHourPrefix) }.takeIf { it >= 0 } ?: 0
            val endIdx = minOf(maxLen, startIdx + 24)
            (startIdx until endIdx).mapIndexed { offset, idx ->
                val rawTime = h.time[idx]
                val hourLabel = if (offset == 0) "Now" else rawTime.substringAfter("T", rawTime).take(5)
                HourlyForecastItem(
                    label = hourLabel,
                    tempC = Math.round(h.temperatures[idx]).toInt(),
                    weatherCode = h.weatherCodes[idx],
                    rainChancePercent = h.precipProbs?.getOrNull(idx) ?: 0
                )
            }
        }.orEmpty()

        val dailyItems = dto.daily?.let { d ->
            val count = minOf(d.time.size, d.maxTemps.size, d.minTemps.size, d.weatherCodes.size)
            (0 until count).map { idx ->
                val code = d.weatherCodes[idx]
                DailyForecastItem(
                    dayLabel = friendlyDayLabel(d.time[idx], idx),
                    weatherCode = code,
                    condition = WeatherCodeMapper.describe(code),
                    minC = Math.round(d.minTemps[idx]).toInt(),
                    maxC = Math.round(d.maxTemps[idx]).toInt(),
                    rainChancePercent = d.precipProbMax?.getOrNull(idx) ?: 0
                )
            }
        }.orEmpty()

        val sunrise = dto.daily?.sunrise?.firstOrNull()?.substringAfter("T", "")?.take(5).orEmpty()
        val sunset = dto.daily?.sunset?.firstOrNull()?.substringAfter("T", "")?.take(5).orEmpty()

        return WeatherSnapshot(
            cityName = city.name,
            stateName = city.state,
            tempC = Math.round(current.temperature2m).toInt(),
            feelsLikeC = Math.round(current.feelsLike).toInt(),
            humidityPercent = current.humidity,
            windKmh = Math.round(current.windSpeed).toInt(),
            weatherCode = current.weatherCode,
            conditionLabel = WeatherCodeMapper.describe(current.weatherCode),
            isDay = current.isDay == 1,
            hourly = hourlyItems,
            daily = dailyItems,
            updatedAtMillis = timestamp,
            isFromCache = fromCache,
            rainChanceTodayPercent = dto.daily?.precipProbMax?.firstOrNull() ?: 0,
            uvIndexMax = Math.round(dto.daily?.uvIndexMax?.firstOrNull() ?: 0.0).toInt(),
            sunriseText = sunrise,
            sunsetText = sunset
        )
    }
}
