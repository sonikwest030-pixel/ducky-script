package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.ScriptLanguage
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.CyberBackground
import com.example.ui.components.ExecutionPlanConfirmDialog
import com.example.ui.components.OverwriteConfirmDialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LiveTypeScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RemoteControlScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.WebPortalScreen
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberPanelDark
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.StudioViewModel

object Routes {
    const val HOME = "home"
    const val EDITOR = "editor"
    const val DEVICES = "devices"
    const val AI = "ai"
    const val PROJECTS = "projects"
    const val STORE = "store"
    const val REMOTE = "remote"
    const val LIVE_TYPE = "live_type"
    const val WEB_PORTAL = "web_portal"
    const val HISTORY = "history"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(viewModel: StudioViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val snackbarHostState = remember { SnackbarHostState() }
    var devicesInitialTab by remember { mutableIntStateOf(0) }
    var openStorePublishDialog by remember { mutableStateOf(false) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val runHistory by viewModel.runHistory.collectAsStateWithLifecycle()
    val connectedDevice by viewModel.connectedDevice.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val usbDevices by viewModel.usbDevices.collectAsStateWithLifecycle()
    val bluetoothDevices by viewModel.bluetoothDevices.collectAsStateWithLifecycle()
    val isBluetoothScanning by viewModel.isBluetoothScanning.collectAsStateWithLifecycle()
    val bluetoothBroadcastState by viewModel.bluetoothBroadcastState.collectAsStateWithLifecycle()
    val screenStreamState by viewModel.screenStreamState.collectAsStateWithLifecycle()
    val webPortalState by viewModel.webPortalState.collectAsStateWithLifecycle()
    val usbStatusMessage by viewModel.usbStatusMessage.collectAsStateWithLifecycle()
    val bluetoothStatusMessage by viewModel.bluetoothStatusMessage.collectAsStateWithLifecycle()
    val hidProfileAvailable by viewModel.hidProfileAvailable.collectAsStateWithLifecycle()
    val hidAppRegistered by viewModel.hidAppRegistered.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val executionState by viewModel.executionState.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val isAiBusy by viewModel.isAiBusy.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val overwritePrompt by viewModel.overwritePrompt.collectAsStateWithLifecycle()

    val activeTab = remember(tabs, activeTabId) {
        tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val primaryNavItems = listOf(
        NavDestination(Routes.HOME, "Главная", Icons.Filled.Home, "nav_home"),
        NavDestination(Routes.EDITOR, "Редактор", Icons.Filled.Code, "nav_editor"),
        NavDestination(Routes.DEVICES, "Устройства", Icons.Filled.Usb, "nav_devices"),
        NavDestination(Routes.AI, "ИИ", Icons.Filled.AutoAwesome, "nav_ai"),
        NavDestination(Routes.PROJECTS, "Проекты", Icons.Filled.FolderOpen, "nav_projects")
    )

    val secondaryRoutes = setOf(
        Routes.STORE,
        Routes.REMOTE,
        Routes.LIVE_TYPE,
        Routes.WEB_PORTAL,
        Routes.HISTORY,
        Routes.LIBRARY,
        Routes.SETTINGS
    )

    fun navigateTo(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(Routes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    CyberBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = CyberPanelDark.copy(alpha = 0.95f),
                            titleContentColor = TextPrimary
                        ),
                        navigationIcon = {
                            if (currentRoute in secondaryRoutes) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Назад",
                                        tint = NeonCyan
                                    )
                                }
                            }
                        },
                        title = {
                            Text(
                                text = when (currentRoute) {
                                    Routes.HOME -> "DuckyScript Studio"
                                    Routes.EDITOR -> "Редактор кода"
                                    Routes.DEVICES -> "Подключение устройств"
                                    Routes.AI -> "ИИ-помощник"
                                    Routes.PROJECTS -> "Мои проекты"
                                    Routes.STORE -> "Магазин скриптов"
                                    Routes.REMOTE -> "Экран и пульт"
                                    Routes.LIVE_TYPE -> "Живой ввод"
                                    Routes.WEB_PORTAL -> "Веб-портал"
                                    Routes.HISTORY -> "История запусков"
                                    Routes.LIBRARY -> "Справочник команд"
                                    Routes.SETTINGS -> "Настройки"
                                    else -> "DuckyScript Studio"
                                },
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            ConnectionStatusPill(
                                connectedDevice = connectedDevice,
                                onClick = {
                                    devicesInitialTab = 0
                                    navigateTo(Routes.DEVICES)
                                },
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            IconButton(
                                onClick = { navigateTo(Routes.LIVE_TYPE) },
                                modifier = Modifier.testTag("topbar_live_type_button")
                            ) {
                                Icon(Icons.Filled.Keyboard, contentDescription = "Живой ввод", tint = NeonGreen)
                            }
                            IconButton(
                                onClick = { navigateTo(Routes.WEB_PORTAL) },
                                modifier = Modifier.testTag("topbar_web_portal_button")
                            ) {
                                Icon(Icons.Filled.Language, contentDescription = "Веб-портал", tint = NeonCyan)
                            }
                            IconButton(
                                onClick = { navigateTo(Routes.REMOTE) },
                                modifier = Modifier.testTag("topbar_remote_button")
                            ) {
                                Icon(Icons.Filled.DesktopWindows, contentDescription = "Экран и пульт", tint = NeonCyan)
                            }
                            IconButton(
                                onClick = { navigateTo(Routes.STORE) },
                                modifier = Modifier.testTag("topbar_store_button")
                            ) {
                                Icon(Icons.Filled.Storefront, contentDescription = "Магазин скриптов", tint = NeonViolet)
                            }
                            IconButton(
                                onClick = { navigateTo(Routes.SETTINGS) },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = "Настройки", tint = TextPrimary)
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(containerColor = CyberPanelDark) {
                            primaryNavItems.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyberObsidian,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = NeonCyan,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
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
                    if (isWideScreen) {
                        NavigationRail(containerColor = CyberPanelDark) {
                            primaryNavItems.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyberObsidian,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = NeonCyan,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                            NavigationRailItem(
                                selected = currentRoute == Routes.REMOTE,
                                onClick = { navigateTo(Routes.REMOTE) },
                                icon = { Icon(Icons.Filled.DesktopWindows, contentDescription = "Экран и пульт") },
                                label = { Text("Пульт") },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberObsidian,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                            NavigationRailItem(
                                selected = currentRoute == Routes.STORE,
                                onClick = { navigateTo(Routes.STORE) },
                                icon = { Icon(Icons.Filled.Storefront, contentDescription = "Магазин") },
                                label = { Text("Магазин") },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberObsidian,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                            NavigationRailItem(
                                selected = currentRoute == Routes.LIVE_TYPE,
                                onClick = { navigateTo(Routes.LIVE_TYPE) },
                                icon = { Icon(Icons.Filled.Keyboard, contentDescription = "Живой ввод") },
                                label = { Text("Ввод") },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberObsidian,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                            NavigationRailItem(
                                selected = currentRoute == Routes.WEB_PORTAL,
                                onClick = { navigateTo(Routes.WEB_PORTAL) },
                                icon = { Icon(Icons.Filled.Language, contentDescription = "Веб-портал") },
                                label = { Text("Сайт") },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberObsidian,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                            NavigationRailItem(
                                selected = currentRoute == Routes.HISTORY,
                                onClick = { navigateTo(Routes.HISTORY) },
                                icon = { Icon(Icons.Filled.History, contentDescription = "История") },
                                label = { Text("История") },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberObsidian,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    connectedDevice = connectedDevice,
                                    capabilities = capabilities,
                                    projectCount = projects.size,
                                    historyCount = runHistory.size,
                                    onOpenUsb = {
                                        devicesInitialTab = 0
                                        navigateTo(Routes.DEVICES)
                                    },
                                    onOpenBluetooth = {
                                        devicesInitialTab = 1
                                        navigateTo(Routes.DEVICES)
                                    },
                                    onOpenEditor = { navigateTo(Routes.EDITOR) },
                                    onOpenAi = { navigateTo(Routes.AI) },
                                    onOpenProjects = { navigateTo(Routes.PROJECTS) },
                                    onOpenHistory = { navigateTo(Routes.HISTORY) },
                                    onOpenLibrary = { navigateTo(Routes.LIBRARY) },
                                    onOpenStore = { navigateTo(Routes.STORE) },
                                    onOpenRemote = { navigateTo(Routes.REMOTE) },
                                    onOpenLiveType = { navigateTo(Routes.LIVE_TYPE) },
                                    onOpenWebPortal = { navigateTo(Routes.WEB_PORTAL) },
                                    onOpenSettings = { navigateTo(Routes.SETTINGS) },
                                    isExpandedWidth = isWideScreen
                                )
                            }

                            composable(Routes.DEVICES) {
                                DevicesScreen(
                                    initialTab = devicesInitialTab,
                                    coordinator = viewModel.deviceCoordinator,
                                    connectedDevice = connectedDevice,
                                    capabilities = capabilities,
                                    usbDevices = usbDevices,
                                    bluetoothDevices = bluetoothDevices,
                                    isBluetoothScanning = isBluetoothScanning,
                                    broadcastState = bluetoothBroadcastState,
                                    usbStatusMessage = usbStatusMessage,
                                    bluetoothStatusMessage = bluetoothStatusMessage,
                                    hidProfileAvailable = hidProfileAvailable,
                                    hidAppRegistered = hidAppRegistered,
                                    onOpenRemote = { navigateTo(Routes.REMOTE) }
                                )
                            }

                            composable(Routes.EDITOR) {
                                EditorScreen(
                                    tabs = tabs,
                                    activeTab = activeTab,
                                    settings = settings,
                                    executionState = executionState,
                                    onSwitchTab = viewModel::switchTab,
                                    onCloseTab = viewModel::closeTab,
                                    onCreateNewTab = { lang -> viewModel.createNewTab(lang) },
                                    onChangeLanguage = viewModel::changeActiveTabLanguage,
                                    onContentChange = viewModel::updateActiveTabContent,
                                    onUndo = viewModel::undoActiveTab,
                                    onRedo = viewModel::redoActiveTab,
                                    onValidate = { viewModel.validateActiveTab() },
                                    onSave = { viewModel.saveActiveTab() },
                                    onSaveAs = { name -> viewModel.saveActiveTabAs(name) },
                                    onImportFile = viewModel::importFileIntoNewTab,
                                    onRun = viewModel::requestRunActiveScript,
                                    onPause = viewModel::pauseExecution,
                                    onResume = viewModel::resumeExecution,
                                    onStop = viewModel::stopExecution,
                                    onPublishToStore = {
                                        openStorePublishDialog = true
                                        navigateTo(Routes.STORE)
                                    },
                                    onNotify = viewModel::notify
                                )
                            }

                            composable(Routes.AI) {
                                AiAssistantScreen(
                                    messages = aiMessages,
                                    isBusy = isAiBusy,
                                    errorMessage = aiError,
                                    settings = settings,
                                    activeFileName = activeTab.fileName,
                                    onSendPrompt = viewModel::sendAiUserPrompt,
                                    onQuickAction = viewModel::runAiQuickAction,
                                    onRetryLast = viewModel::retryLastAiPrompt,
                                    onCancelRequest = viewModel::cancelAiRequest,
                                    onClearChat = viewModel::clearAiChat,
                                    onOpenCodeInEditor = { extracted ->
                                        viewModel.createNewTab(
                                            language = extracted.language,
                                            initialContent = extracted.code
                                        )
                                        navigateTo(Routes.EDITOR)
                                    },
                                    onReplaceActiveCode = { extracted ->
                                        viewModel.replaceActiveTabWithAiCode(extracted)
                                        navigateTo(Routes.EDITOR)
                                    },
                                    onSaveCodeAsFile = { extracted ->
                                        viewModel.createNewTab(
                                            language = extracted.language,
                                            initialContent = extracted.code
                                        )
                                        viewModel.saveActiveTab()
                                        navigateTo(Routes.EDITOR)
                                    },
                                    onOpenSettings = { navigateTo(Routes.SETTINGS) },
                                    onNotify = viewModel::notify
                                )
                            }

                            composable(Routes.PROJECTS) {
                                ProjectsScreen(
                                    projects = projects,
                                    onOpenProject = { proj ->
                                        viewModel.openProjectInTab(proj)
                                        navigateTo(Routes.EDITOR)
                                    },
                                    onCreateNewProject = { lang ->
                                        viewModel.createNewTab(lang)
                                        navigateTo(Routes.EDITOR)
                                    },
                                    onRenameProject = viewModel::renameProject,
                                    onDeleteProject = viewModel::deleteProject,
                                    onImportFile = { name, content ->
                                        viewModel.importFileIntoNewTab(name, content)
                                        navigateTo(Routes.EDITOR)
                                    },
                                    onNotify = viewModel::notify
                                )
                            }

                            composable(Routes.HISTORY) {
                                HistoryScreen(
                                    runs = runHistory,
                                    onClearAll = viewModel::clearRunHistory
                                )
                            }

                            composable(Routes.LIBRARY) {
                                LibraryScreen(
                                    onInsertSnippet = { snippet ->
                                        viewModel.insertSnippetIntoActiveTab(snippet)
                                        navigateTo(Routes.EDITOR)
                                    }
                                )
                            }

                            composable(Routes.STORE) {
                                StoreScreen(
                                    activeEditorTab = activeTab,
                                    preferredAuthorNick = settings.storeAuthorNick,
                                    onSaveAuthorNick = viewModel::setStoreAuthorNick,
                                    openPublishInitially = openStorePublishDialog,
                                    onConsumeInitialPublish = { openStorePublishDialog = false },
                                    onOpenInEditor = { name, lang, code ->
                                        viewModel.createNewTab(
                                            language = lang,
                                            fileName = name,
                                            initialContent = code
                                        )
                                        navigateTo(Routes.EDITOR)
                                    },
                                    onSaveToProjects = viewModel::saveExternalScriptAsProject,
                                    onNotify = viewModel::notify
                                )
                            }

                            composable(Routes.REMOTE) {
                                RemoteControlScreen(
                                    coordinator = viewModel.deviceCoordinator,
                                    connectedDevice = connectedDevice,
                                    broadcastState = bluetoothBroadcastState,
                                    screenStreamState = screenStreamState,
                                    onOpenBluetoothSettings = {
                                        devicesInitialTab = 1
                                        navigateTo(Routes.DEVICES)
                                    },
                                    onNotify = viewModel::notify
                                )
                            }

                            composable(Routes.LIVE_TYPE) {
                                LiveTypeScreen(
                                    coordinator = viewModel.deviceCoordinator,
                                    connectedDevice = connectedDevice,
                                    portalState = webPortalState,
                                    onOpenBluetooth = {
                                        devicesInitialTab = 1
                                        navigateTo(Routes.DEVICES)
                                    },
                                    onOpenWebPortal = { navigateTo(Routes.WEB_PORTAL) },
                                    onNotify = viewModel::notify
                                )
                            }

                            composable(Routes.WEB_PORTAL) {
                                WebPortalScreen(
                                    portalServer = viewModel.deviceCoordinator.webPortalServer,
                                    portalState = webPortalState,
                                    activeEditorTab = activeTab,
                                    onOpenTextInEditor = { name, content ->
                                        viewModel.importFileIntoNewTab(name, content)
                                        navigateTo(Routes.EDITOR)
                                    },
                                    onNotify = viewModel::notify
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    settings = settings,
                                    capabilities = capabilities,
                                    onSetAiMode = viewModel::setAiProviderMode,
                                    onSetCustomApiKey = viewModel::setCustomGeminiApiKey,
                                    onSetCustomModel = viewModel::setCustomGeminiModel,
                                    onSetFontSize = viewModel::setEditorFontSize,
                                    onSetTabSize = viewModel::setTabSize,
                                    onSetAutoIndent = viewModel::setAutoIndent,
                                    onSetAutoCloseBrackets = viewModel::setAutoCloseBrackets,
                                    onSetRequireConfirmation = viewModel::setRequireRunConfirmation,
                                    onSetStrictSecurity = viewModel::setStrictSecurityScanner,
                                    onNotify = viewModel::notify
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Pre-run Confirmation Dialog
    if (executionState.status == ExecutionStatus.AWAITING_CONFIRMATION && executionState.pendingPlan != null) {
        ExecutionPlanConfirmDialog(
            plan = executionState.pendingPlan!!,
            onConfirm = viewModel::confirmAndStartExecution,
            onDismiss = viewModel::cancelRunConfirmation
        )
    }

    // Overwrite Confirmation Dialog
    overwritePrompt?.let { req ->
        OverwriteConfirmDialog(
            fileName = req.targetFileName,
            onConfirm = viewModel::confirmOverwriteSave,
            onDismiss = viewModel::dismissOverwritePrompt
        )
    }

    // Global Incoming Web Control Access Permission Dialog
    webPortalState.pendingControlRequests.firstOrNull()?.let { req ->
        AlertDialog(
            onDismissRequest = { viewModel.deviceCoordinator.webPortalServer.denyControlRequest(req.id) },
            containerColor = CyberPanelDark,
            title = {
                Text(
                    text = "Запрос доступа управления",
                    color = NeonAmber,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Посетитель сайта «${req.deviceName}» (${req.clientIp}) запрашивает разрешение на отправку текста и касаний. Разрешить управление?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deviceCoordinator.webPortalServer.approveControlRequest(req.id)
                        viewModel.notify("Доступ управления выдан: ${req.deviceName}")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = CyberObsidian
                    )
                ) {
                    Text("Разрешить", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.deviceCoordinator.webPortalServer.denyControlRequest(req.id) }
                ) {
                    Text("Отклонить")
                }
            }
        )
    }
}
