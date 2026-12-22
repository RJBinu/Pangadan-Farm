package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppLanguage
import com.example.data.FarmRepository
import com.example.data.FarmRole
import com.example.data.FarmSettings
import com.example.data.LocalAccountStore
import com.example.data.LocalFarmRepository
import com.example.data.LocalSession
import com.example.data.PreferencesStore
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.data.stringsFor
import com.example.ui.AuthScreen
import com.example.ui.BooksScreen
import com.example.ui.FarmScreen
import com.example.ui.FarmSnapshotData
import com.example.ui.FarmViewModel
import com.example.ui.FleetScreen
import com.example.ui.HomeScreen
import com.example.ui.LanguageTogglePill
import com.example.ui.SettingsScreen
import com.example.ui.TeamScreen
import com.example.ui.UiEvent
import com.example.ui.UiState
import com.example.ui.WorkspaceSetupScreen
import com.example.ui.theme.PangadanFarmTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PangadanFarmApp()
        }
    }
}

private data class NavDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun PangadanFarmApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferencesStore(context.applicationContext) }
    val language by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val settings by prefs.settingsFlow.collectAsStateWithLifecycle(initialValue = FarmSettings())
    val strings = remember(language) { stringsFor(language) }
    val toggleLanguage: () -> Unit = {
        scope.launch {
            prefs.setLanguage(
                if (language == AppLanguage.ENGLISH) AppLanguage.MALAYALAM else AppLanguage.ENGLISH
            )
        }
    }

    val localAccountStore = remember(context) { LocalAccountStore(context.applicationContext) }
    var localSession by remember { mutableStateOf(localAccountStore.getActiveSession()) }
    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    PangadanFarmTheme(isMalayalam = language == AppLanguage.MALAYALAM) {
        val user = currentUser
        val activeLocal = localSession
        if (user != null) {
            key(user.uid) {
                AuthenticatedFarmShell(
                    currentUserId = user.uid,
                    currentUserEmail = user.email,
                    localSession = null,
                    language = language,
                    prefs = prefs,
                    settings = settings,
                    strings = strings,
                    onToggleLanguage = toggleLanguage,
                    onLocalSignOut = {}
                )
            }
        } else if (activeLocal != null) {
            key(activeLocal.uid) {
                AuthenticatedFarmShell(
                    currentUserId = activeLocal.uid,
                    currentUserEmail = activeLocal.pseudoEmail,
                    localSession = activeLocal,
                    language = language,
                    prefs = prefs,
                    settings = settings,
                    strings = strings,
                    onToggleLanguage = toggleLanguage,
                    onLocalSignOut = {
                        localAccountStore.signOut()
                        localSession = null
                    }
                )
            }
        } else {
            AuthScreen(
                language = language,
                strings = strings,
                localAccountStore = localAccountStore,
                onToggleLanguage = toggleLanguage,
                onAuthSuccess = {
                    localAccountStore.signOut()
                    localSession = null
                },
                onLocalAuthSuccess = { session ->
                    localSession = session
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedFarmShell(
    currentUserId: String,
    currentUserEmail: String?,
    localSession: LocalSession?,
    language: AppLanguage,
    prefs: PreferencesStore,
    settings: FarmSettings,
    strings: com.example.data.FarmStrings,
    onToggleLanguage: () -> Unit,
    onLocalSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val isLocalMode = localSession != null

    val viewModel: FarmViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = if (localSession != null) {
                    LocalFarmRepository(app.applicationContext, localSession)
                } else {
                    val dbId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    FarmRepository(db)
                }
                FarmViewModel(
                    repository = repo,
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    val farmsState by viewModel.farmsState.collectAsStateWithLifecycle()
    val activeFarm by viewModel.activeFarm.collectAsStateWithLifecycle()
    val invitedPending by viewModel.invitedPendingFarm.collectAsStateWithLifecycle()
    val role by viewModel.currentRole.collectAsStateWithLifecycle()
    val farmDataState by viewModel.farmData.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    val onSignOut: () -> Unit = {
        if (isLocalMode) {
            onLocalSignOut()
        } else {
            signOutUser(credentialManager, scope)
        }
    }

    val canCreateFarm = !isLocalMode || localSession?.role == FarmRole.OWNER

    when (farmsState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Error -> {
            WorkspaceSetupScreen(
                language = language,
                strings = strings,
                invitedFarm = null,
                isBusy = isBusy,
                userEmail = currentUserEmail,
                isLocalMode = isLocalMode,
                canCreateFarm = canCreateFarm,
                onToggleLanguage = onToggleLanguage,
                onCreateFarm = { name -> viewModel.createFarm(name, language, strings.savedSuccess) },
                onJoinFarm = { farm -> viewModel.joinInvitedFarm(farm, strings.savedSuccess) },
                onSignOut = onSignOut
            )
            return
        }
        is UiState.Success -> {
            if (activeFarm == null) {
                WorkspaceSetupScreen(
                    language = language,
                    strings = strings,
                    invitedFarm = invitedPending,
                    isBusy = isBusy,
                    userEmail = currentUserEmail,
                    isLocalMode = isLocalMode,
                    canCreateFarm = canCreateFarm,
                    onToggleLanguage = onToggleLanguage,
                    onCreateFarm = { name -> viewModel.createFarm(name, language, strings.savedSuccess) },
                    onJoinFarm = { farm -> viewModel.joinInvitedFarm(farm, strings.savedSuccess) },
                    onSignOut = onSignOut
                )
                return
            }
        }
    }

    val farm = activeFarm ?: return
    val data = (farmDataState as? UiState.Success)?.data ?: FarmSnapshotData()

    var selectedTab by remember { mutableIntStateOf(0) }
    var farmSubTab by remember { mutableIntStateOf(0) }
    var teamSubTab by remember { mutableIntStateOf(0) }
    var fleetSubTab by remember { mutableIntStateOf(0) }
    var booksSubTab by remember { mutableIntStateOf(0) }
    var fabTrigger by remember { mutableIntStateOf(0) }
    var openPurchasePending by remember { mutableStateOf(false) }
    var openCreditDuesPending by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    if (showSettings) {
        SettingsScreen(
            farm = farm,
            role = role,
            language = language,
            settings = settings,
            strings = strings,
            userEmail = currentUserEmail,
            isLocalMode = isLocalMode,
            onBack = { showSettings = false },
            onToggleLanguage = onToggleLanguage,
            onSaveFarmName = { newName ->
                viewModel.updateFarmSettings(farm, newName, language, strings.savedSuccess)
            },
            onSaveSettings = { updated ->
                scope.launch {
                    prefs.updateSettings(updated)
                    showSettings = false
                    snackbarHostState.showSnackbar(strings.savedSuccess)
                }
            },
            onExportLocalBackup = { viewModel.exportLocalBackupJson() },
            onRestoreLocalBackup = { rawJson ->
                viewModel.restoreLocalBackupJson(
                    rawJson = rawJson,
                    successPrefix = strings.backupRestoredMsg,
                    errorPrefix = strings.backupFailedMsg
                )
            },
            onBackupFeedback = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
            onOpenTeamAccess = {
                showSettings = false
                selectedTab = 4
                booksSubTab = 3
            },
            onSignOut = onSignOut
        )
        return
    }

    val navItems = listOf(
        NavDest(strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
        NavDest(strings.navFarm, Icons.Rounded.Agriculture, Icons.Outlined.Agriculture, "nav_farm"),
        NavDest(strings.navTeam, Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_team"),
        NavDest(strings.navFleet, Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping, "nav_fleet"),
        NavDest(strings.navBooks, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_books")
    )

    val showFab = selectedTab in 1..4 && !(selectedTab == 4 && booksSubTab >= 2)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = farm.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = navItems[selectedTab].label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        LanguageTogglePill(
                            current = language,
                            onToggle = onToggleLanguage
                        )
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.openSettingsLabel
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                if (showFab) {
                    FloatingActionButton(
                        onClick = { fabTrigger++ },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("main_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.add)
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEachIndexed { idx, item ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEachIndexed { idx, item ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        0 -> HomeScreen(
                            farm = farm,
                            role = role,
                            data = data,
                            strings = strings,
                            settings = settings,
                            onNavigateTab = { tab, sub ->
                                selectedTab = tab
                                when (tab) {
                                    1 -> farmSubTab = sub
                                    2 -> teamSubTab = sub
                                    3 -> fleetSubTab = sub
                                    4 -> booksSubTab = sub
                                }
                            },
                            onOpenPurchase = {
                                selectedTab = 4
                                booksSubTab = 0
                                openPurchasePending = true
                            },
                            onOpenCreditDues = {
                                selectedTab = 4
                                booksSubTab = 0
                                openCreditDuesPending = true
                            }
                        )
                        1 -> FarmScreen(
                            farm = farm,
                            role = role,
                            data = data,
                            strings = strings,
                            subTab = farmSubTab,
                            onSubTabChange = { farmSubTab = it },
                            fabTrigger = fabTrigger,
                            viewModel = viewModel,
                            settings = settings
                        )
                        2 -> TeamScreen(
                            farm = farm,
                            role = role,
                            data = data,
                            strings = strings,
                            subTab = teamSubTab,
                            onSubTabChange = { teamSubTab = it },
                            fabTrigger = fabTrigger,
                            viewModel = viewModel,
                            settings = settings,
                            onSetWorkerOtRate = { workerId, rate ->
                                scope.launch {
                                    prefs.setWorkerOvertimeRate(workerId, rate)
                                }
                            },
                            onOpenSettings = { showSettings = true }
                        )
                        3 -> FleetScreen(
                            farm = farm,
                            role = role,
                            data = data,
                            strings = strings,
                            subTab = fleetSubTab,
                            onSubTabChange = { fleetSubTab = it },
                            fabTrigger = fabTrigger,
                            viewModel = viewModel,
                            settings = settings
                        )
                        4 -> BooksScreen(
                            farm = farm,
                            role = role,
                            language = language,
                            data = data,
                            strings = strings,
                            subTab = booksSubTab,
                            onSubTabChange = { booksSubTab = it },
                            fabTrigger = fabTrigger,
                            openPurchasePending = openPurchasePending,
                            onPurchaseHandled = { openPurchasePending = false },
                            openCreditDuesPending = openCreditDuesPending,
                            onCreditDuesHandled = { openCreditDuesPending = false },
                            userEmail = currentUserEmail,
                            viewModel = viewModel,
                            settings = settings,
                            onOpenSettings = { showSettings = true },
                            onToggleLanguage = onToggleLanguage,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}
