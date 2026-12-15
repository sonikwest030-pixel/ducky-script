package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.openAddGoogleAccountSettings
import com.example.auth.signOutFromGoogle
import com.example.data.remote.FirestoreStoreRepository
import com.example.data.store.CuratedStoreCatalog
import com.example.domain.model.EditorTab
import com.example.domain.model.ScriptLanguage
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreScriptItem
import com.example.editor.CodeValidator
import com.example.editor.SyntaxHighlighter
import com.example.ui.components.CyberCard
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberPanelDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.StoreCloudUiState
import com.example.ui.viewmodel.StoreCloudViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class StoreFilterTab(val label: String) {
    ALL("Все"),
    CMD_SCRIPTS("CMD и действия"),
    COMMUNITY("Сообщество"),
    FUNNY("Смешные"),
    SCARY("Страшные"),
    PRANK("Пранки"),
    CHAOS("Безумные"),
    UTILITY("Полезные")
}

private fun hasCmdOrHotkeyAction(script: StoreScriptItem): Boolean {
    val lower = script.code.lowercase()
    return lower.contains("cmd") ||
        lower.contains("powershell") ||
        lower.contains("gui ") ||
        lower.contains("ctrl ") ||
        lower.contains("alt ") ||
        lower.contains("ducky.command") ||
        script.tags.any { it.equals("cmd", ignoreCase = true) }
}

@Composable
fun StoreScreen(
    activeEditorTab: EditorTab,
    preferredAuthorNick: String,
    onSaveAuthorNick: (String) -> Unit,
    openPublishInitially: Boolean,
    onConsumeInitialPublish: () -> Unit,
    onOpenInEditor: (String, ScriptLanguage, String) -> Unit,
    onSaveToProjects: (String, ScriptLanguage, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val auth = remember { runCatching { Firebase.auth }.getOrNull() }
    val currentUserState = if (auth != null) {
        auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    } else {
        remember { mutableStateOf(null) }
    }
    val currentUser = currentUserState.value

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        if (auth != null && currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (currentUser == null) {
        StoreCatalogContent(
            currentUserId = null,
            currentUserDisplayName = null,
            preferredAuthorNick = preferredAuthorNick,
            onSaveAuthorNick = onSaveAuthorNick,
            cloudScripts = emptyList(),
            cloudLoading = false,
            cloudError = null,
            likedCloudIds = emptySet(),
            activeEditorTab = activeEditorTab,
            openPublishInitially = openPublishInitially,
            onConsumeInitialPublish = onConsumeInitialPublish,
            onOpenInEditor = onOpenInEditor,
            onSaveToProjects = onSaveToProjects,
            onPublishToCloud = null,
            onToggleCloudLike = null,
            onIncrementCloudDownload = null,
            onDeleteCloudScript = null,
            onSignOut = null,
            onNotify = onNotify
        )
    } else {
        key(currentUser.uid) {
            val uid = currentUser.uid
            val cloudViewModel: StoreCloudViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        StoreCloudViewModel(
                            repository = FirestoreStoreRepository(db),
                            currentUserId = uid
                        )
                    }
                }
            )
            val publicState by cloudViewModel.publicScriptsState.collectAsStateWithLifecycle()
            val likedIds by cloudViewModel.userLikesState.collectAsStateWithLifecycle()

            val cloudItems = when (val st = publicState) {
                is StoreCloudUiState.Success -> st.data.map { doc ->
                    StoreScriptItem(
                        id = doc.id,
                        userId = doc.userId,
                        authorName = doc.authorName,
                        title = doc.title,
                        description = doc.description,
                        category = StoreCategory.fromKey(doc.category),
                        language = ScriptLanguage.fromKey(doc.languageKey),
                        code = doc.code,
                        likesCount = doc.likesCount,
                        downloadsCount = doc.downloadsCount,
                        tags = doc.tags,
                        builtInCurated = false,
                        likedByCurrentUser = doc.id in likedIds,
                        ownedByCurrentUser = doc.userId == uid,
                        createdAtMillis = doc.createdAt?.toDate()?.time ?: 0L
                    )
                }
                else -> emptyList()
            }

            StoreCatalogContent(
                currentUserId = uid,
                currentUserDisplayName = currentUser.displayName,
                preferredAuthorNick = preferredAuthorNick,
                onSaveAuthorNick = onSaveAuthorNick,
                cloudScripts = cloudItems,
                cloudLoading = publicState is StoreCloudUiState.Loading,
                cloudError = (publicState as? StoreCloudUiState.Error)?.message,
                likedCloudIds = likedIds,
                activeEditorTab = activeEditorTab,
                openPublishInitially = openPublishInitially,
                onConsumeInitialPublish = onConsumeInitialPublish,
                onOpenInEditor = { name, lang, code ->
                    onOpenInEditor(name, lang, code)
                },
                onSaveToProjects = onSaveToProjects,
                onPublishToCloud = { title, desc, cat, lang, code, author, tags ->
                    onSaveAuthorNick(author)
                    cloudViewModel.publishScript(title, desc, cat, lang, code, author, tags)
                },
                onToggleCloudLike = { script ->
                    scope.launch {
                        cloudViewModel.toggleLike(script.id, script.id in likedIds)
                            .onFailure { err ->
                                onNotify(err.localizedMessage ?: "Не удалось обновить лайк")
                            }
                    }
                },
                onIncrementCloudDownload = { scriptId ->
                    scope.launch {
                        cloudViewModel.incrementDownloads(scriptId)
                    }
                },
                onDeleteCloudScript = { scriptId ->
                    scope.launch {
                        cloudViewModel.deleteScript(scriptId)
                            .onSuccess { onNotify("Скрипт удалён из магазина") }
                            .onFailure { err ->
                                onNotify(err.localizedMessage ?: "Ошибка удаления")
                            }
                    }
                },
                onSignOut = {
                    signOutFromGoogle(credentialManager, scope) {
                        onNotify("Вы вышли из аккаунта Google")
                    }
                },
                onNotify = onNotify
            )
        }
    }
}

