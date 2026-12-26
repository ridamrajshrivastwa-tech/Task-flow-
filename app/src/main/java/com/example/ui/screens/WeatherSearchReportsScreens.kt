package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.CalendarEventEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.weather.IndianCities
import com.example.ui.components.AccentBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.weatherIconForCode
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils
import com.example.viewmodel.WeatherUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private fun weatherGradientFor(code: Int, isDay: Boolean): List<Color> {
    if (!isDay) return listOf(Color(0xFF7C8AF2), Color(0xFFA78BFA), Color(0xFF7DD3FC))
    return when (code) {
        0, 1 -> listOf(Color(0xFF38BDF8), Color(0xFF60A5FA), Color(0xFF67E8F9))
        2 -> listOf(Color(0xFF3B82F6), Color(0xFF60A5FA), Color(0xFFBAE6FD))
        3, 45, 48 -> listOf(Color(0xFF60A5FA), Color(0xFF93C5FD), Color(0xFFC4B5FD))
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> listOf(Color(0xFF2B7CE9), Color(0xFF38BDF8), Color(0xFF67E8F9))
        95, 96, 99 -> listOf(Color(0xFF7C8AF2), Color(0xFF8B5CF6), Color(0xFFF472B6))
        else -> listOf(ElectricBlue, SkyBlue, Color(0xFF67E8F9))
    }
}

