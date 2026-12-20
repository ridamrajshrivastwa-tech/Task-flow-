package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarEventEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.weather.IndianCities
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.weatherIconForCode
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils
import com.example.viewmodel.WeatherUiState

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
                IconButton(
                    onClick = { showCityPicker = true },
                    modifier = Modifier.testTag("weather_pick_city_top")
                ) {
                    Icon(Icons.Rounded.LocationCity, contentDescription = "Select Indian state or city", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("weather_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh weather", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedButton(
                    onClick = { showCityPicker = true },
                    modifier = Modifier.fillMaxWidth().testTag("weather_change_state_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${currentCity.name}, ${currentCity.state}  •  Change",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when (weatherState) {
                is WeatherUiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(10.dp))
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
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(DeepNavy, RoyalBlue, ElectricBlue, SkyBlue)
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(28.dp)
                                )
                                .padding(22.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = if (s.isFromCache) "Offline cached" else "Live Open-Meteo",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = currentCity.region,
                                        color = Color.White.copy(alpha = 0.85f),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.cityName, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(s.stateName, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.88f))
                                        Spacer(Modifier.height(8.dp))
                                        Text("${s.tempC}°C", style = MaterialTheme.typography.displayLarge, color = Color.White)
                                        Text(s.conditionLabel, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.92f))
                                    }
                                    Icon(
                                        imageVector = weatherIconForCode(s.weatherCode, s.isDay),
                                        contentDescription = s.conditionLabel,
                                        tint = Color.White,
                                        modifier = Modifier.size(78.dp)
                                    )
                                }
                                Spacer(Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    WeatherMetric("Feels", "${s.feelsLikeC}°C", Icons.Rounded.Thermostat)
                                    WeatherMetric("Humidity", "${s.humidityPercent}%", Icons.Rounded.WaterDrop)
                                    WeatherMetric("Wind", "${s.windKmh} km/h", Icons.Rounded.Air)
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    WeatherMetric("Rain", "${s.rainChanceTodayPercent}%", Icons.Rounded.WaterDrop)
                                    WeatherMetric("UV Max", "${s.uvIndexMax}", Icons.Rounded.WbSunny)
                                    if (s.sunriseText.isNotBlank() && s.sunsetText.isNotBlank()) {
                                        WeatherMetric("Sun", "${s.sunriseText}/${s.sunsetText}", Icons.Rounded.WbTwilight)
                                    } else {
                                        Spacer(Modifier.width(72.dp))
                                    }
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
                            Text("Hourly Forecast", style = MaterialTheme.typography.titleLarge)
                            Text("IST • Next 24h", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            s.hourly.forEach { h ->
                                val isNow = h.label == "Now"
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isNow) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    tonalElevation = if (isNow) 3.dp else 1.dp,
                                    shadowElevation = if (isNow) 2.dp else 0.dp,
                                    modifier = Modifier
                                        .width(78.dp)
                                        .then(
                                            if (isNow) Modifier.border(
                                                1.5.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                                RoundedCornerShape(18.dp)
                                            ) else Modifier
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = h.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Icon(
                                            weatherIconForCode(h.weatherCode, true),
                                            contentDescription = null,
                                            tint = if (isNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text("${h.tempC}°", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        if (h.rainChancePercent > 0) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = "${h.rainChancePercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SkyBlue
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Text("7-Day Forecast", style = MaterialTheme.typography.titleLarge) }
                    items(s.daily) { d ->
                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = d.dayLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (d.dayLabel == "Today") FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.width(62.dp)
                                )
                                Icon(
                                    weatherIconForCode(d.weatherCode, true),
                                    contentDescription = d.condition,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = d.condition,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (d.rainChancePercent > 0) {
                                        Text(
                                            text = "Rain ${d.rainChancePercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SkyBlue
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${d.minC}° / ${d.maxC}°",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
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
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(380.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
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
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = city.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (city.isUnionTerritory) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            color = SkyBlue.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "UT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RoyalBlue,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${city.state} • ${city.region}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isActive) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(22.dp)
                                )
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
private fun WeatherMetric(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = CircleShape,
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(6.dp))
        Column {
            Text(value, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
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

    val matchedReminders = remember(reminders, q, typeFilter) {
        if (typeFilter != "ALL" && typeFilter != "REMINDERS") emptyList()
        else if (q.isEmpty()) reminders.take(4)
        else reminders.filter { it.title.contains(q, true) || it.description.contains(q, true) || it.category.contains(q, true) }
    }
    val matchedTasks = remember(tasks, q, typeFilter) {
        if (typeFilter != "ALL" && typeFilter != "TASKS") emptyList()
        else if (q.isEmpty()) tasks.take(4)
        else tasks.filter { it.title.contains(q, true) || it.category.contains(q, true) || it.description.contains(q, true) }
    }
    val matchedNotes = remember(notes, q, typeFilter) {
        if (typeFilter != "ALL" && typeFilter != "NOTES") emptyList()
        else if (q.isEmpty()) notes.take(4)
        else notes.filter { it.title.contains(q, true) || it.content.contains(q, true) || it.category.contains(q, true) }
    }
    val matchedEvents = remember(events, q, typeFilter) {
        if (typeFilter != "ALL" && typeFilter != "EVENTS") emptyList()
        else if (q.isEmpty()) events.take(4)
        else events.filter { it.title.contains(q, true) || it.description.contains(q, true) || it.dateKey.contains(q, true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(title = "Smart Search", subtitle = "Reminders, tasks, notes & events", onBack = onBack)
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search anything in TaskFlow...") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All", "REMINDERS" to "Reminders", "TASKS" to "Tasks", "NOTES" to "Notes", "EVENTS" to "Events").forEach { (k, label) ->
                    FilterChip(
                        selected = typeFilter == k,
                        onClick = { typeFilter = k },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (matchedReminders.isEmpty() && matchedTasks.isEmpty() && matchedNotes.isEmpty() && matchedEvents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Search,
                            title = "No matches found",
                            subtitle = "Try searching with another keyword or filter."
                        )
                    }
                }
                if (matchedReminders.isNotEmpty()) {
                    item { Text("Reminders", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
                    items(matchedReminders) { r ->
                        StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.REMINDERS) }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(r.title, style = MaterialTheme.typography.titleSmall)
                                    Text(TimeUtils.formatShortDateTime(r.triggerAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                if (matchedTasks.isNotEmpty()) {
                    item { Text("Tasks", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
                    items(matchedTasks) { t ->
                        StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.TASKS) }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = SuccessEmerald)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall)
                                    Text(t.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                if (matchedNotes.isNotEmpty()) {
                    item { Text("Notes", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
                    items(matchedNotes) { n ->
                        StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.NOTES) }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = Color(0xFF4F46E5))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                                    Text(n.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                if (matchedEvents.isNotEmpty()) {
                    item { Text("Events", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
                    items(matchedEvents) { e ->
                        StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.CALENDAR) }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = SkyBlue)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(e.title, style = MaterialTheme.typography.titleSmall)
                                    Text(e.dateKey, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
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

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(title = "Productivity Reports", subtitle = "Weekly, monthly, habits & focus insights", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Tasks Overview", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Total Tasks", totalTasks.toString(), ElectricBlue, Modifier.weight(1f))
                    KpiCard("Completed", completedTasks.toString(), SuccessEmerald, Modifier.weight(1f))
                    KpiCard("Pending", pendingTasks.toString(), WarningAmber, Modifier.weight(1f))
                }
            }

            item {
                Text("Reminders Overview", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Total Alerts", totalReminders.toString(), ElectricBlue, Modifier.weight(1f))
                    KpiCard("Done", completedReminders.toString(), SuccessEmerald, Modifier.weight(1f))
                    KpiCard("Upcoming", pendingReminders.toString(), WarningAmber, Modifier.weight(1f))
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Focus Statistics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${focusSessions.size} sessions completed • $todayFocusMinutes min today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                "${totalFocusMinutes}m",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Weekly Activity", style = MaterialTheme.typography.titleLarge)
                        Text("Completed tasks & reminders over the last 7 days", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(18.dp))
                        val barBg = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                            val slotWidth = size.width / 7f
                            val barWidth = slotWidth * 0.52f
                            weeklyCounts.forEachIndexed { idx, value ->
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = barBg,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                                val barH = if (value == 0) 10f else (value.toFloat() / maxBar.toFloat()) * size.height
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(SkyBlue, ElectricBlue)),
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            last7Keys.forEachIndexed { idx, key ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(TimeUtils.formatDayLetter(key), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(weeklyCounts[idx].toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                            val track = MaterialTheme.colorScheme.outlineVariant
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(track, 0f, 360f, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                                drawArc(ElectricBlue, -90f, 360f * monthlyGoalRatio, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                            }
                            Text("${(monthlyGoalRatio * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Monthly Completion", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(4.dp))
                            Text("$monthCompleted items completed in the last 30 days.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { Text("Habit Progress (Last 30 Days)", style = MaterialTheme.typography.titleLarge) }
            if (habits.isEmpty()) {
                item {
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Create habits in the Habit Tracker to see progress charts here.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(habits, key = { it.id }) { h ->
                    val doneDays = habitLogs.count { it.habitId == h.id && it.completed && it.dateKey in last30Keys }
                    val ratio = doneDays / 30f
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(h.name, style = MaterialTheme.typography.titleSmall)
                                Text("$doneDays/30 days", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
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
    StyledCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