@Composable
private fun StoreCatalogContent(
    currentUserId: String?,
    currentUserDisplayName: String?,
    preferredAuthorNick: String,
    onSaveAuthorNick: (String) -> Unit,
    cloudScripts: List<StoreScriptItem>,
    cloudLoading: Boolean,
    cloudError: String?,
    likedCloudIds: Set<String>,
    activeEditorTab: EditorTab,
    openPublishInitially: Boolean,
    onConsumeInitialPublish: () -> Unit,
    onOpenInEditor: (String, ScriptLanguage, String) -> Unit,
    onSaveToProjects: (String, ScriptLanguage, String) -> Unit,
    onPublishToCloud: (suspend (String, String, StoreCategory, ScriptLanguage, String, String, List<String>) -> Result<String>)?,
    onToggleCloudLike: ((StoreScriptItem) -> Unit)?,
    onIncrementCloudDownload: ((String) -> Unit)?,
    onDeleteCloudScript: ((String) -> Unit)?,
    onSignOut: (() -> Unit)?,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeFilter by remember { mutableStateOf(StoreFilterTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var quickNickInput by remember(preferredAuthorNick) { mutableStateOf(preferredAuthorNick) }
    var selectedPreviewScript by remember { mutableStateOf<StoreScriptItem?>(null) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var showSignInPromptDialog by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var noGoogleAccountOnDevice by remember { mutableStateOf(false) }

    // Local session like tracking for built-in curated scripts
    val localCuratedLikes = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(openPublishInitially) {
        if (openPublishInitially) {
            onConsumeInitialPublish()
            if (currentUserId != null) {
                showPublishDialog = true
            } else {
                showSignInPromptDialog = true
            }
        }
    }

    val curatedItems = remember(localCuratedLikes.size, localCuratedLikes.values.toList()) {
        CuratedStoreCatalog.scripts.map { item ->
            val liked = localCuratedLikes[item.id] == true
            item.copy(
                likedByCurrentUser = liked,
                likesCount = item.likesCount + if (liked) 1 else 0
            )
        }
    }

    val combinedScripts = remember(cloudScripts, curatedItems) {
        cloudScripts + curatedItems
    }

    val filteredScripts = remember(combinedScripts, activeFilter, searchQuery) {
        val query = searchQuery.trim().lowercase()
        combinedScripts.filter { script ->
            val matchesFilter = when (activeFilter) {
                StoreFilterTab.ALL -> true
                StoreFilterTab.CMD_SCRIPTS -> hasCmdOrHotkeyAction(script)
                StoreFilterTab.COMMUNITY -> !script.builtInCurated
                StoreFilterTab.FUNNY -> script.category == StoreCategory.FUNNY
                StoreFilterTab.SCARY -> script.category == StoreCategory.SCARY
                StoreFilterTab.PRANK -> script.category == StoreCategory.PRANK
                StoreFilterTab.CHAOS -> script.category == StoreCategory.CHAOS
                StoreFilterTab.UTILITY -> script.category == StoreCategory.UTILITY
            }
            val matchesQuery = query.isEmpty() ||
                script.title.lowercase().contains(query) ||
                script.description.lowercase().contains(query) ||
                script.authorName.lowercase().contains(query) ||
                script.tags.any { it.lowercase().contains(query) }
            matchesFilter && matchesQuery
        }
    }

    fun launchGoogleSignIn(openPublishAfter: Boolean = false) {
        val trimmedNick = quickNickInput.trim()
        if (trimmedNick.isNotEmpty()) {
            onSaveAuthorNick(trimmedNick)
        }
        isSigningIn = true
        authError = null
        noGoogleAccountOnDevice = false
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                showSignInPromptDialog = false
                noGoogleAccountOnDevice = false
                onNotify("Быстрый вход выполнен! Можно публиковать и лайкать скрипты.")
                if (openPublishAfter) showPublishDialog = true
            },
            onAuthError = { msg ->
                isSigningIn = false
                authError = msg
                onNotify(msg)
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
            },
            onNoGoogleAccount = {
                noGoogleAccountOnDevice = true
            }
        )
    }

    fun openScript(script: StoreScriptItem) {
        if (!script.builtInCurated) {
            onIncrementCloudDownload?.invoke(script.id)
        }
        val safeBase = script.title
            .lowercase()
            .replace(Regex("[^a-zа-я0-9_]+"), "_")
            .trim('_')
            .ifBlank { "store_script" }
            .take(28)
        onOpenInEditor("$safeBase.${script.language.extension}", script.language, script.code)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Store Header & Quick Actions
        item {
            CyberCard(borderColor = NeonViolet.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = "Магазин скриптов",
                        tint = NeonViolet,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Магазин скриптов",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${curatedItems.size} смешных, страшных, ТВ-пультов и системных скриптов + облако",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (currentUserId != null) {
                                showPublishDialog = true
                            } else {
                                showSignInPromptDialog = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("store_publish_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberObsidian
                        )
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Выложить свой", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val pool = if (filteredScripts.isNotEmpty()) filteredScripts else combinedScripts
                            selectedPreviewScript = pool.random()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("store_random_button")
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Случайный")
                    }
                }
            }
        }

        // Fast 1-Tap Google Registration / Auth Card
        item {
            if (currentUserId == null) {
                CyberCard(borderColor = NeonCyan.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Быстрый вход (1 клик, без паролей)",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickNickInput,
                            onValueChange = { quickNickInput = it.take(40) },
                            placeholder = { Text("Ник автора (опц.)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("store_quick_nick_input")
                        )
                        Button(
                            onClick = { launchGoogleSignIn(openPublishAfter = false) },
                            enabled = !isSigningIn,
                            modifier = Modifier.testTag("store_google_signin_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonViolet,
                                contentColor = TextPrimary
                            )
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = TextPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Войти", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (authError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = authError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCrimson
                        )
                    }
                    if (noGoogleAccountOnDevice) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                if (!openAddGoogleAccountSettings(context)) {
                                    onNotify("Откройте Настройки Android → Аккаунты → Добавить аккаунт Google")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("store_add_google_account_button")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Добавить Google-аккаунт на устройство")
                        }
                    }
                }
            } else {
                val activeNick = preferredAuthorNick.ifBlank { currentUserDisplayName ?: "Пользователь Google" }
                CyberCard(borderColor = NeonGreen.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Автор: $activeNick",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonGreen
                                )
                                Text(
                                    text = if (cloudLoading) {
                                        "Синхронизация каталога сообщества..."
                                    } else {
                                        "Скриптов сообщества: ${cloudScripts.size} • Готовых CMD/HID: ${curatedItems.size}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        TextButton(
                            onClick = { onSignOut?.invoke() },
                            modifier = Modifier.testTag("store_signout_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Выйти",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Выйти", color = TextMuted)
                        }
                    }
                    if (cloudError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ошибка облака: $cloudError",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCrimson
                        )
                    }
                }
            }
        }

        // Search + Category Filters
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск скриптов, тегов или авторов...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NeonCyan) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("store_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StoreFilterTab.entries.forEach { tab ->
                    val label = if (tab == StoreFilterTab.ALL) "Все (${curatedItems.size}+)" else tab.label
                    FilterChip(
                        selected = activeFilter == tab,
                        onClick = { activeFilter = tab },
                        label = { Text(label) },
                        modifier = Modifier.testTag("store_filter_${tab.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonViolet.copy(alpha = 0.25f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }
            }
        }

        if (filteredScripts.isEmpty()) {
            item {
                CyberCard {
                    Text(
                        text = if (activeFilter == StoreFilterTab.COMMUNITY && currentUserId == null) {
                            "Войдите через Google выше, чтобы увидеть скрипты других пользователей и выкладывать свои."
                        } else {
                            "По вашему фильтру скрипты пока не найдены."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(filteredScripts, key = { it.id }) { script ->
                StoreScriptCard(
                    script = script,
                    onPreview = { selectedPreviewScript = script },
                    onOpenInEditor = { openScript(script) },
                    onToggleLike = {
                        if (script.builtInCurated) {
                            val current = localCuratedLikes[script.id] == true
                            localCuratedLikes[script.id] = !current
                        } else {
                            onToggleCloudLike?.invoke(script)
                        }
                    },
                    onDelete = if (script.ownedByCurrentUser && !script.builtInCurated) {
                        { onDeleteCloudScript?.invoke(script.id) }
                    } else null
                )
            }
        }
    }

    // Preview & Full Code Dialog
    selectedPreviewScript?.let { script ->
        StoreScriptPreviewDialog(
            script = script,
            onDismiss = { selectedPreviewScript = null },
            onOpenInEditor = {
                selectedPreviewScript = null
                openScript(script)
            },
            onSaveToProjects = {
                val safeName = "${script.title.take(24).replace(' ', '_')}.${script.language.extension}"
                onSaveToProjects(safeName, script.language, script.code)
                if (!script.builtInCurated) {
                    onIncrementCloudDownload?.invoke(script.id)
                }
                selectedPreviewScript = null
            }
        )
    }

    // Sign-In required modal before publishing
    if (showSignInPromptDialog) {
        AlertDialog(
            onDismissRequest = { showSignInPromptDialog = false },
            containerColor = CyberPanelDark,
            title = { Text("Вход для публикации", color = TextPrimary) },
            text = {
                Text(
                    text = "Чтобы выложить свой скрипт в общий магазин DuckyScript Studio, войдите через Google.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { launchGoogleSignIn(openPublishAfter = true) },
                    enabled = !isSigningIn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberObsidian
                    )
                ) {
                    Text(if (isSigningIn) "Вход..." else "Войти через Google")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignInPromptDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    // Publish Script Dialog
    if (showPublishDialog && onPublishToCloud != null) {
        val defaultAuthor = preferredAuthorNick.ifBlank { currentUserDisplayName ?: "Кибер-Автор" }
        PublishScriptDialog(
            initialAuthor = defaultAuthor,
            activeEditorTab = activeEditorTab,
            onDismiss = { showPublishDialog = false },
            onPublish = { title, desc, cat, lang, code, author, tags ->
                scope.launch {
                    val result = onPublishToCloud(title, desc, cat, lang, code, author, tags)
                    result.onSuccess {
                        showPublishDialog = false
                        activeFilter = StoreFilterTab.COMMUNITY
                        onNotify("Скрипт «$title» опубликован в магазине!")
                    }.onFailure { err ->
                        onNotify(err.localizedMessage ?: "Не удалось опубликовать скрипт")
                    }
                }
            }
        )
    }
}

@Composable
private fun StoreScriptCard(
    script: StoreScriptItem,
    onPreview: () -> Unit,
    onOpenInEditor: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val categoryColor = categoryAccent(script.category)

    CyberCard(
        borderColor = categoryColor.copy(alpha = 0.45f),
        onClick = onPreview,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("store_script_card_${script.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = categoryColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = script.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = categoryColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = NeonCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = script.language.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (hasCmdOrHotkeyAction(script)) {
                    Surface(
                        color = NeonAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                Icons.Filled.Terminal,
                                contentDescription = null,
                                tint = NeonAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "CMD / HID",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonAmber
                            )
                        }
                    }
                }
                if (!script.builtInCurated) {
                    Surface(
                        color = NeonGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Сообщество",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Удалить свой скрипт",
                        tint = NeonCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = script.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Автор: ${script.authorName}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = script.description,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberObsidian, RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            Text(
                text = script.code.lines().take(3).joinToString("\n"),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = NeonCyan.copy(alpha = 0.9f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onToggleLike,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (script.likedByCurrentUser) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Нравится",
                        tint = if (script.likedByCurrentUser) NeonCrimson else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${script.likesCount}", color = TextPrimary)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "${script.downloadsCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
            }

            Button(
                onClick = onOpenInEditor,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = CyberObsidian
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Открыть", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StoreScriptPreviewDialog(
    script: StoreScriptItem,
    onDismiss: () -> Unit,
    onOpenInEditor: () -> Unit,
    onSaveToProjects: () -> Unit
) {
    val highlighted = remember(script.code, script.language) {
        SyntaxHighlighter.highlight(script.code, script.language, emptyList())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberPanelDark,
        title = {
            Column {
                Text(script.title, color = TextPrimary)
                Text(
                    text = "${script.category.label} • ${script.language.displayName} • ${script.authorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(script.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CyberObsidian, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = highlighted,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenInEditor,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = CyberObsidian
                )
            ) {
                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("В редактор")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(onClick = onSaveToProjects) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("В проекты")
                }
                TextButton(onClick = onDismiss) {
                    Text("Закрыть")
                }
            }
        }
    )
}

@Composable
private fun PublishScriptDialog(
    initialAuthor: String,
    activeEditorTab: EditorTab,
    onDismiss: () -> Unit,
    onPublish: (String, String, StoreCategory, ScriptLanguage, String, String, List<String>) -> Unit
) {
    var title by remember { mutableStateOf(activeEditorTab.fileName.substringBeforeLast('.')) }
    var description by remember { mutableStateOf("") }
    var authorName by remember { mutableStateOf(initialAuthor.take(40)) }
    var category by remember { mutableStateOf(StoreCategory.FUNNY) }
    var language by remember { mutableStateOf(activeEditorTab.language) }
    var code by remember { mutableStateOf(activeEditorTab.content) }
    var tagsInput by remember { mutableStateOf("cmd, community") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberPanelDark,
        title = { Text("Быстрая публикация скрипта", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Готовые CMD-заготовки (1 нажатие):", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "CMD-пранк: системный мем"
                            description = "Открывает командную строку через Win+R и печатает весёлую системную шутку."
                            category = StoreCategory.PRANK
                            language = ScriptLanguage.DUCKY_SCRIPT
                            code = "DELAY 400\nGUI r\nDELAY 550\nSTRING cmd /k \"color 0a & title DUCK_ALERT & echo QUACK! Time for coffee!\"\nENTER"
                            tagsInput = "cmd, пранк, юмор"
                            validationError = null
                        },
                        label = { Text("CMD-пранк") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "Красный терминал 03:13"
                            description = "Открывает мини-CMD красного цвета с атмосферным текстом и проверкой ping."
                            category = StoreCategory.SCARY
                            language = ScriptLanguage.DUCKY_SCRIPT
                            code = "DELAY 400\nGUI r\nDELAY 550\nSTRING cmd /k \"color 04 & mode con: cols=58 lines=15 & echo [03:13] SIGNAL DETECTED...\"\nENTER"
                            tagsInput = "cmd, хоррор, терминал"
                            validationError = null
                        },
                        label = { Text("CMD-хоррор") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            if (description.isBlank()) {
                                description = "Скрипт ${language.displayName} из DuckyScript Studio (${code.lines().size} строк) с автоматическими действиями."
                            }
                            if (title.trim().length < 3) {
                                title = "Скрипт ${language.shortBadge}"
                            }
                            validationError = null
                        },
                        label = { Text("Авто-описание") }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Название (3–80 символов)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; validationError = null },
                    label = { Text("Описание (или нажмите «Авто-описание»)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_description_input")
                )
                OutlinedTextField(
                    value = authorName,
                    onValueChange = { authorName = it },
                    label = { Text("Никнейм автора") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Категория:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StoreCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Text("Язык:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScriptLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { language = lang },
                            label = { Text(lang.shortBadge) }
                        )
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it; validationError = null },
                    label = { Text("Код скрипта") },
                    minLines = 4,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_code_input")
                )
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Теги через запятую (до 5)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanDesc = description.trim()
                    val cleanCode = code.trim()
                    if (cleanTitle.length !in 3..80) {
                        validationError = "Название должно содержать от 3 до 80 символов."
                        return@Button
                    }
                    if (cleanDesc.length !in 3..350) {
                        validationError = "Описание должно содержать от 3 до 350 символов."
                        return@Button
                    }
                    if (cleanCode.isEmpty() || cleanCode.length > 16000) {
                        validationError = "Код не может быть пустым или превышать 16 000 символов."
                        return@Button
                    }
                    val safety = CodeValidator.validate(cleanCode, language, strictSecurityScanner = true)
                    val fatalSec = safety.issues.firstOrNull {
                        it.severity == com.example.domain.model.IssueSeverity.SECURITY_BLOCK
                    }
                    if (fatalSec != null) {
                        validationError = "Запрещено правилами безопасности: ${fatalSec.message}"
                        return@Button
                    }
                    val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(5)
                    onPublish(
                        cleanTitle,
                        cleanDesc,
                        category,
                        language,
                        cleanCode,
                        authorName.trim().ifBlank { "Автор Ducky" },
                        tags
                    )
                },
                modifier = Modifier.testTag("publish_confirm_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = CyberObsidian
                )
            ) {
                Text("Опубликовать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

private fun categoryAccent(cat: StoreCategory): Color = when (cat) {
    StoreCategory.FUNNY -> NeonGreen
    StoreCategory.SCARY -> NeonCrimson
    StoreCategory.PRANK -> NeonAmber
    StoreCategory.CHAOS -> NeonViolet
    StoreCategory.UTILITY -> NeonCyan
}