@SuppressLint("MissingPermission")
private suspend fun resolveDeviceLocation(context: Context): Triple<Double, Double, Pair<String, String>>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var best: Location? = null
            for (p in providers) {
                val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
                if (best == null || loc.time > best.time) best = loc
            }
            val location = best ?: return@withContext null
            var cityLabel = "Current Location"
            var stateLabel = "GPS"
            runCatching {
                @Suppress("DEPRECATION")
                val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(location.latitude, location.longitude, 1)
                val first = addresses?.firstOrNull()
                if (first != null) {
                    cityLabel = first.locality ?: first.subAdminArea ?: first.adminArea ?: "Current Location"
                    stateLabel = first.adminArea ?: first.countryName ?: "GPS"
                }
            }
            Triple(location.latitude, location.longitude, cityLabel to stateLabel)
        }.getOrNull()
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    selectedCity: String,
    weatherState: WeatherUiState,
    onSelectCity: (String) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onUseCurrentLocation: (Double, Double, String, String) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCityPicker by remember { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }
    val currentCity = remember(selectedCity) { IndianCities.findByName(selectedCity) }

    fun fetchCurrentGps() {
        locating = true
        scope.launch {
            val result = resolveDeviceLocation(context)
            locating = false
            if (result != null) {
                onUseCurrentLocation(result.first, result.second, result.third.first, result.third.second)
            } else {
                Toast.makeText(context, "Could not detect GPS location yet. Please select a city.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentGps()
        } else {
            Toast.makeText(context, "Location permission denied. Choose a city manually.", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestCurrentLocation() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchCurrentGps()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Live Weather",
            subtitle = "GPS + 28 States & 8 UTs • Open-Meteo",
            onBack = onBack,
            actions = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(
                        onClick = { showCityPicker = true },
                        modifier = Modifier.testTag("weather_pick_city_top")
                    ) {
                        Icon(Icons.Rounded.LocationCity, contentDescription = "Select Indian state or city", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("weather_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh weather", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCityPicker = true },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("weather_change_state_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = currentCity.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = ::requestCurrentLocation,
                        enabled = !locating,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(48.dp).testTag("weather_use_gps_button")
                    ) {
                        if (locating) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = "Use my location", modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Use My Location", maxLines = 1, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            when (weatherState) {
                is WeatherUiState.Loading -> {
                    item {
                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    "Fetching live forecast for ${currentCity.name}...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is WeatherUiState.Error -> {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.CloudOff,
                            title = "Weather unavailable",
                            subtitle = weatherState.message,
                            buttonLabel = "Retry",
                            onButtonClick = onRefresh
                        )
                    }
                }
                is WeatherUiState.Success -> {
                    val s = weatherState.snapshot
                    val weekMin = s.daily.minOfOrNull { it.minC } ?: 0
                    val weekMax = s.daily.maxOfOrNull { it.maxC } ?: (weekMin + 1)
                    val weekSpan = (weekMax - weekMin).coerceAtLeast(1).toFloat()
                    val alertMessage = when {
                        s.weatherCode >= 95 -> "Thunderstorm Alert: Lightning & heavy rain possible nearby. Stay indoors and plan travel carefully."
                        s.weatherCode == 65 || s.weatherCode == 82 -> "Heavy Rain Alert: Intense rainfall expected today. Carry rain gear and allow extra travel time."
                        s.tempC >= 39 -> "Heat Alert: Very high temperature (${s.tempC}°C). Stay hydrated and avoid midday sun."
                        s.windKmh >= 40 -> "High Wind Alert: Strong gusts (${s.windKmh} km/h). Secure loose outdoor items."
                        else -> null
                    }

                    if (alertMessage != null) {
                        item {
                            Surface(
                                color = WarningAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().testTag("weather_alert_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Warning, contentDescription = "Weather alert", tint = WarningAmber, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text("Weather Advisory", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(alertMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GradientHeroCard(
                            colors = weatherGradientFor(s.weatherCode, s.isDay),
                            cornerRadius = 30.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(color = Color.White.copy(alpha = 0.18f), shape = CircleShape) {
                                        Text(
                                            text = if (s.isFromCache) "Offline Cached" else "Live Open-Meteo",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = currentCity.region,
                                        color = Color.White.copy(alpha = 0.85f),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.cityName, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(s.stateName, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.88f))
                                        Spacer(Modifier.height(8.dp))
                                        Text("${s.tempC}°", fontSize = 58.sp, fontWeight = FontWeight.Bold, color = Color.White, lineHeight = 62.sp)
                                        Text(s.conditionLabel, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.92f))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(96.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = weatherIconForCode(s.weatherCode, s.isDay),
                                            contentDescription = s.conditionLabel,
                                            tint = Color.White,
                                            modifier = Modifier.size(58.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(20.dp))
                                // Glass Metric Grid
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WeatherGlassTile("Feels", "${s.feelsLikeC}°C", Icons.Rounded.Thermostat, Modifier.weight(1f))
                                    WeatherGlassTile("Humidity", "${s.humidityPercent}%", Icons.Rounded.WaterDrop, Modifier.weight(1f))
                                    WeatherGlassTile("Wind", "${s.windKmh} km/h", Icons.Rounded.Air, Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WeatherGlassTile("Rain", "${s.rainChanceTodayPercent}%", Icons.Rounded.WaterDrop, Modifier.weight(1f))
                                    WeatherGlassTile("UV Max", "${s.uvIndexMax}", Icons.Rounded.WbSunny, Modifier.weight(1f))
                                    WeatherGlassTile(
                                        label = "Sun",
                                        value = if (s.sunriseText.isNotBlank() && s.sunsetText.isNotBlank()) "${s.sunriseText}" else "—",
                                        icon = Icons.Rounded.WbTwilight,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hourly Forecast", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            AccentBadge("IST • 24h", ElectricBlue)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            s.hourly.forEach { h ->
                                val isNow = h.label == "Now"
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (isNow) ElectricBlue else MaterialTheme.colorScheme.surface,
                                    border = if (isNow) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = if (isNow) 4.dp else 1.dp,
                                    modifier = Modifier.width(78.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = h.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isNow) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Icon(
                                            weatherIconForCode(h.weatherCode, true),
                                            contentDescription = null,
                                            tint = if (isNow) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "${h.tempC}°",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isNow) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (h.rainChancePercent > 0) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                "${h.rainChancePercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isNow) Color.White.copy(alpha = 0.9f) else SkyBlue
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Text("7-Day Outlook", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                    items(s.daily) { d ->
                        val startFrac = ((d.minC - weekMin) / weekSpan).coerceIn(0f, 1f)
                        val endFrac = ((d.maxC - weekMin) / weekSpan).coerceIn(startFrac + 0.08f, 1f)

                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = d.dayLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (d.dayLabel == "Today") FontWeight.Bold else FontWeight.SemiBold,
                                    modifier = Modifier.width(56.dp)
                                )
                                Icon(
                                    weatherIconForCode(d.weatherCode, true),
                                    contentDescription = d.condition,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(d.condition, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (d.rainChancePercent > 0) {
                                        Text("Rain ${d.rainChancePercent}%", style = MaterialTheme.typography.labelSmall, color = SkyBlue)
                                    }
                                }
                                Text("${d.minC}°", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(30.dp))
                                // Visual temperature range bar
                                val track = MaterialTheme.colorScheme.surfaceVariant
                                Canvas(modifier = Modifier.width(64.dp).height(6.dp)) {
                                    drawRoundRect(track, Offset.Zero, size, CornerRadius(10f, 10f))
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(listOf(SkyBlue, WarningAmber)),
                                        topLeft = Offset(size.width * startFrac, 0f),
                                        size = Size((size.width * (endFrac - startFrac)).coerceAtLeast(8f), size.height),
                                        cornerRadius = CornerRadius(10f, 10f)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("${d.maxC}°", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        IndianStateCityPickerSheet(
            selectedCity = selectedCity,
            onSelect = { city ->
                onSelectCity(city)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun WeatherGlassTile(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
            }
            Spacer(Modifier.height(3.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IndianStateCityPickerSheet(
    selectedCity: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("All") }

    val filtered = remember(searchQuery, selectedRegion) {
        val q = searchQuery.trim()
        IndianCities.list.filter { city ->
            val matchesRegion = selectedRegion == "All" ||
                (selectedRegion == "UTs" && city.isUnionTerritory) ||
                city.region == selectedRegion
            val matchesQuery = q.isEmpty() ||
                city.name.contains(q, ignoreCase = true) ||
                city.state.contains(q, ignoreCase = true) ||
                city.region.contains(q, ignoreCase = true)
            matchesRegion && matchesQuery
        }.sortedWith(compareBy({ it.state }, { it.name }))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Indian States & UTs", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "${filtered.size} locations • Covers all ${IndianCities.stateAndUtCount()} States & Union Territories",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search state, UT, or city...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("weather_state_search_input")
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IndianCities.regions.forEach { region ->
                    FilterChip(
                        selected = selectedRegion == region,
                        onClick = { selectedRegion = region },
                        label = { Text(region) },
                        modifier = Modifier.testTag("weather_region_$region")
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth().height(380.dp)) {
                if (filtered.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "No Indian state or city matches \"$searchQuery\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filtered, key = { "${it.state}_${it.name}" }) { city ->
                        val isActive = city.name.equals(selectedCity, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(city.name) }
                                .background(if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(city.name, style = MaterialTheme.typography.titleMedium, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium)
                                    if (city.isUnionTerritory) {
                                        Spacer(Modifier.width(6.dp))
                                        AccentBadge("UT", SkyBlue)
                                    }
                                }
                                Text("${city.state} • ${city.region}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isActive) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = ElectricBlue, modifier = Modifier.size(22.dp))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
fun SmartSearchScreen(
    reminders: List<ReminderEntity>,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    events: List<CalendarEventEntity>,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") }
    val q = query.trim()

    val allRem = remember(reminders, q) {
        if (q.isEmpty()) reminders.take(4)
        else reminders.filter { it.title.contains(q, true) || it.description.contains(q, true) || it.category.contains(q, true) }
    }
    val allTasks = remember(tasks, q) {
        if (q.isEmpty()) tasks.take(4)
        else tasks.filter { it.title.contains(q, true) || it.category.contains(q, true) || it.description.contains(q, true) }
    }
    val allNotes = remember(notes, q) {
        if (q.isEmpty()) notes.take(4)
        else notes.filter { it.title.contains(q, true) || it.content.contains(q, true) || it.category.contains(q, true) }
    }
    val allEvents = remember(events, q) {
        if (q.isEmpty()) events.take(4)
        else events.filter { it.title.contains(q, true) || it.description.contains(q, true) || it.dateKey.contains(q, true) }
    }

    val matchedReminders = if (typeFilter == "ALL" || typeFilter == "REMINDERS") allRem else emptyList()
    val matchedTasks = if (typeFilter == "ALL" || typeFilter == "TASKS") allTasks else emptyList()
    val matchedNotes = if (typeFilter == "ALL" || typeFilter == "NOTES") allNotes else emptyList()
    val matchedEvents = if (typeFilter == "ALL" || typeFilter == "EVENTS") allEvents else emptyList()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(title = "Smart Search", subtitle = "Find anything across RR REMINDER", onBack = onBack)
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                placeholder = { Text("Search reminders, tasks, notes, events...") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All (${allRem.size + allTasks.size + allNotes.size + allEvents.size})",
                    "REMINDERS" to "Reminders (${allRem.size})",
                    "TASKS" to "Tasks (${allTasks.size})",
                    "NOTES" to "Notes (${allNotes.size})",
                    "EVENTS" to "Events (${allEvents.size})"
                ).forEach { (k, label) ->
                    FilterChip(selected = typeFilter == k, onClick = { typeFilter = k }, label = { Text(label) })
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                if (matchedReminders.isEmpty() && matchedTasks.isEmpty() && matchedNotes.isEmpty() && matchedEvents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Search,
                            title = "No matches found",
                            subtitle = "Try searching with another keyword or switching filters."
                        )
                    }
                }
                if (matchedReminders.isNotEmpty()) {
                    item { Text("Reminders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ElectricBlue) }
                    items(matchedReminders) { r ->
                        SearchResultCard(r.title, TimeUtils.formatShortDateTime(r.triggerAtMillis), Icons.Rounded.NotificationsActive, ElectricBlue) {
                            onNavigate(TaskFlowRoutes.REMINDERS)
                        }
                    }
                }
                if (matchedTasks.isNotEmpty()) {
                    item { Text("Tasks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SuccessEmerald) }
                    items(matchedTasks) { t ->
                        SearchResultCard(t.title, t.category, Icons.Rounded.TaskAlt, SuccessEmerald) {
                            onNavigate(TaskFlowRoutes.TASKS)
                        }
                    }
                }
                if (matchedNotes.isNotEmpty()) {
                    item { Text("Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = VioletAccent) }
                    items(matchedNotes) { n ->
                        SearchResultCard(n.title, n.category, Icons.Rounded.EditNote, VioletAccent) {
                            onNavigate(TaskFlowRoutes.NOTES)
                        }
                    }
                }
                if (matchedEvents.isNotEmpty()) {
                    item { Text("Events", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SkyBlue) }
                    items(matchedEvents) { e ->
                        SearchResultCard(e.title, e.dateKey, Icons.Rounded.CalendarMonth, SkyBlue) {
                            onNavigate(TaskFlowRoutes.CALENDAR)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    StyledCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
