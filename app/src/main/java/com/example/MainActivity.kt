package com.example

import android.os.Bundle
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.auth.LOCAL_OFFLINE_UID
import com.example.auth.isFirebaseAvailable
import com.example.auth.safeCurrentUser
import com.example.auth.safeFirebaseAuth
import com.example.notifications.NotificationHelper
import com.example.ui.components.AlarmEditorSheet
import com.example.ui.components.CreateType
import com.example.ui.components.EventEditorSheet
import com.example.ui.components.NoteEditorSheet
import com.example.ui.components.QuickAddMenuSheet
import com.example.ui.components.ReminderEditorSheet
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.TaskFlowBottomBar
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.screens.AccountSettingsScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.HabitTrackerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.RecoveryCentreScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.SmartToolsHubScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TimerStopwatchScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.screens.WorldClockScreen
import com.example.ui.theme.TaskFlowTheme
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.TaskFlowViewModel
import com.example.viewmodel.WeatherViewModel
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        NotificationHelper.ensureChannels(this)
        enableEdgeToEdge()

        setContent {
            val mainVm: TaskFlowViewModel = viewModel()
            val weatherVm: WeatherViewModel = viewModel()
            val aiVm = remember(mainVm) { AiAssistantViewModel(mainVm) }
            val prefs by mainVm.preferences.collectAsStateWithLifecycle()

            val firebaseAvailable = remember { isFirebaseAvailable(this@MainActivity) }
            val firebaseAuth = remember(firebaseAvailable) { safeFirebaseAuth(this@MainActivity) }
            var currentUid by remember { mutableStateOf(safeCurrentUser(this@MainActivity)?.uid) }
            DisposableEffect(firebaseAuth) {
                if (firebaseAuth == null) {
                    onDispose { }
                } else {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUid = auth.currentUser?.uid
                    }
                    firebaseAuth.addAuthStateListener(listener)
                    onDispose {
                        firebaseAuth.removeAuthStateListener(listener)
                    }
                }
            }

            LaunchedEffect(currentUid, firebaseAvailable) {
                val uid = currentUid
                if (uid != null && uid != LOCAL_OFFLINE_UID && firebaseAvailable) {
                    val googleName = safeCurrentUser(this@MainActivity)?.displayName
                    if (prefs.userName.isBlank() && !googleName.isNullOrBlank()) {
                        mainVm.setUserName(googleName)
                    }
                    mainVm.startCloudSync(uid)
                } else {
                    mainVm.stopCloudSync()
                }
            }

            LaunchedEffect(prefs.selectedWeatherCity) {
                weatherVm.loadCity(prefs.selectedWeatherCity)
            }

            TaskFlowTheme(themeMode = prefs.themeMode) {
                var splashDone by remember { mutableStateOf(false) }

                Crossfade(
                    targetState = when {
                        !splashDone -> "SPLASH"
                        currentUid == null -> "AUTH"
                        !prefs.hasCompletedOnboarding -> "ONBOARDING"
                        else -> "MAIN"
                    },
                    label = "rootStage"
                ) { stage ->
                    when (stage) {
                        "SPLASH" -> SplashScreen(onFinished = { splashDone = true })
                        "AUTH" -> WelcomeAuthScreen(
                            onSignedIn = { currentUid = safeCurrentUser(this@MainActivity)?.uid },
                            onContinueOffline = {
                                if (!firebaseAvailable) {
                                    currentUid = LOCAL_OFFLINE_UID
                                }
                            }
                        )
                        "ONBOARDING" -> OnboardingScreen(onComplete = { name -> mainVm.completeOnboarding(name) })
                        else -> {
                            key(currentUid) {
                                TaskFlowAppHost(
                                    mainVm = mainVm,
                                    weatherVm = weatherVm,
                                    aiVm = aiVm,
                                    onLocalSignOut = {
                                        if (currentUid == LOCAL_OFFLINE_UID) {
                                            currentUid = null
                                        }
                                    }
                                )
                            }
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
    onLocalSignOut: () -> Unit = {}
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
    val recentlyDeleted by mainVm.recentlyDeleted.collectAsStateWithLifecycle()
    val syncState by mainVm.syncState.collectAsStateWithLifecycle()
    val cloudBackups by mainVm.cloudBackups.collectAsStateWithLifecycle()
    val timerState by mainVm.timerState.collectAsStateWithLifecycle()
    val stopwatchState by mainVm.stopwatchState.collectAsStateWithLifecycle()
    val focusState by mainVm.focusState.collectAsStateWithLifecycle()
    val weatherState by weatherVm.state.collectAsStateWithLifecycle()
    val aiMessages by aiVm.messages.collectAsStateWithLifecycle()
    val aiUiState by aiVm.uiState.collectAsStateWithLifecycle()
    val pendingConfirm by aiVm.pendingConfirmation.collectAsStateWithLifecycle()
    val latestSpokenReply by aiVm.latestSpokenReply.collectAsStateWithLifecycle()

    var showQuickAdd by remember { mutableStateOf(false) }
    var activeCreator by remember { mutableStateOf<CreateType?>(null) }

    val topLevelRoutes = remember {
        setOf(
            TaskFlowRoutes.HOME,
            TaskFlowRoutes.CALENDAR,
            TaskFlowRoutes.ASSISTANT,
            TaskFlowRoutes.PROFILE
        )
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
                    onQuickAddReminder = { activeCreator = CreateType.REMINDER },
                    onQuickAddTask = { activeCreator = CreateType.TASK },
                    syncState = syncState,
                    alarms = alarms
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
                        aiVm.sendCommand(text) {
                            navController.navigate(TaskFlowRoutes.TIMER_STOPWATCH)
                        }
                    },
                    onConfirmAction = aiVm::confirmPendingAction,
                    onCancelAction = aiVm::cancelPendingAction,
                    onClearHistory = aiVm::clearHistory,
                    onDismissError = aiVm::dismissError,
                    language = prefs.language,
                    onLanguageChange = mainVm::setLanguage,
                    latestSpokenReply = latestSpokenReply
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
                    onExportJson = { mainVm.repository.exportBackupJson() },
                    onRestoreJson = { mainVm.repository.restoreBackupJson(it) }
                )
            }
            composable(TaskFlowRoutes.TOOLS_HUB) {
                SmartToolsHubScreen(
                    favoriteToolIds = prefs.favoriteTools,
                    onToggleFavorite = mainVm::toggleFavoriteTool,
                    onOpenTool = { route ->
                        if (route in topLevelRoutes) navigateTopLevel(route)
                        else navController.navigate(route)
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.REMINDERS) {
                RemindersScreen(
                    reminders = reminders,
                    defaultSound = prefs.defaultSoundKey,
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
                    onSave = mainVm::saveTask,
                    onToggleComplete = mainVm::toggleTask,
                    onDelete = mainVm::deleteTask,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.ALARMS) {
                AlarmsScreen(
                    alarms = alarms,
                    onSave = mainVm::saveAlarm,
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
                    initialTab = "TIMER"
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
                    initialTab = "STOPWATCH"
                )
            }
            composable(TaskFlowRoutes.WORLD_CLOCK) {
                WorldClockScreen(
                    clocks = worldClocks,
                    onAddCity = mainVm::addWorldClock,
                    onDeleteCity = mainVm::deleteWorldClock,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.NOTES) {
                NotesScreen(
                    notes = notes,
                    onSave = mainVm::saveNote,
                    onTogglePin = mainVm::toggleNotePin,
                    onDelete = mainVm::deleteNote,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.HABITS) {
                HabitTrackerScreen(
                    habits = habits,
                    logs = habitLogs,
                    onSaveHabit = mainVm::saveHabit,
                    onDeleteHabit = mainVm::deleteHabit,
                    onToggleLog = mainVm::toggleHabitLog,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.FOCUS) {
                FocusModeScreen(
                    focusState = focusState,
                    sessions = focusSessions,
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
                    onBack = { navController.popBackStack() }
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
            composable(TaskFlowRoutes.REPORTS) {
                ReportsScreen(
                    tasks = tasks,
                    reminders = reminders,
                    habits = habits,
                    habitLogs = habitLogs,
                    onBack = { navController.popBackStack() },
                    focusSessions = focusSessions
                )
            }
            composable(TaskFlowRoutes.RECOVERY_CENTRE) {
                RecoveryCentreScreen(
                    syncState = syncState,
                    autoBackupEnabled = prefs.autoBackupEnabled,
                    recentlyDeleted = recentlyDeleted,
                    backups = cloudBackups,
                    activeCountsLabel = "${notes.size} notes • ${tasks.size} tasks • ${reminders.size} reminders • ${events.size} events • ${habits.size} habits",
                    onPullCloudNow = { mainVm.pullCloudNow() },
                    onCreateBackup = { mainVm.createManualBackup() },
                    onRestoreBackup = { mainVm.restoreFromBackup(it) },
                    onRestoreDeletedItem = { mainVm.restoreDeletedItem(it) },
                    onRestoreAllDeleted = { mainVm.restoreAllDeleted() },
                    onPermanentDeleteItem = { mainVm.permanentlyDeleteItem(it) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(TaskFlowRoutes.ACCOUNT_SETTINGS) {
                AccountSettingsScreen(
                    prefs = prefs,
                    syncState = syncState,
                    onSetUserName = mainVm::setUserName,
                    onSetAutoBackup = mainVm::setAutoBackupEnabled,
                    onOpenRecoveryCentre = { navController.navigate(TaskFlowRoutes.RECOVERY_CENTRE) },
                    onExportPersonalData = { mainVm.repository.exportBackupJson() },
                    onClearLocalBeforeSignOut = { mainVm.clearLocalDataBeforeSignOut() },
                    onDeleteCloudData = { mainVm.deleteAllCloudData() },
                    onLocalSignOut = onLocalSignOut,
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
            onSave = { mainVm.saveTask(it); activeCreator = null }
        )
        CreateType.NOTE -> NoteEditorSheet(
            onDismiss = { activeCreator = null },
            onSave = { mainVm.saveNote(it); activeCreator = null }
        )
        CreateType.EVENT -> EventEditorSheet(
            onDismiss = { activeCreator = null },
            onSave = { mainVm.saveEvent(it); activeCreator = null }
        )
        CreateType.ALARM -> AlarmEditorSheet(
            onDismiss = { activeCreator = null },
            onSave = { mainVm.saveAlarm(it); activeCreator = null }
        )
        null -> Unit
    }
}
