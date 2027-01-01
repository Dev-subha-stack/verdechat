package com.example.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.CallDirection
import com.example.data.CallType
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.FcmTokenManager
import com.example.data.MediaHelper
import com.example.data.MessageListenerService
import com.example.data.MessageNotificationState
import com.example.data.AppReleaseInfo
import com.example.data.AppUpdateManager
import com.example.data.MessagingRepository
import com.example.data.NotificationHelper
import com.example.data.PreferencesManager
import com.example.data.UiState
import com.example.data.VerdeAiClient
import com.example.data.authStateFlow
import com.example.data.deleteUserAccount
import com.example.data.signOut
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.TopAppBar
import com.example.ui.components.FeaturePausedState
import com.example.ui.components.MaintenanceBypassBanner
import com.example.ui.components.MaintenanceModeScreen
import com.example.ui.components.PublishUpdateDialog
import com.example.ui.components.SystemAnnouncementBanner
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.components.VerdeAiKnowledgeDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.rememberCameraCaptureLauncher
import com.example.ui.screens.ActiveCallSession
import com.example.ui.screens.AdminCenterScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.ArchivedChatsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallOverlayDialog
import com.example.ui.screens.CallsTab
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsTab
import com.example.ui.screens.CommunitiesTab
import com.example.ui.screens.IncomingCallDialog
import com.example.ui.screens.LockedChatsScreen
import com.example.ui.screens.MediaPreviewDialog
import com.example.ui.screens.MessageRequestsScreen
import com.example.ui.screens.PinSetupDialog
import com.example.ui.screens.PinVerifyDialog
import com.example.ui.screens.VerdeAiScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StarredMessagesScreen
import com.example.ui.screens.UpdatesTab
import com.example.ui.screens.isBiometricAvailable
import com.example.ui.theme.AppLayoutStyle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalAppLayoutStyle
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.ThemePreference
import com.example.ui.theme.UnreadBadgeGreen
import com.example.ui.theme.VerdeChatTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class HomeTab {
    CHATS, UPDATES, COMMUNITIES, CALLS
}

private sealed interface SubRoute {
    data object Home : SubRoute
    data class Chat(val chatId: String, val focusMessageId: String? = null) : SubRoute
    data object Settings : SubRoute
    data object Starred : SubRoute
    data object Archived : SubRoute
    data object LockedChats : SubRoute
    data object MessageRequests : SubRoute
    data class VerdeAi(val initialPrompt: String? = null) : SubRoute
    data object AdminPanel : SubRoute
}

