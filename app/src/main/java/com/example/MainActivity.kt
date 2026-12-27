package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.data.local.BrahmastraCodec
import com.example.notifications.NotificationHelper
import com.example.ui.components.AlarmEditorSheet
import com.example.ui.components.CreateType
import com.example.ui.components.EventEditorSheet
import com.example.ui.components.NoteEditorSheet
import com.example.ui.components.QuickAddMenuSheet
import com.example.ui.components.ReminderEditorSheet
import com.example.ui.components.RrAppBackground
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.TaskFlowBottomBar
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.screens.AccountSettingsScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.AppLockGateOverlay
import com.example.ui.screens.AppLockSettingsScreen
import com.example.ui.screens.AppsHubScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.HabitTrackerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MeditationScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.TimerStopwatchScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.screens.WorldClockScreen
import com.example.ui.theme.CloudBackground
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.TaskFlowTheme
import com.example.ui.theme.isTaskFlowDark
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.TaskFlowViewModel
import com.example.viewmodel.WeatherViewModel
import com.example.widgets.EXTRA_WIDGET_ROUTE
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check safely if Firebase is present (for AI Logic)
        configureAppCheck(this, intent)

        NotificationHelper.ensureChannels(this)
        enableEdgeToEdge()

        setContent {
            val mainVm: TaskFlowViewModel = viewModel()
            val weatherVm: WeatherViewModel = viewModel()
            val aiVm = remember(mainVm) { AiAssistantViewModel(mainVm) }
            val prefs by mainVm.preferences.collectAsStateWithLifecycle()

            // Run fully local without any login screen or unauthenticated Firestore listeners
            LaunchedEffect(Unit) {
                mainVm.stopCloudSync()
            }

            LaunchedEffect(prefs.selectedWeatherCity) {
                weatherVm.loadCity(prefs.selectedWeatherCity)
            }

            val initialWidgetRoute = remember { intent?.getStringExtra(EXTRA_WIDGET_ROUTE) }

            val appLockActive = prefs.appLockEnabled && prefs.appLockPinHash.isNotBlank()
            var initialLockCheckDone by rememberSaveable { mutableStateOf(false) }
            var isAppLocked by rememberSaveable { mutableStateOf(false) }
            var backgroundedAtMs by rememberSaveable { mutableLongStateOf(0L) }

            LaunchedEffect(Unit) {
                if (!initialLockCheckDone) {
                    val savedPrefs = mainVm.preferencesRepo.preferences.first()
                    if (savedPrefs.appLockEnabled && savedPrefs.appLockPinHash.isNotBlank()) {
                        isAppLocked = true
                    }
                    initialLockCheckDone = true
                }
            }

            LaunchedEffect(appLockActive, prefs.appLockHideRecents) {
                if (appLockActive && prefs.appLockHideRecents) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, appLockActive, prefs.appLockTimeoutSeconds) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            backgroundedAtMs = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            if (appLockActive && backgroundedAtMs > 0L) {
                                val elapsedMs = System.currentTimeMillis() - backgroundedAtMs
                                if (elapsedMs >= prefs.appLockTimeoutSeconds * 1000L) {
                                    isAppLocked = true
                                }
                            }
                            backgroundedAtMs = 0L
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val isDark = isTaskFlowDark(prefs.themeMode)
            TaskFlowTheme(
                themeMode = prefs.themeMode,
                accentKey = prefs.accentKey,
                cardStyle = prefs.cardStyle,
                backgroundStyle = prefs.backgroundStyle,
                iconStyle = prefs.iconStyle,
                fontScale = prefs.fontScale,
                backgroundDimAlpha = prefs.backgroundDimAlpha
            ) {
                var splashDone by remember { mutableStateOf(!initialWidgetRoute.isNullOrBlank()) }

                RrAppBackground(
                    backgroundStyle = prefs.backgroundStyle,
                    customBackgroundVersion = prefs.customBackgroundVersion,
                    dimAlpha = prefs.backgroundDimAlpha,
                    isDark = isDark,
                    fallbackColor = if (isDark) MidnightCanvas else CloudBackground
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Crossfade(
                            targetState = when {
                                !splashDone -> "SPLASH"
                                !prefs.hasCompletedOnboarding -> "ONBOARDING"
                                else -> "MAIN"
                            },
                            label = "rootStage"
                        ) { stage ->
                            when (stage) {
                                "SPLASH" -> SplashScreen(onFinished = { splashDone = true })
                                "ONBOARDING" -> OnboardingScreen(onComplete = { name -> mainVm.completeOnboarding(name) })
                                else -> TaskFlowAppHost(
                                    mainVm = mainVm,
                                    weatherVm = weatherVm,
                                    aiVm = aiVm,
                                    initialRoute = initialWidgetRoute,
                                    appLockEnabled = appLockActive,
                                    onLockNow = {
                                        if (appLockActive) {
                                            isAppLocked = true
                                        }
                                    }
                                )
                            }
                        }

                        if (splashDone && appLockActive && isAppLocked) {
                            AppLockGateOverlay(
                                storedPinHash = prefs.appLockPinHash,
                                onUnlocked = { isAppLocked = false },
                                onMoveToBackground = { moveTaskToBack(true) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskFlowAppHost(
    mainVm: TaskFlowViewModel,
    weatherVm: WeatherViewModel,
    aiVm: AiAssistantViewModel,
    initialRoute: String? = null,
    appLockEnabled: Boolean = false,
    onLockNow: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: TaskFlowRoutes.HOME

    val prefs by mainVm.preferences.collectAsStateWithLifecycle()
    val reminders by mainVm.reminders.collectAsStateWithLifecycle()
    val tasks by mainVm.tasks.collectAsStateWithLifecycle()
    val alarms by mainVm.alarms.collectAsStateWithLifecycle()
    val events by mainVm.events.collectAsStateWithLifecycle()
    val notes by mainVm.notes.collectAsStateWithLifecycle()
    val habits by mainVm.habits.collectAsStateWithLifecycle()
    val habitLogs by mainVm.habitLogs.collectAsStateWithLifecycle()
    val focusSessions by mainVm.focusSessions.collectAsStateWithLifecycle()
    val worldClocks by mainVm.worldClocks.collectAsStateWithLifecycle()
    val timerState by mainVm.timerState.collectAsStateWithLifecycle()
    val multiTimers by mainVm.multiTimers.collectAsStateWithLifecycle()
    val stopwatchState by mainVm.stopwatchState.collectAsStateWithLifecycle()
    val focusState by mainVm.focusState.collectAsStateWithLifecycle()
    val weatherState by weatherVm.state.collectAsStateWithLifecycle()
    val aiMessages by aiVm.messages.collectAsStateWithLifecycle()
    val aiUiState by aiVm.uiState.collectAsStateWithLifecycle()
    val pendingConfirm by aiVm.pendingConfirmation.collectAsStateWithLifecycle()
    val latestSpokenReply by aiVm.latestSpokenReply.collectAsStateWithLifecycle()

    val taskMetaMap = remember(prefs.taskMetaJson) { BrahmastraCodec.decodeTaskMetaMap(prefs.taskMetaJson) }
    val noteMetaMap = remember(prefs.noteMetaJson) { BrahmastraCodec.decodeNoteMetaMap(prefs.noteMetaJson) }
    val habitMetaMap = remember(prefs.habitMetaJson) { BrahmastraCodec.decodeHabitMetaMap(prefs.habitMetaJson) }
    val alarmHistory = remember(prefs.alarmHistoryJson) { BrahmastraCodec.decodeAlarmHistory(prefs.alarmHistoryJson) }
    val bedtimeSchedule = remember(prefs.bedtimeScheduleJson) { BrahmastraCodec.decodeBedtime(prefs.bedtimeScheduleJson) }

    var showQuickAdd by remember { mutableStateOf(false) }
    var activeCreator by remember { mutableStateOf<CreateType?>(null) }

    val topLevelRoutes = remember {
        setOf(
            TaskFlowRoutes.HOME,
            TaskFlowRoutes.APPS,
            TaskFlowRoutes.CALENDAR,
            TaskFlowRoutes.ASSISTANT,
            TaskFlowRoutes.PROFILE
        )
    }

    LaunchedEffect(initialRoute) {
        if (!initialRoute.isNullOrBlank() && initialRoute != TaskFlowRoutes.HOME) {
            runCatching { navController.navigate(initialRoute) }
        }
    }

    LaunchedEffect(reminders.size, tasks.size, alarms.count { it.isEnabled }, prefs.selectedWeatherCity, prefs.use24HourClock) {
        mainVm.refreshWidgets()
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(TaskFlowRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = TaskFlowRoutes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(animationSpec = tween(240)) + slideInHorizontally(animationSpec = tween(240)) { it / 16 }
            },
            exitTransition = {
                fadeOut(animationSpec = tween(200))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(220)) { -it / 18 }
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(200)) + slideOutHorizontally(animationSpec = tween(200)) { it / 16 }
            }
        ) {
            composable(TaskFlowRoutes.HOME) {
                HomeDashboardScreen(
                    prefs = prefs,
                    reminders = reminders,
                    tasks = tasks,
                    events = events,
                    weatherState = weatherState,
                    onNavigate = { route ->
                        if (route in topLevelRoutes) navigateTopLevel(route)
                        else navController.navigate(route)
                    },
                    onToggleReminder = mainVm::toggleReminder,
                    onToggleTask = mainVm::toggleTask,
                    alarms = alarms,
                    onToggleAlarm = mainVm::toggleAlarm,
                    timerState = timerState,
                    stopwatchState = stopwatchState,
                    focusState = focusState,
                    habits = habits,
                    habitLogs = habitLogs,
                    focusSessions = focusSessions,
                    notes = notes,
                    worldClocks = worldClocks,
                    onQuickAdd = { typeKey ->
                        activeCreator = when (typeKey) {
                            "TASK" -> CreateType.TASK
                            "NOTE" -> CreateType.NOTE
                            "ALARM" -> CreateType.ALARM
                            "REMINDER" -> CreateType.REMINDER
                            else -> null
                        }
                    },
                    appLockEnabled = appLockEnabled,
                    onLockNow = onLockNow
                )
            }
            composable(TaskFlowRoutes.APPS) {
                AppsHubScreen(
                    pendingRemindersCount = reminders.count { !it.isCompleted },
                    pendingTasksCount = tasks.count { !it.isCompleted },
                    activeAlarmsCount = alarms.count { it.isEnabled },
                    appLockEnabled = appLockEnabled,
                    onOpenTool = { route ->
                        if (route in topLevelRoutes) navigateTopLevel(route)
                        else navController.navigate(route)
                    },
                    showBackButton = false
                )
            }
            composable(TaskFlowRoutes.CALENDAR) {
                CalendarScreen(
                    events = events,
                    reminders = reminders,
                    onSaveEvent = mainVm::saveEvent,
                    onDeleteEvent = mainVm::deleteEvent
                )
            }
            composable(TaskFlowRoutes.ASSISTANT) {
                AiAssistantScreen(
                    messages = aiMessages,
                    uiState = aiUiState,
                    pendingConfirmation = pendingConfirm,
                    onSendCommand = { text ->
                        aiVm.sendCommand(
                            text = text,
                            heyReminderEnabled = prefs.heyReminderEnabled,
                            onStartTimerRequested = { navController.navigate(TaskFlowRoutes.TIMER_STOPWATCH) },
                            onStartMeditationRequested = { navController.navigate(TaskFlowRoutes.MEDITATION) },
                            onShowWeatherRequested = { navController.navigate(TaskFlowRoutes.WEATHER) },
                            onShowWeatherCity = { city ->
                                mainVm.setSelectedWeatherCity(city)
                                weatherVm.loadCity(city, forceRefresh = true)
                            },
                            onShowHabitsRequested = { navController.navigate(TaskFlowRoutes.HABITS) }
                        )
                    },
                    onConfirmAction = aiVm::confirmPendingAction,
                    onCancelAction = aiVm::cancelPendingAction,
                    onClearHistory = aiVm::clearHistory,
                    onDismissError = aiVm::dismissError,
                    language = prefs.language,
                    onLanguageChange = mainVm::setLanguage,
                    heyReminderEnabled = prefs.heyReminderEnabled,
                    onToggleHeyReminder = mainVm::setHeyReminderEnabled,
                    latestSpokenReply = latestSpokenReply,
                    onSpokenConsumed = aiVm::clearSpokenReply
                )
            }
            composable(TaskFlowRoutes.PROFILE) {
                ProfileAndSettingsScreen(
                    prefs = prefs,
                    totalCompleted = tasks.count { it.isCompleted } + reminders.count { it.isCompleted },
                    totalPending = tasks.count { !it.isCompleted } + reminders.count { !it.isCompleted },
                    onNavigate = { navController.navigate(it) },
                    onSetUserName = mainVm::setUserName,
                    onSetThemeMode = mainVm::setThemeMode,
                    onSetNotifications = mainVm::setNotificationsEnabled,
                    onSetVibration = mainVm::setVibrationEnabled,
                    onSetSoundKey = mainVm::setDefaultSoundKey,
                    onSetLanguage = mainVm::setLanguage,
                    onSetPrivacyHide = mainVm::setPrivacyHidePreviews,
                    onSetUse24HourClock = mainVm::setUse24HourClock,
                    onSetHeyReminderEnabled = mainVm::setHeyReminderEnabled,
                    onSetDefaultAlarmSound = mainVm::setDefaultAlarmSoundKey,
                    onSetDefaultTimerSound = mainVm::setDefaultTimerSoundKey,
                    onSetDefaultTimerMinutes = mainVm::setDefaultTimerMinutes
                )
            }
            composable(TaskFlowRoutes.TOOLS_HUB) {
                AppsHubScreen(
                    pendingRemindersCount = reminders.count { !it.isCompleted },
                    pendingTasksCount = tasks.count { !it.isCompleted },
                    activeAlarmsCount = alarms.count { it.isEnabled },
                    appLockEnabled = appLockEnabled,
                    onOpenTool = { route ->
                        if (route in topLevelRoutes) navigateTopLevel(route)
                        else navController.navigate(route)
                    },
                    showBackButton = true,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.MEDITATION) {
                MeditationScreen(
                    favoritesCsv = prefs.meditationFavoritesCsv,
                    onToggleFavorite = mainVm::toggleMeditationFavorite,
                    historyJson = prefs.meditationHistoryJson,
                    onSaveHistoryJson = mainVm::setMeditationHistoryJson,
                    onScheduleDailyReminder = { hour, minute ->
                        mainVm.attachReminderToItem(
                            title = "Daily Meditation",
                            description = "Take a calm moment to breathe & reset",
                            category = "Personal",
                            priority = "MEDIUM",
                            recurrence = "DAILY",
                            hour = hour,
                            minute = minute
                        )
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.REMINDERS) {
                RemindersScreen(
                    reminders = reminders,
                    defaultSound = prefs.defaultSoundKey,
                    use24HourClock = prefs.use24HourClock,
                    onSave = mainVm::saveReminder,
                    onToggleComplete = mainVm::toggleReminder,
                    onSnooze = mainVm::snoozeReminder,
                    onDelete = mainVm::deleteReminder,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.TASKS) {
                TasksScreen(
                    tasks = tasks,
                    taskMetaMap = taskMetaMap,
                    onSave = mainVm::saveTask,
                    onSaveWithMeta = mainVm::saveTaskWithMeta,
                    onUpdateTaskMeta = mainVm::updateTaskMeta,
                    onAttachReminder = { title, desc, cat, prio, rec ->
                        mainVm.attachReminderToItem(title, desc, cat, prio, rec)
                    },
                    onStartFocusForTask = { _ ->
                        mainVm.configureFocus("WORK", prefs.dailyFocusTargetMinutes.coerceIn(15, 60))
                        navController.navigate(TaskFlowRoutes.FOCUS)
                    },
                    onToggleComplete = mainVm::toggleTask,
                    onDelete = mainVm::deleteTask,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.ALARMS) {
                val smartWakeIds = remember(prefs.smartWakeAlarmIdsCsv) {
                    prefs.smartWakeAlarmIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
                }
                AlarmsScreen(
                    alarms = alarms,
                    smartWakeAlarmIds = smartWakeIds,
                    use24HourClock = prefs.use24HourClock,
                    alarmHistory = alarmHistory,
                    bedtimeSchedule = bedtimeSchedule,
                    onSaveBedtime = mainVm::saveBedtimeSchedule,
                    onClearAlarmHistory = mainVm::clearAlarmHistory,
                    onSave = mainVm::saveAlarm,
                    onSaveWithSmartWake = mainVm::saveAlarmWithSmartWake,
                    onToggle = mainVm::toggleAlarm,
                    onDelete = mainVm::deleteAlarm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.TIMER_STOPWATCH) {
                TimerStopwatchScreen(
                    timerState = timerState,
                    stopwatchState = stopwatchState,
                    onSetTimer = mainVm::setTimerDuration,
                    onToggleTimer = mainVm::startOrPauseTimer,
                    onResetTimer = mainVm::resetTimer,
                    onToggleStopwatch = mainVm::toggleStopwatch,
                    onLapStopwatch = mainVm::lapStopwatch,
                    onResetStopwatch = mainVm::resetStopwatch,
                    onBack = { navController.popBackStack() },
                    initialTab = "TIMER",
                    multiTimers = multiTimers,
                    onSetTimerSound = mainVm::setTimerSoundKey,
                    onToggleTimerRepeat = mainVm::toggleTimerRepeat,
                    onAddMultiTimer = mainVm::addMultiTimer,
                    onToggleMultiTimer = mainVm::toggleMultiTimer,
                    onResetMultiTimer = mainVm::resetMultiTimer,
                    onDeleteMultiTimer = mainVm::deleteMultiTimer
                )
            }
            composable(TaskFlowRoutes.STOPWATCH) {
                TimerStopwatchScreen(
                    timerState = timerState,
                    stopwatchState = stopwatchState,
                    onSetTimer = mainVm::setTimerDuration,
                    onToggleTimer = mainVm::startOrPauseTimer,
                    onResetTimer = mainVm::resetTimer,
                    onToggleStopwatch = mainVm::toggleStopwatch,
                    onLapStopwatch = mainVm::lapStopwatch,
                    onResetStopwatch = mainVm::resetStopwatch,
                    onBack = { navController.popBackStack() },
                    initialTab = "STOPWATCH",
                    multiTimers = multiTimers,
                    onSetTimerSound = mainVm::setTimerSoundKey,
                    onToggleTimerRepeat = mainVm::toggleTimerRepeat,
                    onAddMultiTimer = mainVm::addMultiTimer,
                    onToggleMultiTimer = mainVm::toggleMultiTimer,
                    onResetMultiTimer = mainVm::resetMultiTimer,
                    onDeleteMultiTimer = mainVm::deleteMultiTimer
                )
            }
            composable(TaskFlowRoutes.WORLD_CLOCK) {
                val favClockIds = remember(prefs.favoriteWorldClockIdsCsv) {
                    prefs.favoriteWorldClockIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
                }
                WorldClockScreen(
                    clocks = worldClocks,
                    favoriteClockIds = favClockIds,
                    use24HourClock = prefs.use24HourClock,
                    onToggleFavorite = mainVm::toggleFavoriteWorldClock,
                    onToggle24Hour = mainVm::setUse24HourClock,
                    onAddCity = mainVm::addWorldClock,
                    onDeleteCity = mainVm::deleteWorldClock,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.NOTES) {
                val lockedNoteIds = remember(prefs.lockedNoteIdsCsv) {
                    prefs.lockedNoteIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
                }
                NotesScreen(
                    notes = notes,
                    noteMetaMap = noteMetaMap,
                    privateNotePin = prefs.privateNotePin,
                    lockedNoteIds = lockedNoteIds,
                    onSetPrivatePin = mainVm::setPrivateNotePin,
                    onToggleNoteLock = mainVm::toggleLockedNote,
                    onSave = mainVm::saveNote,
                    onSaveWithMeta = mainVm::saveNoteWithMeta,
                    onUpdateNoteMeta = mainVm::updateNoteMeta,
                    onConvertNoteToTask = mainVm::convertNoteToTask,
                    onAttachReminder = { title, desc, cat ->
                        mainVm.attachReminderToItem(title, desc, cat)
                    },
                    onTogglePin = mainVm::toggleNotePin,
                    onDelete = mainVm::deleteNote,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.HABITS) {
                HabitTrackerScreen(
                    habits = habits,
                    logs = habitLogs,
                    habitMetaMap = habitMetaMap,
                    onSaveHabit = mainVm::saveHabit,
                    onSaveHabitWithMeta = mainVm::saveHabitWithMeta,
                    onAttachReminder = { title, desc ->
                        mainVm.attachReminderToItem(title = title, description = desc, category = "Health", recurrence = "DAILY")
                    },
                    onCreateTaskFromHabit = mainVm::createTaskFromHabit,
                    onDeleteHabit = mainVm::deleteHabit,
                    onToggleLog = mainVm::toggleHabitLog,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.FOCUS) {
                FocusModeScreen(
                    focusState = focusState,
                    sessions = focusSessions,
                    dailyTargetMinutes = prefs.dailyFocusTargetMinutes,
                    onSetDailyTarget = mainVm::setDailyFocusTargetMinutes,
                    onConfigure = mainVm::configureFocus,
                    onToggle = mainVm::toggleFocusTimer,
                    onReset = mainVm::resetFocusTimer,
                    onDeleteSession = mainVm::deleteFocusSession,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.WEATHER) {
                WeatherScreen(
                    selectedCity = prefs.selectedWeatherCity,
                    weatherState = weatherState,
                    onSelectCity = { city ->
                        mainVm.setSelectedWeatherCity(city)
                        weatherVm.loadCity(city, forceRefresh = true)
                    },
                    onRefresh = { weatherVm.loadCity(prefs.selectedWeatherCity, forceRefresh = true) },
                    onBack = { navController.popBackStack() },
                    onUseCurrentLocation = { lat, lon, city, state ->
                        mainVm.setSelectedWeatherCity(city)
                        weatherVm.loadByCoords(lat, lon, city, state)
                    }
                )
            }
            composable(TaskFlowRoutes.SEARCH) {
                SmartSearchScreen(
                    reminders = reminders,
                    tasks = tasks,
                    notes = notes,
                    events = events,
                    onNavigate = { route ->
                        if (route in topLevelRoutes) navigateTopLevel(route)
                        else navController.navigate(route)
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.THEME_STUDIO) {
                ThemeStudioScreen(
                    prefs = prefs,
                    onBack = { navController.popBackStack() },
                    onSetThemeMode = mainVm::setThemeMode,
                    onSetAccentKey = mainVm::setAccentKey,
                    onSetCardStyle = mainVm::setCardStyle,
                    onSetBackgroundStyle = mainVm::setBackgroundStyle,
                    onSetIconStyle = mainVm::setIconStyle,
                    onSetFontScale = mainVm::setFontScale,
                    onSetUse24HourClock = mainVm::setUse24HourClock,
                    onSetMyDaySectionsCsv = mainVm::setMyDaySectionsCsv,
                    onSetCustomBackgroundSelected = mainVm::setCustomBackgroundSelected,
                    onSetBackgroundDimAlpha = mainVm::setBackgroundDimAlpha
                )
            }
            composable(TaskFlowRoutes.ACCOUNT_SETTINGS) {
                AccountSettingsScreen(
                    prefs = prefs,
                    onSetUserName = mainVm::setUserName,
                    onClearLocalData = { mainVm.clearLocalDataBeforeSignOut() },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.APP_LOCK) {
                AppLockSettingsScreen(
                    prefs = prefs,
                    onSetAppLockEnabled = mainVm::setAppLockEnabled,
                    onSetAppLockPinHash = mainVm::setAppLockPinHash,
                    onSetAppLockTimeoutSeconds = mainVm::setAppLockTimeoutSeconds,
                    onSetAppLockHideRecents = mainVm::setAppLockHideRecents,
                    onLockNow = onLockNow,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        if (currentRoute in topLevelRoutes) {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                TaskFlowBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = ::navigateTopLevel,
                    onAddClick = { showQuickAdd = true }
                )
            }
        }
    }

    if (showQuickAdd) {
        QuickAddMenuSheet(
            onDismiss = { showQuickAdd = false },
            onPick = { type ->
                showQuickAdd = false
                activeCreator = type
            }
        )
    }

    when (activeCreator) {
        CreateType.REMINDER -> ReminderEditorSheet(
            defaultSound = prefs.defaultSoundKey,
            onDismiss = { activeCreator = null },
            onSave = { mainVm.saveReminder(it); activeCreator = null }
        )
        CreateType.TASK -> TaskEditorSheet(
            onDismiss = { activeCreator = null },
            onSave = { mainVm.saveTask(it); activeCreator = null },
            onSaveWithMeta = { task, meta ->
                mainVm.saveTaskWithMeta(task, meta)
                activeCreator = null
            }
        )
        CreateType.NOTE -> NoteEditorSheet(
            onDismiss = { activeCreator = null },
            onSave = { mainVm.saveNote(it); activeCreator = null },
            onSaveWithMeta = { note, meta ->
                mainVm.saveNoteWithMeta(note, meta)
                activeCreator = null
            }
        )
        CreateType.EVENT -> EventEditorSheet(
            onDismiss = { activeCreator = null },
            onSave = { mainVm.saveEvent(it); activeCreator = null }
        )
        CreateType.ALARM -> AlarmEditorSheet(
            use24HourClock = prefs.use24HourClock,
            onDismiss = { activeCreator = null },
            onSave = { mainVm.saveAlarm(it); activeCreator = null },
            onSaveWithSmartWake = { item, smartWake ->
                mainVm.saveAlarmWithSmartWake(item, smartWake)
                activeCreator = null
            }
        )
        null -> Unit
    }
}
