package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CalendarEventEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.weather.IndianCities
import com.example.ui.components.AccentBadge
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.weatherIconForCode
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.taskFlowHeroGradient
import com.example.util.TimeUtils
import com.example.viewmodel.WeatherUiState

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    selectedCity: String,
    weatherState: WeatherUiState,
    onSelectCity: (String) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    var showCityPicker by remember { mutableStateOf(false) }
    val currentCity = remember(selectedCity) { IndianCities.findByName(selectedCity) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "India Weather",
            subtitle = "All 28 States & 8 UTs • Open-Meteo Live",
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
                OutlinedButton(
                    onClick = { showCityPicker = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("weather_change_state_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${currentCity.name}, ${currentCity.state}  •  Change Location",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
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
        SubScreenTopBar(title = "Smart Search", subtitle = "Find anything across TaskFlow", onBack = onBack)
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

@Composable
fun ReportsScreen(
    tasks: List<TaskEntity>,
    reminders: List<ReminderEntity>,
    habits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    onBack: () -> Unit,
    focusSessions: List<FocusSessionEntity> = emptyList()
) {
    val totalTasks = tasks.size
    val completedTasks = tasks.count { it.isCompleted }
    val pendingTasks = totalTasks - completedTasks
    val totalReminders = reminders.size
    val completedReminders = reminders.count { it.isCompleted }
    val pendingReminders = totalReminders - completedReminders
    val todayKey = remember { TimeUtils.todayDateKey() }
    val totalFocusMinutes = remember(focusSessions) { focusSessions.sumOf { it.durationMinutes } }
    val todayFocusMinutes = remember(focusSessions, todayKey) {
        focusSessions.filter { TimeUtils.formatDateKey(it.completedAtMillis) == todayKey }.sumOf { it.durationMinutes }
    }
    val last7Keys = remember { TimeUtils.lastNDaysKeys(7) }
    val last30Keys = remember { TimeUtils.lastNDaysKeys(30) }

    val weeklyCounts = remember(tasks, reminders, last7Keys) {
        last7Keys.map { dayKey ->
            tasks.count { it.completedAtMillis != null && TimeUtils.formatDateKey(it.completedAtMillis) == dayKey } +
                reminders.count { it.completedAtMillis != null && TimeUtils.formatDateKey(it.completedAtMillis) == dayKey }
        }
    }
    val maxBar = (weeklyCounts.maxOrNull() ?: 1).coerceAtLeast(1)

    val monthCompleted = tasks.count { it.completedAtMillis != null && TimeUtils.formatDateKey(it.completedAtMillis) in last30Keys } +
        reminders.count { it.completedAtMillis != null && TimeUtils.formatDateKey(it.completedAtMillis) in last30Keys }
    val monthlyGoalRatio = (tasks.size + reminders.size).let { total ->
        if (total == 0) 0f else (completedTasks + completedReminders).toFloat() / total.toFloat()
    }
    val scorePercent = (monthlyGoalRatio * 100).toInt()
    val tierLabel = when {
        scorePercent >= 80 -> "Unstoppable"
        scorePercent >= 50 -> "Momentum"
        scorePercent >= 20 -> "Rising"
        else -> "Getting Started"
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(title = "Productivity Reports", subtitle = "Weekly insights & achievements", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Executive Score Hero Card
            item {
                GradientHeroCard(colors = taskFlowHeroGradient()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedProgressRing(
                            progress = monthlyGoalRatio,
                            size = 92.dp,
                            strokeWidth = 10.dp,
                            activeColor = Color.White,
                            trackColor = Color.White.copy(alpha = 0.22f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$scorePercent%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Score", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(color = Color.White.copy(alpha = 0.18f), shape = CircleShape) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tierLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Monthly Completion", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("$monthCompleted completed in the last 30 days", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                }
            }

            item {
                Text("Tasks Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Total", totalTasks.toString(), ElectricBlue, Modifier.weight(1f))
                    KpiCard("Completed", completedTasks.toString(), SuccessEmerald, Modifier.weight(1f))
                    KpiCard("Pending", pendingTasks.toString(), WarningAmber, Modifier.weight(1f))
                }
            }

            item {
                Text("Reminders Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Alerts", totalReminders.toString(), CyanAccent, Modifier.weight(1f))
                    KpiCard("Done", completedReminders.toString(), SuccessEmerald, Modifier.weight(1f))
                    KpiCard("Upcoming", pendingReminders.toString(), WarningAmber, Modifier.weight(1f))
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(IndigoAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Focus Statistics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${focusSessions.size} sessions • $todayFocusMinutes min today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        AccentBadge("${totalFocusMinutes}m total", IndigoAccent)
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Weekly Activity", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Completed tasks & reminders over the last 7 days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(18.dp))
                        val barBg = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            val slotWidth = size.width / 7f
                            val barWidth = slotWidth * 0.5f
                            weeklyCounts.forEachIndexed { idx, value ->
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = barBg,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                                val barH = if (value == 0) 12f else (value.toFloat() / maxBar.toFloat()) * size.height
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(SkyBlue, ElectricBlue, RoyalBlue)),
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            last7Keys.forEachIndexed { idx, key ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(TimeUtils.formatDayLetter(key), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(weeklyCounts[idx].toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            item { Text("Habit Progress (Last 30 Days)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (habits.isEmpty()) {
                item {
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Create habits in the Habit Tracker to see progress bars here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(habits, key = { it.id }) { h ->
                    val doneDays = habitLogs.count { it.habitId == h.id && it.completed && it.dateKey in last30Keys }
                    val ratio = doneDays / 30f
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(h.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                AccentBadge("$doneDays/30 days", SuccessEmerald)
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = SuccessEmerald,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    StyledCard(modifier = modifier, borderColor = color.copy(alpha = 0.25f)) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