@Composable
fun VerdeChatRoot(
    launchChatId: String? = null,
    onConsumeLaunchChatId: () -> Unit = {},
    launchCallSessionId: String? = null,
    launchAutoAnswerCall: Boolean = false,
    onConsumeLaunchCall: () -> Unit = {},
    launchOpenUpdateDialog: Boolean = false,
    onConsumeLaunchUpdateDialog: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { PreferencesManager(context) }
    val localTheme by prefs.themePreference.collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
    val localAccentId by prefs.accentColorId.collectAsStateWithLifecycle(initialValue = "emerald")
    val localLayoutStyleId by prefs.layoutStyleId.collectAsStateWithLifecycle(initialValue = AppLayoutStyle.CLASSIC.id)
    val localWallpaper by prefs.wallpaperId.collectAsStateWithLifecycle(initialValue = "doodle")
    val localCustomWallpaperPath by prefs.customWallpaperPath.collectAsStateWithLifecycle(initialValue = null)
    val localWallpaperDimAlpha by prefs.wallpaperDimAlpha.collectAsStateWithLifecycle(initialValue = 0.12f)
    val localReadReceipts by prefs.readReceipts.collectAsStateWithLifecycle(initialValue = true)
    val appLockEnabled by prefs.appLockEnabled.collectAsStateWithLifecycle(initialValue = false)
    val appLockPinHash by prefs.appLockPinHash.collectAsStateWithLifecycle(initialValue = null)
    val appLockUseBiometric by prefs.appLockUseBiometric.collectAsStateWithLifecycle(initialValue = false)
    val backgroundNotificationsEnabled by prefs.backgroundNotificationsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val downloadedMediaIds by prefs.downloadedMediaIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val chatWallpapers by prefs.chatWallpapers.collectAsStateWithLifecycle(initialValue = emptyMap())
    val lockedChatIds by prefs.lockedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val hideLockedChats by prefs.hideLockedChats.collectAsStateWithLifecycle(initialValue = false)
    val lockedChatsSecretCodeHash by prefs.lockedChatsSecretCodeHash.collectAsStateWithLifecycle(initialValue = null)

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val scope = rememberCoroutineScope()

    var isAppLocked by remember { mutableStateOf(false) }
    var coldStartLockChecked by remember { mutableStateOf(false) }
    var lastBackgroundedAtMs by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(appLockEnabled, appLockPinHash) {
        if (!coldStartLockChecked && appLockEnabled && !appLockPinHash.isNullOrBlank()) {
            coldStartLockChecked = true
            isAppLocked = true
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, appLockEnabled, appLockPinHash) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundedAtMs = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_START -> {
                    val stoppedAt = lastBackgroundedAtMs
                    if (appLockEnabled && !appLockPinHash.isNullOrBlank() && stoppedAt != null) {
                        if (System.currentTimeMillis() - stoppedAt > 5_000L) {
                            isAppLocked = true
                        }
                    }
                    lastBackgroundedAtMs = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    VerdeChatTheme(
        themePreference = localTheme,
        accentColorId = localAccentId,
        layoutStyleId = localLayoutStyleId,
    ) {
        val showLockGate = isAppLocked && appLockEnabled && !appLockPinHash.isNullOrBlank()
        if (showLockGate) {
            AppLockScreen(
                storedPinHash = appLockPinHash,
                biometricEnabled = appLockUseBiometric,
                onUnlocked = { isAppLocked = false },
            )
            return@VerdeChatTheme
        }

        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = {},
            )
        } else {
            key(user.uid) {
                AuthenticatedApp(
                    user = user,
                    prefs = prefs,
                    localTheme = localTheme,
                    localAccentId = localAccentId,
                    localLayoutStyleId = localLayoutStyleId,
                    onApplyLayoutStyle = { id -> scope.launch { prefs.setLayoutStyleId(id) } },
                    localWallpaper = localWallpaper,
                    localCustomWallpaperPath = localCustomWallpaperPath,
                    localWallpaperDimAlpha = localWallpaperDimAlpha,
                    localReadReceipts = localReadReceipts,
                    appLockEnabled = appLockEnabled,
                    appLockPinHash = appLockPinHash,
                    appLockUseBiometric = appLockUseBiometric,
                    onSetAppLockPin = { pin ->
                        coldStartLockChecked = true
                        scope.launch { prefs.setAppLockPin(pin) }
                    },
                    onDisableAppLock = {
                        isAppLocked = false
                        scope.launch { prefs.clearAppLock() }
                    },
                    onAppLockBiometricChanged = { enabled ->
                        scope.launch { prefs.setAppLockUseBiometric(enabled) }
                    },
                    backgroundNotificationsEnabled = backgroundNotificationsEnabled,
                    onBackgroundNotificationsChanged = { enabled ->
                        scope.launch { prefs.setBackgroundNotificationsEnabled(enabled) }
                    },
                    downloadedMediaIds = downloadedMediaIds,
                    chatWallpapers = chatWallpapers,
                    lockedChatIds = lockedChatIds,
                    hideLockedChats = hideLockedChats,
                    lockedChatsSecretCodeHash = lockedChatsSecretCodeHash,
                    launchChatId = launchChatId,
                    onConsumeLaunchChatId = onConsumeLaunchChatId,
                    launchCallSessionId = launchCallSessionId,
                    launchAutoAnswerCall = launchAutoAnswerCall,
                    onConsumeLaunchCall = onConsumeLaunchCall,
                    launchOpenUpdateDialog = launchOpenUpdateDialog,
                    onConsumeLaunchUpdateDialog = onConsumeLaunchUpdateDialog,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedApp(
    user: FirebaseUser,
    prefs: PreferencesManager,
    localTheme: ThemePreference,
    localAccentId: String,
    localLayoutStyleId: String,
    onApplyLayoutStyle: (String) -> Unit,
    localWallpaper: String,
    localCustomWallpaperPath: String?,
    localWallpaperDimAlpha: Float,
    localReadReceipts: Boolean,
    appLockEnabled: Boolean,
    appLockPinHash: String?,
    appLockUseBiometric: Boolean,
    onSetAppLockPin: (String) -> Unit,
    onDisableAppLock: () -> Unit,
    onAppLockBiometricChanged: (Boolean) -> Unit,
    backgroundNotificationsEnabled: Boolean,
    onBackgroundNotificationsChanged: (Boolean) -> Unit,
    downloadedMediaIds: Set<String>,
    chatWallpapers: Map<String, String>,
    lockedChatIds: Set<String>,
    hideLockedChats: Boolean,
    lockedChatsSecretCodeHash: String?,
    launchChatId: String?,
    onConsumeLaunchChatId: () -> Unit,
    launchCallSessionId: String?,
    launchAutoAnswerCall: Boolean,
    onConsumeLaunchCall: () -> Unit,
    launchOpenUpdateDialog: Boolean,
    onConsumeLaunchUpdateDialog: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingUpdateRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var showPublishUpdateDialog by remember { mutableStateOf(false) }
    var currentPublishedRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var isPublishingUpdate by remember { mutableStateOf(false) }
    var showAiKnowledgeDialog by remember { mutableStateOf(false) }
    var currentAiKnowledge by remember { mutableStateOf("") }
    var isSavingAiKnowledge by remember { mutableStateOf(false) }

    LaunchedEffect(user.uid) {
        VerdeAiClient.refreshDynamicKnowledge(context)
    }

    LaunchedEffect(user.uid, launchOpenUpdateDialog) {
        if (launchOpenUpdateDialog) {
            onConsumeLaunchUpdateDialog()
            val cached = AppUpdateManager.getPendingUpdate(context)
            if (cached != null) {
                pendingUpdateRelease = cached
            } else {
                AppUpdateManager.checkAndStoreUpdate(context, fromScheduledAlarm = false)
                    .onSuccess { remote ->
                        if (remote != null && remote.latestVersionCode > com.example.BuildConfig.VERSION_CODE) {
                            pendingUpdateRelease = remote
                        }
                    }
            }
        } else if (AppUpdateManager.shouldShowPopup(context)) {
            pendingUpdateRelease = AppUpdateManager.getPendingUpdate(context)
        }
    }

    val vm: MessagingViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                MessagingViewModel(app.applicationContext, MessagingRepository(app.applicationContext), user.uid)
            }
        },
    )

    val isAdminUser = remember(user.email, user.isEmailVerified) {
        com.example.data.isVerdeAdminUser(user.email, user.isEmailVerified)
    }

    val verdeAiVm: VerdeAiViewModel = viewModel(
        key = "verde_ai_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                VerdeAiViewModel(app.applicationContext, user.uid, isAdmin = isAdminUser)
            }
        },
    )
    val verdeAiMode by verdeAiVm.activeMode.collectAsStateWithLifecycle()
    val verdeAiMessages by verdeAiVm.messages.collectAsStateWithLifecycle()
    val verdeAiStreaming by verdeAiVm.streamingReply.collectAsStateWithLifecycle()
    val verdeAiGenerating by verdeAiVm.isGenerating.collectAsStateWithLifecycle()
    val verdeAiFollowUps by verdeAiVm.followUpSuggestions.collectAsStateWithLifecycle()
    val verdeAiError by verdeAiVm.errorMessage.collectAsStateWithLifecycle()
    val verdeAiMemories by verdeAiVm.personalMemories.collectAsStateWithLifecycle()
    val verdeAiDailyImagesUsed by verdeAiVm.dailyImageCount.collectAsStateWithLifecycle()
    val verdeAiTruncated by verdeAiVm.isLastReplyTruncated.collectAsStateWithLifecycle()
    var pendingVerdeAiPrompt by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(user.uid) {
        vm.ensureInitialized(user)
    }

    LaunchedEffect(vm) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val userPrivateState by vm.userPrivate.collectAsStateWithLifecycle()
    val publicUsersState by vm.publicUsers.collectAsStateWithLifecycle()
    val chatsState by vm.chats.collectAsStateWithLifecycle()
    val statusesState by vm.statuses.collectAsStateWithLifecycle()
    val acceptedPeerUids by vm.acceptedPeerUids.collectAsStateWithLifecycle()
    val channelsState by vm.channels.collectAsStateWithLifecycle()
    val communitiesState by vm.communities.collectAsStateWithLifecycle()
    val callsState by vm.callLogs.collectAsStateWithLifecycle()
    val optimisticReadFingerprints by vm.optimisticReadFingerprints.collectAsStateWithLifecycle()
    val incomingCall by vm.incomingCall.collectAsStateWithLifecycle()
    val downloadingProgress by vm.downloadingProgress.collectAsStateWithLifecycle()
    val chatLists by vm.chatLists.collectAsStateWithLifecycle()
    val myFeedbackReports by vm.myFeedbackReports.collectAsStateWithLifecycle()
    val adminFeedbackReports by vm.adminFeedbackReports.collectAsStateWithLifecycle()
    val systemStatus by vm.systemStatus.collectAsStateWithLifecycle()
    val featureFlags by vm.featureFlags.collectAsStateWithLifecycle()
    val adminOverviewStats by vm.adminOverviewStats.collectAsStateWithLifecycle()
    val dismissedAnnouncementId by prefs.dismissedAnnouncementId.collectAsStateWithLifecycle(initialValue = null)
    val adminOpenReportCount = remember(adminFeedbackReports) {
        adminFeedbackReports.count { com.example.data.FeedbackStatus.fromRaw(it.status) == com.example.data.FeedbackStatus.OPEN }
    }

    val userPrivate = (userPrivateState as? UiState.Success)?.data
    val allChats = (chatsState as? UiState.Success)?.data ?: emptyList()
    val publicUsers = (publicUsersState as? UiState.Success)?.data ?: emptyList()

    // Sync Firestore user settings to local DataStore theme/wallpaper/accent
    LaunchedEffect(
        userPrivate?.themeMode,
        userPrivate?.accentColorId,
        userPrivate?.wallpaperId,
        userPrivate?.readReceipts,
    ) {
        userPrivate?.let {
            prefs.setThemePreference(ThemePreference.fromRaw(it.themeMode))
            prefs.setAccentColorId(it.accentColorId)
            prefs.setWallpaperId(it.wallpaperId)
            prefs.setReadReceipts(it.readReceipts)
        }
    }

    var activeTab by remember { mutableStateOf(HomeTab.CHATS) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.Home) }
    var chatReturnRoute by remember { mutableStateOf<SubRoute>(SubRoute.Home) }
    var activeCall by remember { mutableStateOf<ActiveCallSession?>(null) }
    var pendingQuickPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var isEncodingQuickPhoto by remember { mutableStateOf(false) }
    var pendingQuickPhotoPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isLockedFolderUnlocked by remember { mutableStateOf(false) }
    var showUnlockLockedFolderDialog by remember { mutableStateOf(false) }
    var pendingLockChatId by remember { mutableStateOf<String?>(null) }
    var showSetupPinForChatLock by remember { mutableStateOf(false) }
    var globalSearchQuery by remember { mutableStateOf("") }

    val unlockedChats = remember(allChats, lockedChatIds) {
        allChats.filter { it.id !in lockedChatIds }
    }
    val archivedChats = remember(unlockedChats, user.uid) {
        unlockedChats.filter { user.uid in it.archivedBy && !it.isPendingRequest() && !it.isDeclinedRequest() }
    }
    val incomingRequests = remember(unlockedChats, user.uid) {
        unlockedChats
            .filter { it.isPendingIncomingFor(user.uid) && it.requestIntroSent }
            .sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
    }
    val defaultVisibleChats = remember(unlockedChats, user.uid) {
        unlockedChats.filter { !it.isPendingIncomingFor(user.uid) && !it.isDeclinedRequest() }
    }
    val lockedChats = remember(allChats, lockedChatIds) {
        allChats.filter { it.id in lockedChatIds }
    }
    val messageSearchHits by remember(unlockedChats, globalSearchQuery) {
        vm.globalSearchMessages(unlockedChats, globalSearchQuery)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val openLockedChatsPage: () -> Unit = {
        if (appLockPinHash.isNullOrBlank()) {
            isLockedFolderUnlocked = true
            subRoute = SubRoute.LockedChats
        } else {
            showUnlockLockedFolderDialog = true
        }
    }

    val requestToggleLockChat: (ChatThread, Boolean) -> Unit = { targetChat, lock ->
        if (!lock) {
            scope.launch { prefs.setChatLocked(targetChat.id, false) }
            vm.emitNotice("Chat unlocked")
        } else if (appLockPinHash.isNullOrBlank()) {
            pendingLockChatId = targetChat.id
            showSetupPinForChatLock = true
        } else {
            scope.launch { prefs.setChatLocked(targetChat.id, true) }
            if (subRoute !is SubRoute.LockedChats) {
                isLockedFolderUnlocked = false
            }
            vm.emitNotice("Chat moved to Locked chats")
        }
    }

    LaunchedEffect(activeCall?.sessionId) {
        vm.setActiveCallSessionId(activeCall?.sessionId)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && backgroundNotificationsEnabled) {
            MessageListenerService.start(context)
        }
    }

    LaunchedEffect(user.uid, backgroundNotificationsEnabled) {
        NotificationHelper.ensureChannel(context)
        MessageListenerService.ensureBackgroundChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (backgroundNotificationsEnabled) {
            MessageListenerService.start(context)
            FcmTokenManager.syncCurrentToken(context, user.uid)
        } else {
            MessageListenerService.stop(context)
            FcmTokenManager.unregisterCurrentToken(context, user.uid)
        }
    }

    val selfPhotoUrl = userPrivate?.photoUrl ?: user.photoUrl?.toString()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, vm, lockedChatIds) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.setAppForeground(true)
                Lifecycle.Event.ON_STOP -> {
                    vm.setAppForeground(false)
                    isLockedFolderUnlocked = false
                    if (subRoute is SubRoute.LockedChats ||
                        (subRoute as? SubRoute.Chat)?.chatId in lockedChatIds ||
                        chatReturnRoute is SubRoute.LockedChats
                    ) {
                        subRoute = SubRoute.Home
                        chatReturnRoute = SubRoute.Home
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.setAppForeground(false)
        }
    }

    LaunchedEffect(launchChatId) {
        if (!launchChatId.isNullOrBlank()) {
            activeTab = HomeTab.CHATS
            chatReturnRoute = SubRoute.Home
            subRoute = SubRoute.Chat(launchChatId)
            NotificationHelper.cancelNotification(context, launchChatId)
            onConsumeLaunchChatId()
        }
    }

    LaunchedEffect(launchCallSessionId, launchAutoAnswerCall) {
        if (!launchCallSessionId.isNullOrBlank()) {
            vm.openIncomingCallFromNotification(
                sessionId = launchCallSessionId,
                autoAnswer = launchAutoAnswerCall,
                onAutoAnswer = { session ->
                    vm.setActiveCallSessionId(session.id)
                    activeCall = ActiveCallSession(
                        peerUid = session.callerUid,
                        peerName = session.callerName,
                        peerPhotoUrl = session.callerPhotoUrl,
                        callType = CallType.fromRaw(session.callType),
                        sessionId = session.id,
                        isCaller = false,
                        offerSdp = session.offerSdp,
                    )
                },
            )
            onConsumeLaunchCall()
        }
    }

    val launchQuickCamera = rememberCameraCaptureLauncher(
        onPhotoCaptured = { uri -> pendingQuickPhotoUri = uri },
        onError = { msg -> vm.emitNotice(msg) },
    )

    val isChatUnread: (ChatThread) -> Boolean = { chat ->
        chat.isUnreadFor(user.uid) &&
            optimisticReadFingerprints[chat.id] != vm.chatMessageFingerprint(chat)
    }

    val unreadChatCount = remember(allChats, user.uid, optimisticReadFingerprints) {
        allChats.count { chat ->
            user.uid !in chat.archivedBy && isChatUnread(chat)
        }
    }

    val effectiveWallpaper = userPrivate?.wallpaperId ?: localWallpaper
    val effectiveAccentId = userPrivate?.accentColorId ?: localAccentId
    val effectiveReadReceipts = userPrivate?.readReceipts ?: localReadReceipts
    val effectiveTheme = userPrivate?.themeMode?.let { ThemePreference.fromRaw(it) } ?: localTheme

    if (systemStatus.maintenanceEnabled && !vm.isAdmin) {
        MaintenanceModeScreen(
            config = systemStatus,
            onRetry = { vm.emitNotice("Still in maintenance — checking automatically") },
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        val selectedChatId = (subRoute as? SubRoute.Chat)?.chatId
            ?: if (isExpanded) defaultVisibleChats.firstOrNull()?.id else null
        val visibleOpenChatId = when {
            subRoute is SubRoute.Chat -> (subRoute as SubRoute.Chat).chatId
            isExpanded && activeTab == HomeTab.CHATS && subRoute is SubRoute.Home -> defaultVisibleChats.firstOrNull()?.id
            else -> null
        }

        LaunchedEffect(visibleOpenChatId, allChats) {
            vm.setOpenChatId(visibleOpenChatId)
            if (!visibleOpenChatId.isNullOrBlank()) {
                NotificationHelper.cancelNotification(context, visibleOpenChatId)
                allChats.firstOrNull { it.id == visibleOpenChatId }?.let { vm.markChatOpened(it) }
            }
        }

        val effectiveRoute: SubRoute = if (!isExpanded) {
            subRoute
        } else {
            when (subRoute) {
                is SubRoute.Settings -> SubRoute.Settings
                is SubRoute.AdminPanel -> if (vm.isAdmin) SubRoute.AdminPanel else SubRoute.Home
                is SubRoute.Starred -> SubRoute.Starred
                is SubRoute.Archived -> SubRoute.Archived
                is SubRoute.LockedChats -> SubRoute.LockedChats
                is SubRoute.MessageRequests -> SubRoute.MessageRequests
                is SubRoute.VerdeAi -> subRoute
                is SubRoute.Chat -> if (chatReturnRoute != SubRoute.Home) subRoute else SubRoute.Home
                else -> SubRoute.Home
            }
        }

        AnimatedContent(
            targetState = effectiveRoute,
            transitionSpec = {
                val forward = targetState !is SubRoute.Home
                if (forward) {
                    (slideInHorizontally(
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        initialOffsetX = { fullWidth -> (fullWidth * 0.28f).toInt() },
                    ) + fadeIn(tween(170))) togetherWith (slideOutHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        targetOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() },
                    ) + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        initialOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() },
                    ) + fadeIn(tween(170))) togetherWith (slideOutHorizontally(
                        animationSpec = spring(
                            dampingRatio = 0.9f,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        targetOffsetX = { fullWidth -> (fullWidth * 0.28f).toInt() },
                    ) + fadeOut(tween(140)))
                }
            },
            label = "subRouteTransition",
        ) { route ->
        if (route is SubRoute.Settings) {
            BackHandler { subRoute = SubRoute.Home }
            SettingsScreen(
                userPrivate = userPrivate,
                themePreference = effectiveTheme,
                accentColorId = effectiveAccentId,
                layoutStyleId = localLayoutStyleId,
                onApplyLayoutStyle = onApplyLayoutStyle,
                wallpaperId = effectiveWallpaper,
                customWallpaperPath = localCustomWallpaperPath,
                wallpaperDimAlpha = localWallpaperDimAlpha,
                readReceipts = effectiveReadReceipts,
                appLockEnabled = appLockEnabled,
                appLockPinHash = appLockPinHash,
                appLockUseBiometric = appLockUseBiometric,
                onBack = { subRoute = SubRoute.Home },
                onUpdateProfile = { name, about -> vm.updateProfile(displayName = name, about = about) },
                onUpdateCustomAvatar = { dataUrl, reset -> vm.updateCustomAvatar(dataUrl, reset) },
                onApplyThemeAndWallpaper = { theme, accentId, wpId, customPath, dimAlpha ->
                    scope.launch {
                        prefs.setThemePreference(theme)
                        prefs.setAccentColorId(accentId)
                        prefs.setWallpaperId(wpId)
                        prefs.setCustomWallpaperPath(customPath)
                        prefs.setWallpaperDimAlpha(dimAlpha)
                    }
                    vm.updateProfile(
                        themeMode = theme.name,
                        accentColorId = accentId,
                        wallpaperId = wpId,
                    )
                },
                onReadReceiptsChanged = { enabled ->
                    scope.launch { prefs.setReadReceipts(enabled) }
                    vm.updateProfile(readReceipts = enabled)
                },
                publicUsers = publicUsers,
                lockedChatsCount = lockedChatIds.size,
                onUpdatePrivacyVisibility = { lastSeen, online ->
                    vm.updateProfile(lastSeenVisibility = lastSeen, onlineVisibility = online)
                },
                onToggleBlockUser = { targetUid, displayName, block ->
                    vm.toggleBlockUser(targetUid, displayName, block)
                },
                onOpenStarredMessages = { subRoute = SubRoute.Starred },
                onSetAppLockPin = onSetAppLockPin,
                onDisableAppLock = onDisableAppLock,
                onAppLockBiometricChanged = onAppLockBiometricChanged,
                backgroundNotificationsEnabled = backgroundNotificationsEnabled,
                onBackgroundNotificationsChanged = onBackgroundNotificationsChanged,
                onTestNotification = {
                    val targetChat = allChats.firstOrNull()
                    if (targetChat != null) {
                        val isGroup = ChatType.fromRaw(targetChat.chatType) != ChatType.DIRECT
                        val peerUid = targetChat.memberUids.firstOrNull { it != user.uid }.orEmpty()
                        val avatarUrl = targetChat.resolveAvatarUrl(user.uid, publicUsers, selfPhotoUrl)
                        NotificationHelper.showIncomingMessageNotification(
                            context = context,
                            chatId = targetChat.id,
                            chatTitle = targetChat.resolveDisplayName(user.uid),
                            senderName = targetChat.resolveDisplayName(user.uid),
                            senderId = peerUid,
                            senderPhotoUrl = avatarUrl,
                            isGroup = isGroup,
                            messageText = "Hey! Try replying directly from this notification.",
                            memberUids = targetChat.memberUids,
                        )
                        scope.launch { snackbarHostState.showSnackbar("Notification posted — pull down the shade to reply!") }
                    }
                },
                isAdmin = vm.isAdmin,
                myFeedbackReports = myFeedbackReports,
                adminOpenReportCount = adminOpenReportCount,
                onSubmitFeedback = { cat, sub, msg, ver, dev, done ->
                    vm.submitFeedback(cat, sub, msg, ver, dev, done)
                },
                onOpenAdminPanel = {
                    if (vm.isAdmin) subRoute = SubRoute.AdminPanel
                },
                isCheckingUpdates = isCheckingUpdates,
                onCheckForUpdates = {
                    scope.launch {
                        isCheckingUpdates = true
                        AppUpdateManager.checkAndStoreUpdate(context, fromScheduledAlarm = false)
                            .onSuccess { remote ->
                                if (remote != null && remote.latestVersionCode > com.example.BuildConfig.VERSION_CODE) {
                                    pendingUpdateRelease = remote
                                } else {
                                    snackbarHostState.showSnackbar("You're on the latest version (v${com.example.BuildConfig.VERSION_NAME})")
                                }
                            }
                            .onFailure {
                                snackbarHostState.showSnackbar("Could not check for updates right now")
                            }
                        isCheckingUpdates = false
                    }
                },
                onOpenPublishUpdate = {
                    if (vm.isAdmin) {
                        scope.launch {
                            AppUpdateManager.fetchLatestRelease(context).onSuccess { existing ->
                                currentPublishedRelease = existing
                            }
                            showPublishUpdateDialog = true
                        }
                    }
                },
                onOpenAiKnowledge = {
                    if (vm.isAdmin) {
                        scope.launch {
                            currentAiKnowledge = VerdeAiClient.refreshDynamicKnowledge(context, force = true)
                                .getOrElse { VerdeAiClient.getCachedKnowledge(context) }
                            showAiKnowledgeDialog = true
                        }
                    }
                },
                onSignOut = {
                    MessageListenerService.stop(context)
                    NotificationHelper.clearAllChatNotifications(context)
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        beforeSignOut = {
                            FcmTokenManager.unregisterCurrentToken(context, user.uid)
                        },
                    )
                },
                onDeleteAccount = { onErr, onFinished ->
                    deleteUserAccount(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        beforeCleanup = {
                            MessageListenerService.stop(context)
                            NotificationHelper.clearAllChatNotifications(context)
                        },
                        onSuccess = {
                            onFinished()
                        },
                        onError = { errMsg ->
                            onErr(errMsg)
                            onFinished()
                        },
                    )
                },
            )
        } else if (route is SubRoute.AdminPanel && vm.isAdmin) {
            AdminCenterScreen(
                overviewStatsState = adminOverviewStats,
                systemStatus = systemStatus,
                featureFlags = featureFlags,
                reports = adminFeedbackReports,
                channelsState = channelsState,
                onRefreshStats = { vm.refreshAdminOverviewStats() },
                onSaveSystemStatus = { config, done -> vm.saveSystemStatus(config, done) },
                onSaveFeatureFlags = { flags, done -> vm.saveFeatureFlags(flags, done) },
                onUpdateReportStatus = { reportId, status, note ->
                    vm.updateFeedbackStatus(reportId, status, note)
                },
                onDeleteReport = { reportId ->
                    vm.deleteFeedbackReport(reportId)
                },
                onObserveChannelPosts = { chId ->
                    vm.postsForChannel(chId).collectAsStateWithLifecycle().value
                },
                onDeleteChannelPost = { chId, postId ->
                    vm.deleteChannelPostAsAdmin(chId, postId)
                },
                onDeleteChannel = { chId, chName ->
                    vm.deleteChannelAsAdmin(chId, chName)
                },
                onOpenPublishUpdate = {
                    scope.launch {
                        AppUpdateManager.fetchLatestRelease(context).onSuccess { existing ->
                            currentPublishedRelease = existing
                        }
                        showPublishUpdateDialog = true
                    }
                },
                onOpenAiKnowledge = {
                    scope.launch {
                        currentAiKnowledge = VerdeAiClient.refreshDynamicKnowledge(context, force = true)
                            .getOrElse { VerdeAiClient.getCachedKnowledge(context) }
                        showAiKnowledgeDialog = true
                    }
                },
                onBack = { subRoute = SubRoute.Settings },
            )
        } else if (route is SubRoute.Archived) {
            ArchivedChatsScreen(
                archivedChats = archivedChats,
                currentUserId = user.uid,
                selfPhotoUrl = selfPhotoUrl,
                publicUsers = publicUsers,
                selectedChatId = (subRoute as? SubRoute.Chat)?.chatId,
                isChatUnread = isChatUnread,
                onBack = {
                    chatReturnRoute = SubRoute.Home
                    subRoute = SubRoute.Home
                },
                onOpenChat = { cid ->
                    allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                    chatReturnRoute = SubRoute.Archived
                    subRoute = SubRoute.Chat(cid)
                },
                onToggleChatFlag = { chat, field -> vm.toggleChatFlag(chat, field) },
                onToggleLockChat = requestToggleLockChat,
            )
        } else if (route is SubRoute.MessageRequests) {
            MessageRequestsScreen(
                currentUserId = user.uid,
                selfPhotoUrl = selfPhotoUrl,
                requests = incomingRequests,
                publicUsers = publicUsers,
                onBack = {
                    chatReturnRoute = SubRoute.Home
                    subRoute = SubRoute.Home
                },
                onOpenRequest = { cid ->
                    chatReturnRoute = SubRoute.MessageRequests
                    subRoute = SubRoute.Chat(cid)
                },
            )
        } else if (route is SubRoute.VerdeAi) {
            BackHandler { subRoute = SubRoute.Home }
            if (!featureFlags.verdeAiEnabled) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("VerdeAI") },
                            navigationIcon = {
                                androidx.compose.material3.IconButton(onClick = { subRoute = SubRoute.Home }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                        )
                    },
                ) { pad ->
                    FeaturePausedState(
                        featureName = "VerdeAI",
                        modifier = Modifier.padding(pad),
                    )
                }
            } else {
                LaunchedEffect(Unit) {
                    VerdeAiClient.refreshDynamicKnowledge(context)
                }
                VerdeAiScreen(
                    activeMode = verdeAiMode,
                    messages = verdeAiMessages,
                    streamingReply = verdeAiStreaming,
                    isGenerating = verdeAiGenerating,
                    followUpSuggestions = verdeAiFollowUps,
                    errorMessage = verdeAiError,
                    personalMemories = verdeAiMemories,
                    initialPrompt = pendingVerdeAiPrompt,
                    onConsumeInitialPrompt = { pendingVerdeAiPrompt = null },
                    onSelectMode = { mode -> verdeAiVm.setMode(mode) },
                    onSendPrompt = { prompt, imageUri -> verdeAiVm.sendPrompt(prompt, imageUri) },
                    onAddMemory = { fact -> verdeAiVm.addMemory(fact) },
                    onRemoveMemory = { idx -> verdeAiVm.removeMemory(idx) },
                    onClearMemories = { verdeAiVm.clearMemories() },
                    onStopGenerating = { verdeAiVm.stopGenerating() },
                    onRetryLast = { verdeAiVm.retryLast() },
                    onRegenerateLast = { verdeAiVm.regenerateLast() },
                    onClearConversation = { verdeAiVm.clearConversation { vm.emitNotice("VerdeAI chat cleared") } },
                    onDismissError = { verdeAiVm.dismissError() },
                    onNotice = { msg -> vm.emitNotice(msg) },
                    onBack = { subRoute = SubRoute.Home },
                    isAdmin = vm.isAdmin,
                    dailyImagesUsed = verdeAiDailyImagesUsed,
                    isLastReplyTruncated = verdeAiTruncated,
                    onContinueGenerating = { verdeAiVm.continueGenerating() },
                    onGenerateImage = { prompt -> verdeAiVm.generateImage(prompt) },
                    onSaveGeneratedImage = { dataUrl ->
                        verdeAiVm.saveGeneratedImageToGallery(dataUrl) { res ->
                            res.onSuccess {
                                vm.emitNotice("Saved to Pictures/VerdeAI")
                            }.onFailure { err ->
                                vm.emitNotice(err.localizedMessage ?: "Could not save image")
                            }
                        }
                    },
                )
            }
        } else if (route is SubRoute.LockedChats) {
            LockedChatsScreen(
                lockedChats = lockedChats,
                currentUserId = user.uid,
                selfPhotoUrl = selfPhotoUrl,
                publicUsers = publicUsers,
                selectedChatId = (subRoute as? SubRoute.Chat)?.chatId,
                hideLockedChats = hideLockedChats,
                hasSecretCode = !lockedChatsSecretCodeHash.isNullOrBlank(),
                isChatUnread = isChatUnread,
                onBack = {
                    isLockedFolderUnlocked = false
                    chatReturnRoute = SubRoute.Home
                    subRoute = SubRoute.Home
                },
                onOpenChat = { cid ->
                    allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                    chatReturnRoute = SubRoute.LockedChats
                    subRoute = SubRoute.Chat(cid)
                },
                onToggleChatFlag = { chat, field -> vm.toggleChatFlag(chat, field) },
                onUnlockChat = { chat -> requestToggleLockChat(chat, false) },
                onSetHideLockedChats = { hidden ->
                    scope.launch { prefs.setHideLockedChats(hidden) }
                    vm.emitNotice(
                        if (hidden) "Locked chats hidden — type your secret code in Search to open"
                        else "Locked chats row is now visible"
                    )
                },
                onSetSecretCode = { code, hideNow ->
                    scope.launch { prefs.setLockedChatsSecretCode(code, hideNow = hideNow) }
                    vm.emitNotice(
                        if (hideNow) "Secret code saved & locked chats hidden"
                        else "Secret code updated"
                    )
                },
                onClearSecretCode = {
                    scope.launch { prefs.clearLockedChatsSecretCode() }
                    vm.emitNotice("Secret code removed")
                },
            )
        } else if (route is SubRoute.Starred) {
            BackHandler { subRoute = SubRoute.Home }
            val visibleChatsForStarred = remember(allChats, lockedChatIds, isLockedFolderUnlocked) {
                if (isLockedFolderUnlocked) allChats else allChats.filter { it.id !in lockedChatIds }
            }
            val chatIds = remember(visibleChatsForStarred) { visibleChatsForStarred.map { it.id } }
            val allStarred by remember(chatIds) {
                vm.allStarredMessages(chatIds)
            }.collectAsStateWithLifecycle(initialValue = emptyList())

            StarredMessagesScreen(
                starredMessages = allStarred,
                chats = visibleChatsForStarred,
                currentUserId = user.uid,
                onBack = { subRoute = SubRoute.Home },
                onOpenChat = { cid ->
                    allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                    chatReturnRoute = SubRoute.Home
                    subRoute = SubRoute.Chat(cid)
                },
                onOpenChatAtMessage = { cid, mid ->
                    allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                    chatReturnRoute = SubRoute.Home
                    subRoute = SubRoute.Chat(cid, focusMessageId = mid)
                },
                onUnstarMessage = { cid, msg -> vm.toggleStar(cid, msg) },
            )
        } else if (route is SubRoute.Chat && (!isExpanded || chatReturnRoute != SubRoute.Home)) {
            val chatId = route.chatId
            val chat = allChats.firstOrNull { it.id == chatId }
            val backTarget = chatReturnRoute
            BackHandler { subRoute = backTarget }
            if (chat != null) {
                ChatDetailHost(
                    chat = chat,
                    allChats = allChats,
                    vm = vm,
                    prefs = prefs,
                    publicUsers = publicUsers,
                    selfPhotoUrl = selfPhotoUrl,
                    themePreference = effectiveTheme,
                    accentColorId = effectiveAccentId,
                    defaultWallpaperId = effectiveWallpaper,
                    chatWallpaperOverride = chatWallpapers[chat.id],
                    customWallpaperPath = localCustomWallpaperPath,
                    wallpaperDimAlpha = localWallpaperDimAlpha,
                    downloadedMediaIds = downloadedMediaIds,
                    downloadingProgress = downloadingProgress,
                    readReceipts = effectiveReadReceipts,
                    showBackButton = true,
                    onBack = { subRoute = backTarget },
                    onStartCall = { type ->
                        if (!featureFlags.callsEnabled) {
                            vm.emitNotice("Calls are temporarily paused")
                            return@ChatDetailHost
                        }
                        val peerUid = chat.memberUids.firstOrNull { it != user.uid }
                        if (peerUid == null) {
                            vm.emitNotice("Cannot place a call to yourself. Pick another contact to call.")
                        } else {
                            val groupMembers = if (ChatType.fromRaw(chat.chatType) != ChatType.DIRECT) {
                                chat.memberUids.mapNotNull { uid ->
                                    publicUsers.firstOrNull { it.userId == uid }
                                        ?: chat.memberNames[uid]?.let { name -> com.example.data.UserPublic(userId = uid, displayName = name) }
                                }
                            } else emptyList()
                            activeCall = ActiveCallSession(
                                peerUid = peerUid,
                                peerName = chat.resolveDisplayName(user.uid),
                                peerPhotoUrl = chat.resolveAvatarUrl(user.uid, publicUsers, selfPhotoUrl),
                                callType = type,
                                groupParticipants = groupMembers,
                            )
                        }
                    },
                    onOpenWallpaperSettings = { subRoute = SubRoute.Settings },
                    onOpenStarredMessages = { subRoute = SubRoute.Starred },
                    initialFocusMessageId = route.focusMessageId,
                    userPrivate = userPrivate,
                    isChatLocked = chat.id in lockedChatIds,
                    onToggleLockChat = { requestToggleLockChat(chat, chat.id !in lockedChatIds) },
                    gifsEnabled = featureFlags.gifsEnabled,
                    stickersEnabled = featureFlags.stickersEnabled,
                )
            } else {
                LaunchedEffect(Unit) { subRoute = backTarget }
            }
        } else {
            // Main tabbed layout (with NavigationRail on Expanded screens, NavigationBar on Compact/Medium)
            val verde = LocalVerdeColors.current
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isExpanded) {
                        val layoutStyle = LocalAppLayoutStyle.current
                        val isModernCard = layoutStyle == AppLayoutStyle.MODERN_CARD
                        val isCompactPro = layoutStyle == AppLayoutStyle.COMPACT_PRO
                        val navItemsContent: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                            HomeTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val label = when (tab) {
                                    HomeTab.CHATS -> stringResource(R.string.tab_chats)
                                    HomeTab.UPDATES -> stringResource(R.string.tab_updates)
                                    HomeTab.COMMUNITIES -> stringResource(R.string.tab_communities)
                                    HomeTab.CALLS -> stringResource(R.string.tab_calls)
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = verde.navIndicatorBg,
                                        selectedIconColor = verde.navIndicatorIcon,
                                        selectedTextColor = verde.textPrimary,
                                        unselectedIconColor = verde.textPrimary.copy(alpha = 0.78f),
                                        unselectedTextColor = verde.textPrimary.copy(alpha = 0.78f),
                                    ),
                                    icon = {
                                        val icon = when (tab) {
                                            HomeTab.CHATS -> if (selected) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat
                                            HomeTab.UPDATES -> if (selected) Icons.Filled.DonutLarge else Icons.Outlined.DonutLarge
                                            HomeTab.COMMUNITIES -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
                                            HomeTab.CALLS -> if (selected) Icons.Filled.Call else Icons.Outlined.Call
                                        }
                                        if (tab == HomeTab.CHATS && unreadChatCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = UnreadBadgeGreen,
                                                        contentColor = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                                                    ) {
                                                        Text(
                                                            text = unreadChatCount.toString(),
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                },
                                            ) {
                                                Icon(icon, contentDescription = label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = label)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                        if (isModernCard) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Surface(
                                    color = verde.navBarContainer,
                                    shape = RoundedCornerShape(28.dp),
                                    border = BorderStroke(0.75.dp, verde.divider.copy(alpha = 0.7f)),
                                    tonalElevation = 0.dp,
                                    shadowElevation = if (verde.isDark) 4.dp else 6.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    NavigationBar(
                                        containerColor = Color.Transparent,
                                        tonalElevation = 0.dp,
                                        windowInsets = WindowInsets(0, 0, 0, 0),
                                        modifier = Modifier.height(68.dp),
                                        content = navItemsContent,
                                    )
                                }
                            }
                        } else {
                            Column {
                                HorizontalDivider(color = verde.divider.copy(alpha = 0.7f), thickness = 0.5.dp)
                                NavigationBar(
                                    containerColor = verde.navBarContainer,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars,
                                    modifier = if (isCompactPro) Modifier.height(64.dp) else Modifier,
                                    content = navItemsContent,
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (systemStatus.maintenanceEnabled && vm.isAdmin) {
                        MaintenanceBypassBanner(
                            onOpenAdminCenter = { subRoute = SubRoute.AdminPanel },
                        )
                    }
                    SystemAnnouncementBanner(
                        config = systemStatus,
                        dismissedId = dismissedAnnouncementId,
                        onDismiss = { id ->
                            scope.launch { prefs.setDismissedAnnouncementId(id) }
                        },
                    )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (isExpanded) {
                        NavigationRail(containerColor = verde.navBarContainer) {
                            Spacer(Modifier.height(12.dp))
                            HomeTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val label = when (tab) {
                                    HomeTab.CHATS -> stringResource(R.string.tab_chats)
                                    HomeTab.UPDATES -> stringResource(R.string.tab_updates)
                                    HomeTab.COMMUNITIES -> stringResource(R.string.tab_communities)
                                    HomeTab.CALLS -> stringResource(R.string.tab_calls)
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    colors = NavigationRailItemDefaults.colors(
                                        indicatorColor = verde.navIndicatorBg,
                                        selectedIconColor = verde.navIndicatorIcon,
                                    ),
                                    icon = {
                                        val icon = when (tab) {
                                            HomeTab.CHATS -> if (selected) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat
                                            HomeTab.UPDATES -> if (selected) Icons.Filled.DonutLarge else Icons.Outlined.DonutLarge
                                            HomeTab.COMMUNITIES -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
                                            HomeTab.CALLS -> if (selected) Icons.Filled.Call else Icons.Outlined.Call
                                        }
                                        Icon(icon, contentDescription = label)
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                        VerticalDivider(color = verde.divider)
                    }

                    val pagerState = rememberPagerState(
                        initialPage = activeTab.ordinal,
                        pageCount = { HomeTab.entries.size },
                    )
                    LaunchedEffect(activeTab) {
                        if (pagerState.currentPage != activeTab.ordinal) {
                            pagerState.animateScrollToPage(activeTab.ordinal)
                        }
                    }
                    LaunchedEffect(pagerState.currentPage) {
                        val pageTab = HomeTab.entries.getOrNull(pagerState.currentPage)
                        if (pageTab != null && pageTab != activeTab) {
                            activeTab = pageTab
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) { page ->
                        val tab = HomeTab.entries[page]
                        when (tab) {
                            HomeTab.CHATS -> {
                                if (isExpanded) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        Box(modifier = Modifier.weight(0.4f).fillMaxHeight()) {
                                            ChatsTab(
                                                currentUserId = user.uid,
                                                selfPhotoUrl = selfPhotoUrl,
                                                chatsState = chatsState,
                                                publicUsersState = publicUsersState,
                                                selectedChatId = selectedChatId,
                                                onOpenChat = { cid ->
                                                    allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                                                    chatReturnRoute = SubRoute.Home
                                                    subRoute = SubRoute.Chat(cid)
                                                },
                                                onOpenDirectChat = { peer ->
                                                    vm.openDirectChat(peer) { cid ->
                                                        chatReturnRoute = SubRoute.Home
                                                        subRoute = SubRoute.Chat(cid)
                                                    }
                                                },
                                                onCreateGroup = { title, desc, peers ->
                                                    vm.createGroup(title, desc, peers) { cid ->
                                                        chatReturnRoute = SubRoute.Home
                                                        subRoute = SubRoute.Chat(cid)
                                                    }
                                                },
                                                onCreateGroupDetailed = { title, desc, peers, avatarUrl, editOnly, sendOnly, addOnly, approveNew ->
                                                    vm.createGroup(title, desc, peers, avatarUrl, editOnly, sendOnly, addOnly, approveNew) { cid ->
                                                        chatReturnRoute = SubRoute.Home
                                                        subRoute = SubRoute.Chat(cid)
                                                    }
                                                },
                                                onToggleChatFlag = { chat, field -> vm.toggleChatFlag(chat, field) },
                                                onOpenStarredMessages = { subRoute = SubRoute.Starred },
                                                onOpenSettings = { subRoute = SubRoute.Settings },
                                                onQuickCameraClick = launchQuickCamera,
                                                isChatUnread = isChatUnread,
                                                customLists = chatLists,
                                                onSaveChatList = { listId, name, chatIds ->
                                                    vm.saveChatList(listId, name, chatIds)
                                                },
                                                onDeleteChatList = { listId, name ->
                                                    vm.deleteChatList(listId, name)
                                                },
                                                lockedChatIds = lockedChatIds,
                                                hideLockedChats = hideLockedChats,
                                                lockedChatsSecretCodeHash = lockedChatsSecretCodeHash,
                                                onOpenArchivedChats = { subRoute = SubRoute.Archived },
                                                onOpenMessageRequests = { subRoute = SubRoute.MessageRequests },
                                                onOpenLockedChats = openLockedChatsPage,
                                                onOpenLockedChatsViaSecretCode = {
                                                    isLockedFolderUnlocked = true
                                                    subRoute = SubRoute.LockedChats
                                                },
                                                onToggleLockChat = requestToggleLockChat,
                                                onOpenCommunities = { activeTab = HomeTab.COMMUNITIES },
                                                messageSearchHits = messageSearchHits,
                                                onSearchQueryChanged = { globalSearchQuery = it },
                                                onOpenChatAtMessage = { cid, mid ->
                                                    allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                                                    chatReturnRoute = SubRoute.Home
                                                    subRoute = SubRoute.Chat(cid, focusMessageId = mid)
                                                },
                                                onOpenVerdeAi = { prompt ->
                                                    if (!featureFlags.verdeAiEnabled) {
                                                        vm.emitNotice("VerdeAI is temporarily paused")
                                                    } else {
                                                        pendingVerdeAiPrompt = prompt
                                                        subRoute = SubRoute.VerdeAi(prompt)
                                                    }
                                                },
                                            )
                                        }
                                        VerticalDivider(color = verde.divider)
                                        Box(modifier = Modifier.weight(0.6f).fillMaxHeight()) {
                                            val detailChat = allChats.firstOrNull { it.id == selectedChatId }
                                            if (detailChat != null) {
                                                ChatDetailHost(
                                                    chat = detailChat,
                                                    allChats = allChats,
                                                    vm = vm,
                                                    prefs = prefs,
                                                    publicUsers = publicUsers,
                                                    selfPhotoUrl = selfPhotoUrl,
                                                    themePreference = effectiveTheme,
                                                    accentColorId = effectiveAccentId,
                                                    defaultWallpaperId = effectiveWallpaper,
                                                    chatWallpaperOverride = chatWallpapers[detailChat.id],
                                                    customWallpaperPath = localCustomWallpaperPath,
                                                    wallpaperDimAlpha = localWallpaperDimAlpha,
                                                    downloadedMediaIds = downloadedMediaIds,
                                                    downloadingProgress = downloadingProgress,
                                                    readReceipts = effectiveReadReceipts,
                                                    showBackButton = false,
                                                    onBack = {},
                                                    onStartCall = { type ->
                                                        if (!featureFlags.callsEnabled) {
                                                            vm.emitNotice("Calls are temporarily paused")
                                                            return@ChatDetailHost
                                                        }
                                                        val peerUid = detailChat.memberUids.firstOrNull { it != user.uid }
                                                        if (peerUid == null) {
                                                            vm.emitNotice("Cannot place a call to yourself. Pick another contact to call.")
                                                        } else {
                                                            val groupMembers = if (ChatType.fromRaw(detailChat.chatType) != ChatType.DIRECT) {
                                                                detailChat.memberUids.mapNotNull { uid ->
                                                                    publicUsers.firstOrNull { it.userId == uid }
                                                                        ?: detailChat.memberNames[uid]?.let { name -> com.example.data.UserPublic(userId = uid, displayName = name) }
                                                                }
                                                            } else emptyList()
                                                            activeCall = ActiveCallSession(
                                                                peerUid = peerUid,
                                                                peerName = detailChat.resolveDisplayName(user.uid),
                                                                peerPhotoUrl = detailChat.resolveAvatarUrl(user.uid, publicUsers, selfPhotoUrl),
                                                                callType = type,
                                                                groupParticipants = groupMembers,
                                                            )
                                                        }
                                                    },
                                                    onOpenWallpaperSettings = { subRoute = SubRoute.Settings },
                                                    onOpenStarredMessages = { subRoute = SubRoute.Starred },
                                                    initialFocusMessageId = (subRoute as? SubRoute.Chat)?.takeIf { it.chatId == detailChat.id }?.focusMessageId,
                                                    userPrivate = userPrivate,
                                                    isChatLocked = detailChat.id in lockedChatIds,
                                                    onToggleLockChat = { requestToggleLockChat(detailChat, detailChat.id !in lockedChatIds) },
                                                    gifsEnabled = featureFlags.gifsEnabled,
                                                    stickersEnabled = featureFlags.stickersEnabled,
                                                )
                                            } else {
                                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                    Text("Select a chat to start messaging", color = verde.textSecondary)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    ChatsTab(
                                        currentUserId = user.uid,
                                        selfPhotoUrl = selfPhotoUrl,
                                        chatsState = chatsState,
                                        publicUsersState = publicUsersState,
                                        selectedChatId = null,
                                        onOpenChat = { cid ->
                                            allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                                            chatReturnRoute = SubRoute.Home
                                            subRoute = SubRoute.Chat(cid)
                                        },
                                        onOpenDirectChat = { peer ->
                                            vm.openDirectChat(peer) { cid ->
                                                chatReturnRoute = SubRoute.Home
                                                subRoute = SubRoute.Chat(cid)
                                            }
                                        },
                                        onCreateGroup = { title, desc, peers ->
                                            vm.createGroup(title, desc, peers) { cid ->
                                                chatReturnRoute = SubRoute.Home
                                                subRoute = SubRoute.Chat(cid)
                                            }
                                        },
                                        onCreateGroupDetailed = { title, desc, peers, avatarUrl, editOnly, sendOnly, addOnly, approveNew ->
                                            vm.createGroup(title, desc, peers, avatarUrl, editOnly, sendOnly, addOnly, approveNew) { cid ->
                                                chatReturnRoute = SubRoute.Home
                                                subRoute = SubRoute.Chat(cid)
                                            }
                                        },
                                        onToggleChatFlag = { chat, field -> vm.toggleChatFlag(chat, field) },
                                        onOpenStarredMessages = { subRoute = SubRoute.Starred },
                                        onOpenSettings = { subRoute = SubRoute.Settings },
                                        onQuickCameraClick = launchQuickCamera,
                                        isChatUnread = isChatUnread,
                                        customLists = chatLists,
                                        onSaveChatList = { listId, name, chatIds ->
                                            vm.saveChatList(listId, name, chatIds)
                                        },
                                        onDeleteChatList = { listId, name ->
                                            vm.deleteChatList(listId, name)
                                        },
                                        lockedChatIds = lockedChatIds,
                                        hideLockedChats = hideLockedChats,
                                        lockedChatsSecretCodeHash = lockedChatsSecretCodeHash,
                                        onOpenArchivedChats = { subRoute = SubRoute.Archived },
                                        onOpenMessageRequests = { subRoute = SubRoute.MessageRequests },
                                        onOpenLockedChats = openLockedChatsPage,
                                        onOpenLockedChatsViaSecretCode = {
                                            isLockedFolderUnlocked = true
                                            subRoute = SubRoute.LockedChats
                                        },
                                        onToggleLockChat = requestToggleLockChat,
                                        onOpenCommunities = { activeTab = HomeTab.COMMUNITIES },
                                        messageSearchHits = messageSearchHits,
                                        onSearchQueryChanged = { globalSearchQuery = it },
                                        onOpenChatAtMessage = { cid, mid ->
                                            allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                                            chatReturnRoute = SubRoute.Home
                                            subRoute = SubRoute.Chat(cid, focusMessageId = mid)
                                        },
                                        onOpenVerdeAi = { prompt ->
                                            if (!featureFlags.verdeAiEnabled) {
                                                vm.emitNotice("VerdeAI is temporarily paused")
                                            } else {
                                                pendingVerdeAiPrompt = prompt
                                                subRoute = SubRoute.VerdeAi(prompt)
                                            }
                                        },
                                    )
                                }
                            }

                            HomeTab.UPDATES -> {
                                UpdatesTab(
                                    currentUserId = user.uid,
                                    userPrivate = userPrivate,
                                    publicUsers = publicUsers,
                                    acceptedPeerUids = acceptedPeerUids,
                                    statusesState = statusesState,
                                    channelsState = channelsState,
                                    onPostStatus = { type, text, bg, media, song, audienceMode, selectedUids ->
                                        if (!featureFlags.statusesEnabled) {
                                            vm.emitNotice("Statuses are temporarily paused")
                                        } else {
                                            vm.postStatus(type, text, bg, media, song, audienceMode, selectedUids)
                                        }
                                    },
                                    onMarkStatusViewed = { st -> vm.markStatusViewed(st) },
                                    onLikeStatus = { st, liked -> vm.toggleStatusLike(st, liked) },
                                    onReactToStatus = { st, emoji -> vm.toggleStatusReaction(st, emoji) },
                                    onReplyToStatus = { st, replyText -> vm.replyToStatus(st, replyText) },
                                    onDeleteStatus = { st -> vm.deleteStatus(st.id) },
                                    onCreateChannel = { name, desc ->
                                        if (!featureFlags.channelsEnabled) {
                                            vm.emitNotice("Channels are temporarily paused")
                                        } else {
                                            vm.createChannel(name, desc)
                                        }
                                    },
                                    onToggleFollowChannel = { ch -> vm.toggleFollowChannel(ch) },
                                    onOpenChannelPosts = { channelId ->
                                        vm.postsForChannel(channelId).collectAsStateWithLifecycle().value
                                    },
                                    onPostToChannel = { channelId, text ->
                                        if (!featureFlags.channelsEnabled) {
                                            vm.emitNotice("Channels are temporarily paused")
                                        } else {
                                            vm.postToChannel(channelId, text)
                                        }
                                    },
                                    onOpenSettings = { subRoute = SubRoute.Settings },
                                    onNotice = { msg -> vm.emitNotice(msg) },
                                )
                            }

                            HomeTab.COMMUNITIES -> {
                                CommunitiesTab(
                                    currentUserId = user.uid,
                                    communitiesState = communitiesState,
                                    chats = allChats,
                                    onCreateCommunity = { name, desc, linked ->
                                        vm.createCommunity(name, desc, linked)
                                    },
                                    onCreateCommunityWithAvatar = { name, desc, linked, avatarUrl ->
                                        vm.createCommunity(name, desc, linked, avatarUrl)
                                    },
                                    onUpdateCommunity = { commId, linked, announcement ->
                                        vm.updateCommunity(commId, linked, announcement)
                                    },
                                    onOpenGroupChat = { cid ->
                                        allChats.firstOrNull { it.id == cid }?.let { vm.markChatOpened(it) }
                                        subRoute = SubRoute.Chat(cid)
                                    },
                                    onOpenSettings = { subRoute = SubRoute.Settings },
                                )
                            }

                            HomeTab.CALLS -> {
                                CallsTab(
                                    currentUserId = user.uid,
                                    callsState = callsState,
                                    publicUsers = publicUsers,
                                    onStartCall = { session ->
                                        if (!featureFlags.callsEnabled) {
                                            vm.emitNotice("Calls are temporarily paused")
                                        } else {
                                            activeCall = session
                                        }
                                    },
                                    onClearCallLog = { vm.clearCallLogs() },
                                    onOpenSettings = { subRoute = SubRoute.Settings },
                                )
                            }
                        }
                    }
                }
                }
            }
        }
        }
        if (effectiveRoute !is SubRoute.Home) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 68.dp),
            )
        }
    }

    // Incoming Call Banner/Full-Screen Dialog
    incomingCall?.let { inc ->
        if (activeCall == null) {
            IncomingCallDialog(
                session = inc,
                onAccept = {
                    NotificationHelper.cancelCallNotification(context, inc.id)
                    vm.setActiveCallSessionId(inc.id)
                    vm.dismissIncomingCallBanner(inc.id)
                    activeCall = ActiveCallSession(
                        peerUid = inc.callerUid,
                        peerName = inc.callerName,
                        peerPhotoUrl = inc.callerPhotoUrl,
                        callType = CallType.fromRaw(inc.callType),
                        sessionId = inc.id,
                        isCaller = false,
                        offerSdp = inc.offerSdp,
                    )
                },
                onDecline = {
                    NotificationHelper.cancelCallNotification(context, inc.id)
                    vm.declineIncomingCall(inc)
                },
            )
        }
    }

    // Active Call Full-Screen WebRTC Overlay
    activeCall?.let { session ->
        CallOverlayDialog(
            session = session,
            currentUserId = user.uid,
            vm = vm,
            onEndCall = { direction, duration ->
                activeCall = null
                vm.setActiveCallSessionId(null)
                vm.logCall(
                    peerUid = session.peerUid,
                    peerName = session.peerName,
                    peerPhotoUrl = session.peerPhotoUrl,
                    callType = session.callType,
                    direction = direction,
                    durationSeconds = duration,
                )
            },
        )
    }

    // App Update Popup (never interrupts an active or incoming call)
    val updatePopup = pendingUpdateRelease
    if (updatePopup != null && activeCall == null && incomingCall == null) {
        UpdateAvailableDialog(
            release = updatePopup,
            onUpdateNow = {
                AppUpdateManager.openUpdatePage(context, updatePopup.updateUrl)
                if (!updatePopup.forceUpdate) {
                    AppUpdateManager.dismissForToday(context, updatePopup.latestVersionCode)
                    pendingUpdateRelease = null
                }
            },
            onLater = {
                AppUpdateManager.dismissForToday(context, updatePopup.latestVersionCode)
                pendingUpdateRelease = null
            },
        )
    }

    // Admin Release Publisher Dialog
    if (showPublishUpdateDialog && vm.isAdmin) {
        PublishUpdateDialog(
            initialRelease = currentPublishedRelease,
            isSaving = isPublishingUpdate,
            onDismiss = {
                if (!isPublishingUpdate) showPublishUpdateDialog = false
            },
            onPublish = { info ->
                scope.launch {
                    isPublishingUpdate = true
                    AppUpdateManager.publishRelease(context, info)
                        .onSuccess {
                            currentPublishedRelease = info
                            showPublishUpdateDialog = false
                            snackbarHostState.showSnackbar("Published v${info.latestVersionName} (code ${info.latestVersionCode})")
                        }
                        .onFailure { err ->
                            snackbarHostState.showSnackbar(err.localizedMessage ?: "Could not publish release")
                        }
                    isPublishingUpdate = false
                }
            },
        )
    }

    // Admin Live VerdeAI Knowledge Editor Dialog
    if (showAiKnowledgeDialog && vm.isAdmin) {
        VerdeAiKnowledgeDialog(
            initialKnowledge = currentAiKnowledge,
            isSaving = isSavingAiKnowledge,
            onDismiss = {
                if (!isSavingAiKnowledge) showAiKnowledgeDialog = false
            },
            onSave = { newText ->
                scope.launch {
                    isSavingAiKnowledge = true
                    VerdeAiClient.saveDynamicKnowledge(context, newText)
                        .onSuccess {
                            currentAiKnowledge = newText
                            showAiKnowledgeDialog = false
                            snackbarHostState.showSnackbar("VerdeAI knowledge updated & synced")
                        }
                        .onFailure { err ->
                            snackbarHostState.showSnackbar(err.localizedMessage ?: "Could not save knowledge")
                        }
                    isSavingAiKnowledge = false
                }
            },
        )
    }

    // Quick Camera Photo Preview Before Choosing Target Chat
    pendingQuickPhotoUri?.let { uri ->
        MediaPreviewDialog(
            uri = uri,
            sendButtonLabel = "Next",
            isSending = isEncodingQuickPhoto,
            onCancel = {
                if (!isEncodingQuickPhoto) pendingQuickPhotoUri = null
            },
            onSend = { caption ->
                scope.launch {
                    isEncodingQuickPhoto = true
                    val encoded = MediaHelper.encodeUriToDataUrl(context, uri)
                    isEncodingQuickPhoto = false
                    if (encoded != null) {
                        pendingQuickPhotoUri = null
                        pendingQuickPhotoPayload = caption to encoded
                    } else {
                        pendingQuickPhotoUri = null
                        vm.emitNotice("Could not process captured photo.")
                    }
                }
            },
        )
    }

    // Quick Camera Photo Send Target Sheet
    pendingQuickPhotoPayload?.let { (caption, dataUrl) ->
        ModalBottomSheet(onDismissRequest = { pendingQuickPhotoPayload = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Send photo to...",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(allChats, key = { it.id }) { target ->
                        val title = target.resolveDisplayName(user.uid)
                        ListItem(
                            headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
                            leadingContent = {
                                UserAvatar(
                                    name = title,
                                    photoUrl = target.resolveAvatarUrl(user.uid, publicUsers, selfPhotoUrl),
                                    isGroup = ChatType.fromRaw(target.chatType) != ChatType.DIRECT,
                                    size = 42.dp,
                                )
                            },
                            modifier = Modifier.clickable {
                                vm.sendImage(target, caption, dataUrl)
                                pendingQuickPhotoPayload = null
                                vm.markChatOpened(target)
                                subRoute = SubRoute.Chat(target.id)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showUnlockLockedFolderDialog) {
        PinVerifyDialog(
            title = "Unlock locked chats",
            storedPinHash = appLockPinHash,
            allowBiometric = appLockUseBiometric || isBiometricAvailable(context),
            onDismiss = { showUnlockLockedFolderDialog = false },
            onVerified = {
                showUnlockLockedFolderDialog = false
                isLockedFolderUnlocked = true
                subRoute = SubRoute.LockedChats
            },
        )
    }

    if (showSetupPinForChatLock) {
        PinSetupDialog(
            title = "Set PIN to lock chats",
            onDismiss = {
                showSetupPinForChatLock = false
                pendingLockChatId = null
            },
            onPinConfirmed = { newPin ->
                val targetId = pendingLockChatId
                showSetupPinForChatLock = false
                pendingLockChatId = null
                onSetAppLockPin(newPin)
                if (!targetId.isNullOrBlank()) {
                    scope.launch { prefs.setChatLocked(targetId, true) }
                    isLockedFolderUnlocked = false
                    vm.emitNotice("PIN set & chat locked")
                }
            },
        )
    }
}

@Composable
private fun ChatDetailHost(
    chat: ChatThread,
    allChats: List<ChatThread>,
    vm: MessagingViewModel,
    prefs: PreferencesManager,
    publicUsers: List<com.example.data.UserPublic>,
    selfPhotoUrl: String?,
    themePreference: ThemePreference,
    accentColorId: String,
    defaultWallpaperId: String,
    chatWallpaperOverride: String?,
    customWallpaperPath: String?,
    wallpaperDimAlpha: Float,
    downloadedMediaIds: Set<String>,
    downloadingProgress: Map<String, Float>,
    readReceipts: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onStartCall: (CallType) -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenStarredMessages: () -> Unit,
    initialFocusMessageId: String? = null,
    userPrivate: com.example.data.UserPrivate? = null,
    isChatLocked: Boolean = false,
    onToggleLockChat: () -> Unit = {},
    gifsEnabled: Boolean = true,
    stickersEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messagesState by vm.messagesForChat(chat.id).collectAsStateWithLifecycle()
    val messageLimit by vm.messageLimitForChat(chat.id).collectAsStateWithLifecycle()
    val scheduledMessages by vm.scheduledMessages.collectAsStateWithLifecycle()
    val savedStickers by vm.savedStickers.collectAsStateWithLifecycle()
    val pendingUploads by vm.pendingUploads.collectAsStateWithLifecycle()
    val smartRepliesByChat by vm.smartRepliesByChat.collectAsStateWithLifecycle()
    val smartRepliesLoadingChatId by vm.smartRepliesLoadingChatId.collectAsStateWithLifecycle()
    val verdeAiThinkingChatIds by vm.verdeAiThinkingChatIds.collectAsStateWithLifecycle()
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationHelper.showIncomingMessageNotification(
                context = context,
                chatId = chat.id,
                chatTitle = chat.resolveDisplayName(vm.currentUserId),
                senderName = chat.resolveDisplayName(vm.currentUserId),
                messageText = chat.lastMessageText.ifBlank { "Hey! Reply directly from the notification shade." },
                memberUids = chat.memberUids,
            )
        }
    }

    ChatDetailScreen(
        chat = chat,
        allChats = allChats,
        currentUserId = vm.currentUserId,
        messagesState = messagesState,
        publicUsers = publicUsers,
        selfPhotoUrl = selfPhotoUrl,
        scheduledMessages = scheduledMessages,
        savedStickers = savedStickers,
        themePreference = themePreference,
        accentColorId = accentColorId,
        wallpaperId = chatWallpaperOverride ?: defaultWallpaperId,
        customWallpaperPath = customWallpaperPath,
        wallpaperDimAlpha = wallpaperDimAlpha,
        hasChatWallpaperOverride = !chatWallpaperOverride.isNullOrBlank(),
        downloadedMediaIds = downloadedMediaIds,
        downloadingProgress = downloadingProgress,
        pendingUploads = pendingUploads,
        readReceiptsEnabled = readReceipts && !chat.isPendingRequest() && !chat.isDeclinedRequest(),
        showBackButton = showBackButton,
        onBack = onBack,
        onSendText = { text, reply, burn, effect ->
            vm.sendText(chat, text, reply, burnAfterRead = burn, effect = effect)
        },
        onScheduleMessage = { text, delaySec, burn, effect ->
            vm.scheduleMessage(chat, text, delaySec, burnAfterRead = burn, effect = effect)
        },
        onSendScheduledNow = { item -> vm.sendScheduledNow(chat, item) },
        onCancelScheduled = { id -> vm.cancelScheduledMessage(id) },
        onSendImage = { caption, data, reply -> vm.sendImage(chat, caption, data, reply) },
        onSendGif = { caption, gifSource, reply -> vm.sendGif(chat, caption, gifSource, reply) },
        onSendSticker = { stickerSource, reply, label -> vm.sendSticker(chat, stickerSource, reply, label) },
        onToggleFavoriteSticker = { url, title, makeFav -> vm.toggleStickerFavorite(url, title, makeFav) },
        onSendVideo = { caption, data, dur, reply -> vm.sendVideo(chat, caption, data, dur, reply) },
        onSendVoiceNote = { data, dur, wave, reply -> vm.sendVoiceNote(chat, data, dur, wave, reply) },
        onSendMediaUri = { uri, type, caption, dur, wave, reply, onProg, onDone ->
            vm.sendMediaFromUri(
                context = context,
                chat = chat,
                caption = caption,
                sourceUri = uri,
                messageType = type,
                durationSec = dur,
                waveform = wave,
                replyTo = reply,
                onUploaded = { uploadedMsgId ->
                    scope.launch { prefs.markMediaDownloaded(uploadedMsgId) }
                },
                onProgress = onProg,
                onFinished = onDone,
            )
        },
        onEnqueueMediaUploads = { drafts, isHd, reply ->
            vm.enqueueMediaUploads(
                context = context,
                chat = chat,
                items = drafts,
                isHd = isHd,
                replyTo = reply,
                onUploaded = { uploadedMsgId ->
                    scope.launch { prefs.markMediaDownloaded(uploadedMsgId) }
                },
            )
        },
        onEnqueueSingleMediaUpload = { uri, type, caption, dur, wave, reply ->
            vm.enqueueSingleMediaUpload(
                context = context,
                chat = chat,
                uri = uri,
                messageType = type,
                caption = caption,
                durationSec = dur,
                waveform = wave,
                replyTo = reply,
                onUploaded = { uploadedMsgId ->
                    scope.launch { prefs.markMediaDownloaded(uploadedMsgId) }
                },
            )
        },
        onCancelPendingUpload = { uploadId -> vm.cancelPendingUpload(uploadId) },
        onRetryPendingUpload = { uploadId ->
            vm.retryPendingUpload(context, uploadId) { uploadedMsgId ->
                scope.launch { prefs.markMediaDownloaded(uploadedMsgId) }
            }
        },
        onDownloadMedia = { mediaMsg ->
            vm.downloadMedia(context, mediaMsg) { downloadedId ->
                scope.launch { prefs.markMediaDownloaded(downloadedId) }
            }
        },
        onSendPoll = { q, opts, allowMultiple -> vm.sendPoll(chat, q, opts, allowMultiple) },
        onSendLocation = { name, lat, lng -> vm.sendLocation(chat, name, lat, lng) },
        onSendDocument = { docName -> vm.sendDocument(chat, docName) },
        onSendSplitBill = { title, total -> vm.sendSplitBill(chat, title, total) },
        onToggleSplitPaid = { msg -> vm.toggleSplitBillPaid(chat.id, msg) },
        onPinMessage = { msg -> vm.pinMessageToChat(chat.id, msg) },
        onForwardMessage = { target, msg -> vm.forwardMessage(target, msg) },
        onForwardMessages = { targets, msgs -> vm.forwardMessages(targets, msgs) },
        onToggleReaction = { msg, emoji -> vm.toggleReaction(chat.id, msg, emoji) },
        onToggleStar = { msg -> vm.toggleStar(chat.id, msg) },
        onVotePoll = { msg, idx -> vm.votePoll(chat.id, msg, idx) },
        onMarkRead = { msg -> vm.markRead(chat.id, msg) },
        onEditMessage = { msgId, newText -> vm.editMessage(chat.id, msgId, newText) },
        onDeleteForEveryone = { msgId -> vm.deleteForEveryone(chat.id, msgId) },
        onDeleteForMe = { msg -> vm.deleteForMe(chat.id, msg) },
        onSetDisappearingTimer = { secs -> vm.setDisappearingTimer(chat.id, secs) },
        onUpdateGroupPermissions = { editOnly, sendOnly, addOnly, approveNew ->
            vm.updateGroupPermissions(chat.id, editOnly, sendOnly, addOnly, approveNew)
        },
        onUpdateGroupInfo = { title, desc, avatar, avatarChanged ->
            vm.updateGroupInfo(chat.id, title, desc, avatar, avatarChanged)
        },
        onAddGroupMembers = { peers -> vm.addGroupMembers(chat, peers) },
        onRemoveGroupMember = { targetUid, targetName ->
            vm.removeGroupMember(chat, targetUid, targetName)
        },
        onToggleGroupAdmin = { targetUid, targetName, makeAdmin ->
            vm.toggleGroupAdmin(chat, targetUid, targetName, makeAdmin)
        },
        onExitGroup = { vm.exitGroup(chat) { onBack() } },
        onDeleteGroup = { vm.deleteGroup(chat.id, chat.title) { onBack() } },
        onTypingChanged = { typing -> vm.setTyping(chat.id, typing) },
        onStartCall = onStartCall,
        onOpenWallpaperSettings = onOpenWallpaperSettings,
        onApplyThemeAndWallpaper = { theme, accentId, wpId, customPath, dimAlpha, perChatOnly ->
            scope.launch {
                prefs.setThemePreference(theme)
                prefs.setAccentColorId(accentId)
                prefs.setCustomWallpaperPath(customPath)
                prefs.setWallpaperDimAlpha(dimAlpha)
                if (perChatOnly) {
                    prefs.setChatWallpaper(chat.id, wpId)
                } else {
                    prefs.setChatWallpaper(chat.id, null)
                    prefs.setWallpaperId(wpId)
                }
            }
            vm.updateProfile(
                themeMode = theme.name,
                accentColorId = accentId,
                wallpaperId = if (perChatOnly) null else wpId,
            )
        },
        onResetChatWallpaper = {
            scope.launch { prefs.setChatWallpaper(chat.id, null) }
            vm.emitNotice("Reset chat background to default")
        },
        onToggleMute = { vm.toggleChatFlag(chat, "mutedBy") },
        onToggleArchive = { vm.toggleChatFlag(chat, "archivedBy") },
        onOpenStarredMessages = onOpenStarredMessages,
        initialFocusMessageId = initialFocusMessageId,
        hideOthersPresence = (userPrivate?.lastSeenVisibility == "NOBODY") || chat.isPendingRequest() || chat.isDeclinedRequest(),
        isChatLocked = isChatLocked,
        onToggleLockChat = onToggleLockChat,
        isPeerBlocked = run {
            val peerUid = chat.memberUids.firstOrNull { it != vm.currentUserId }
            ChatType.fromRaw(chat.chatType) == ChatType.DIRECT &&
                peerUid != null &&
                peerUid in (userPrivate?.blockedUids ?: emptyList())
        },
        onToggleBlockPeer = {
            val peerUid = chat.memberUids.firstOrNull { it != vm.currentUserId }
            if (peerUid != null) {
                val blockedNow = peerUid in (userPrivate?.blockedUids ?: emptyList())
                vm.toggleBlockUser(peerUid, chat.resolveDisplayName(vm.currentUserId), !blockedNow)
            }
        },
        canLoadOlderMessages = ((messagesState as? UiState.Success)?.data?.size ?: 0) >= messageLimit.toInt() &&
            messageLimit < 500L,
        onLoadOlderMessages = { vm.loadOlderMessages(chat.id) },
        onAcceptRequest = { vm.acceptChatRequest(chat) },
        onDeclineRequest = { vm.declineChatRequest(chat) { onBack() } },
        onBlockRequest = {
            val peerUid = chat.requestedBy ?: chat.memberUids.firstOrNull { it != vm.currentUserId }
            if (peerUid != null) {
                vm.blockAndDeclineRequest(chat, peerUid, chat.resolveDisplayName(vm.currentUserId)) {
                    onBack()
                }
            }
        },
        onPreviewNotification = {
            if (NotificationHelper.hasNotificationPermission(context)) {
                NotificationHelper.showIncomingMessageNotification(
                    context = context,
                    chatId = chat.id,
                    chatTitle = chat.resolveDisplayName(vm.currentUserId),
                    senderName = chat.resolveDisplayName(vm.currentUserId),
                    messageText = chat.lastMessageText.ifBlank { "Hey! Reply directly from the notification shade." },
                    memberUids = chat.memberUids,
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onCleanupExpiredMessages = { allMsgs ->
            vm.cleanupExpiredMessages(chat, allMsgs)
        },
        smartReplies = smartRepliesByChat[chat.id].orEmpty(),
        isLoadingSmartReplies = smartRepliesLoadingChatId == chat.id,
        onRequestSmartReplies = { msgs, force ->
            vm.generateSmartReplies(chat, msgs, force)
        },
        onDismissSmartReplies = {
            vm.clearSmartReplies(chat.id)
        },
        onSummarizeChat = { msgs, onResult ->
            vm.summarizeChat(chat, msgs, onResult)
        },
        isVerdeAiThinking = chat.id in verdeAiThinkingChatIds,
        onAskVerdeAi = { prompt, recentMsgs ->
            vm.askVerdeAiInChat(chat, prompt, recentMsgs)
        },
        gifsEnabled = gifsEnabled,
        stickersEnabled = stickersEnabled,
    )
}
