package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CallDirection
import com.example.data.CallLog
import com.example.data.CallType
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.Community
import com.example.data.MessageType
import com.example.data.StatusType
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.data.UserPrivate
import com.example.data.UserPublic
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.ThemePreference
import com.example.ui.theme.UnreadBadgeGreen
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

private const val TEST_UID = "vbox_test_user"
private const val PEER_ANJANA_UID = "vbox_peer_anjana"
private const val PEER_KIRAN_UID = "vbox_peer_kiran"

private enum class SandboxTab { CHATS, UPDATES, COMMUNITIES, CALLS }
private sealed interface SandboxRoute {
    data object Home : SandboxRoute
    data class Chat(val chatId: String) : SandboxRoute
    data object Settings : SandboxRoute
    data object Starred : SandboxRoute
}

/**
 * Local in-memory sandbox ONLY available inside debug emulator / virtual box builds.
 * Lets testers try chats, delete-for-everyone, status replies, songs, and animations
 * without touching real Firebase accounts or cloud data.
 */
@Composable
fun VirtualBoxSandboxApp(
    themePreference: ThemePreference,
    accentColorId: String,
    wallpaperId: String,
    customWallpaperPath: String?,
    wallpaperDimAlpha: Float,
    readReceipts: Boolean,
    appLockEnabled: Boolean = false,
    appLockPinHash: String? = null,
    appLockUseBiometric: Boolean = false,
    onUpdateThemePrefs: (ThemePreference, String, String, String?, Float) -> Unit,
    onReadReceiptsChanged: (Boolean) -> Unit,
    onSetAppLockPin: (String) -> Unit = {},
    onDisableAppLock: () -> Unit = {},
    onAppLockBiometricChanged: (Boolean) -> Unit = {},
    onExitSandbox: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val verde = LocalVerdeColors.current

    fun notice(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val nowMs = remember { System.currentTimeMillis() }
    var userPrivate by remember {
        mutableStateOf(
            UserPrivate(
                id = TEST_UID,
                userId = TEST_UID,
                displayName = "Test User",
                email = "test@virtualbox.local",
                about = "Virtual box sandbox account",
                readReceipts = readReceipts,
                themeMode = themePreference.name,
                wallpaperId = wallpaperId,
                accentColorId = accentColorId,
            )
        )
    }

    val publicUsers = remember {
        listOf(
            UserPublic(
                id = PEER_ANJANA_UID,
                userId = PEER_ANJANA_UID,
                displayName = "Anjana Roy",
                about = "Coffee & Jetpack Compose",
                discoverable = true,
                online = true,
            ),
            UserPublic(
                id = PEER_KIRAN_UID,
                userId = PEER_KIRAN_UID,
                displayName = "Kiran Patel",
                about = "Music status enthusiast",
                discoverable = true,
                online = true,
            ),
        )
    }

    var chats by remember {
        mutableStateOf(
            listOf(
                ChatThread(
                    id = "vbox_dm_anjana",
                    chatType = ChatType.DIRECT.name,
                    title = "Anjana Roy",
                    createdBy = PEER_ANJANA_UID,
                    memberUids = listOf(TEST_UID, PEER_ANJANA_UID),
                    adminUids = listOf(TEST_UID, PEER_ANJANA_UID),
                    memberNames = mapOf(TEST_UID to "Test User", PEER_ANJANA_UID to "Anjana Roy"),
                    lastMessageText = "Try long-pressing a message to Delete for everyone!",
                    lastMessageType = MessageType.TEXT.name,
                    lastMessageSenderId = PEER_ANJANA_UID,
                    lastMessageSenderName = "Anjana Roy",
                    lastMessageReadBy = listOf(PEER_ANJANA_UID),
                    updatedAt = Timestamp(Date(nowMs - 120_000L)),
                    createdAt = Timestamp(Date(nowMs - 86_400_000L)),
                ),
                ChatThread(
                    id = "vbox_dm_kiran",
                    chatType = ChatType.DIRECT.name,
                    title = "Kiran Patel",
                    createdBy = PEER_KIRAN_UID,
                    memberUids = listOf(TEST_UID, PEER_KIRAN_UID),
                    adminUids = listOf(TEST_UID, PEER_KIRAN_UID),
                    memberNames = mapOf(TEST_UID to "Test User", PEER_KIRAN_UID to "Kiran Patel"),
                    lastMessageText = "Check out my status in the Updates tab!",
                    lastMessageType = MessageType.TEXT.name,
                    lastMessageSenderId = PEER_KIRAN_UID,
                    lastMessageSenderName = "Kiran Patel",
                    lastMessageReadBy = listOf(TEST_UID, PEER_KIRAN_UID),
                    updatedAt = Timestamp(Date(nowMs - 900_000L)),
                    createdAt = Timestamp(Date(nowMs - 172_800_000L)),
                ),
            )
        )
    }

    val messagesByChat = remember {
        mutableStateMapOf(
            "vbox_dm_anjana" to listOf(
                ChatMessage(
                    id = "vm_1",
                    chatId = "vbox_dm_anjana",
                    senderId = PEER_ANJANA_UID,
                    senderName = "Anjana Roy",
                    memberUids = listOf(TEST_UID, PEER_ANJANA_UID),
                    messageType = MessageType.TEXT.name,
                    text = "Welcome to the Virtual Box test account!",
                    readBy = listOf(TEST_UID, PEER_ANJANA_UID),
                    createdAt = Timestamp(Date(nowMs - 600_000L)),
                ),
                ChatMessage(
                    id = "vm_2",
                    chatId = "vbox_dm_anjana",
                    senderId = TEST_UID,
                    senderName = "Test User",
                    memberUids = listOf(TEST_UID, PEER_ANJANA_UID),
                    messageType = MessageType.TEXT.name,
                    text = "Hey! This message can be deleted for everyone.",
                    readBy = listOf(TEST_UID, PEER_ANJANA_UID),
                    createdAt = Timestamp(Date(nowMs - 300_000L)),
                ),
                ChatMessage(
                    id = "vm_3",
                    chatId = "vbox_dm_anjana",
                    senderId = PEER_ANJANA_UID,
                    senderName = "Anjana Roy",
                    memberUids = listOf(TEST_UID, PEER_ANJANA_UID),
                    messageType = MessageType.TEXT.name,
                    text = "Try long-pressing a message to Delete for everyone!",
                    readBy = listOf(PEER_ANJANA_UID),
                    createdAt = Timestamp(Date(nowMs - 120_000L)),
                ),
            ),
            "vbox_dm_kiran" to listOf(
                ChatMessage(
                    id = "vm_4",
                    chatId = "vbox_dm_kiran",
                    senderId = PEER_KIRAN_UID,
                    senderName = "Kiran Patel",
                    memberUids = listOf(TEST_UID, PEER_KIRAN_UID),
                    messageType = MessageType.TEXT.name,
                    text = "Check out my status in the Updates tab!",
                    readBy = listOf(TEST_UID, PEER_KIRAN_UID),
                    createdAt = Timestamp(Date(nowMs - 900_000L)),
                ),
            ),
        )
    }

    var statuses by remember {
        mutableStateOf(
            listOf(
                StatusUpdate(
                    id = "vst_1",
                    authorId = PEER_ANJANA_UID,
                    authorName = "Anjana Roy",
                    statusType = StatusType.TEXT.name,
                    text = "Testing out the new VerdeChat status viewer & juicy animations!",
                    backgroundColorHex = 0xFF00897BL,
                    visibility = "PUBLIC",
                    viewedBy = emptyList(),
                    createdAt = Timestamp(Date(nowMs - 1_800_000L)),
                ),
                StatusUpdate(
                    id = "vst_2",
                    authorId = PEER_ANJANA_UID,
                    authorName = "Anjana Roy",
                    statusType = StatusType.TEXT.name,
                    text = "Try holding the screen to pause, reacting with emoji, or replying below.",
                    backgroundColorHex = 0xFF5E35B1L,
                    visibility = "PUBLIC",
                    viewedBy = emptyList(),
                    createdAt = Timestamp(Date(nowMs - 900_000L)),
                ),
                StatusUpdate(
                    id = "vst_3",
                    authorId = PEER_KIRAN_UID,
                    authorName = "Kiran Patel",
                    statusType = StatusType.TEXT.name,
                    text = "Sunday coding vibes",
                    backgroundColorHex = 0xFFD81B60L,
                    visibility = "PUBLIC",
                    viewedBy = listOf(TEST_UID),
                    songTitle = "Attach any device audio",
                    songArtist = "Music Sticker Preview",
                    createdAt = Timestamp(Date(nowMs - 2_400_000L)),
                ),
            )
        )
    }

    val channels = remember {
        listOf(
            Channel(
                id = "vch_1",
                ownerId = PEER_ANJANA_UID,
                name = "VerdeChat Updates",
                description = "Virtual box preview channel",
                followerUids = listOf(TEST_UID),
                followerCount = 128,
                lastPostText = "Status replies & music stickers are now live!",
                createdAt = Timestamp(Date(nowMs - 86_400_000L)),
            )
        )
    }
    var communities by remember { mutableStateOf(emptyList<Community>()) }
    val calls = remember {
        listOf(
            CallLog(
                id = "vcl_1",
                userId = TEST_UID,
                peerUid = PEER_ANJANA_UID,
                peerName = "Anjana Roy",
                callType = CallType.VIDEO.name,
                direction = CallDirection.INCOMING.name,
                durationSeconds = 94L,
                createdAt = Timestamp(Date(nowMs - 7_200_000L)),
            )
        )
    }

    var activeTab by remember { mutableStateOf(SandboxTab.CHATS) }
    var route by remember { mutableStateOf<SandboxRoute>(SandboxRoute.Home) }

    fun sendLocalMessage(
        chat: ChatThread,
        type: MessageType,
        text: String,
        mediaData: String? = null,
        durationSec: Long? = null,
        waveform: List<Long>? = null,
        replyTo: ChatMessage? = null,
        burnAfterRead: Boolean = false,
        effect: String? = null,
        forwarded: Boolean = false,
    ) {
        val now = Timestamp.now()
        val msg = ChatMessage(
            id = "vm_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            chatId = chat.id,
            senderId = TEST_UID,
            senderName = userPrivate.displayName,
            memberUids = chat.memberUids,
            messageType = type.name,
            text = text,
            mediaData = mediaData,
            mediaDurationSec = durationSec,
            waveform = waveform,
            replyToMessageId = replyTo?.id,
            replyToSenderName = replyTo?.senderName,
            replyToPreview = replyTo?.text?.take(120),
            readBy = listOf(TEST_UID),
            forwarded = forwarded,
            burnAfterRead = burnAfterRead,
            effect = effect,
            createdAt = now,
            updatedAt = now,
        )
        val updatedList = (messagesByChat[chat.id].orEmpty()) + msg
        messagesByChat[chat.id] = updatedList
        val preview = when {
            burnAfterRead -> "Secret message"
            type == MessageType.IMAGE -> if (text.isBlank()) "Photo" else "Photo: $text"
            type == MessageType.GIF -> if (text.isBlank()) "GIF" else "GIF: $text"
            type == MessageType.AUDIO -> "Voice message (${durationSec ?: 0}s)"
            else -> text
        }
        chats = chats.map {
            if (it.id == chat.id) {
                it.copy(
                    lastMessageText = preview,
                    lastMessageType = type.name,
                    lastMessageSenderId = TEST_UID,
                    lastMessageSenderName = userPrivate.displayName,
                    lastMessageReadBy = listOf(TEST_UID),
                    updatedAt = now,
                )
            } else it
        }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }

        val peerUid = chat.memberUids.firstOrNull { it != TEST_UID }
        if (peerUid != null && type == MessageType.TEXT && !burnAfterRead) {
            scope.launch {
                chats = chats.map { if (it.id == chat.id) it.copy(typingUids = listOf(peerUid)) else it }
                delay(1200L)
                chats = chats.map { if (it.id == chat.id) it.copy(typingUids = emptyList()) else it }
            }
        }
    }

    fun deleteForEveryoneLocal(chatId: String, messageId: String) {
        val currentList = messagesByChat[chatId].orEmpty()
        val updatedList = currentList.map { msg ->
            if (msg.id == messageId) {
                msg.copy(
                    text = "This message was deleted",
                    deletedForEveryone = true,
                    messageType = MessageType.TEXT.name,
                    edited = false,
                    burnAfterRead = false,
                    mediaData = null,
                    mediaDurationSec = null,
                    waveform = null,
                    replyToMessageId = null,
                    replyToSenderName = null,
                    replyToPreview = null,
                    reactions = emptyMap(),
                    starredBy = emptyList(),
                    pollQuestion = null,
                    pollOptions = null,
                    pollVotes = null,
                    locationName = null,
                    latitude = null,
                    longitude = null,
                    effect = null,
                    splitTotal = null,
                    splitPaidUids = emptyList(),
                    updatedAt = Timestamp.now(),
                )
            } else msg
        }
        messagesByChat[chatId] = updatedList
        val isLatest = updatedList.lastOrNull()?.id == messageId
        chats = chats.map { c ->
            if (c.id == chatId) {
                c.copy(
                    lastMessageText = if (isLatest) "This message was deleted" else c.lastMessageText,
                    lastMessageType = if (isLatest) MessageType.TEXT.name else c.lastMessageType,
                    pinnedMessageId = if (c.pinnedMessageId == messageId) null else c.pinnedMessageId,
                    pinnedMessagePreview = if (c.pinnedMessageId == messageId) null else c.pinnedMessagePreview,
                )
            } else c
        }
        notice("Deleted for everyone")
    }

    val currentRoute = route
    Column(modifier = Modifier.fillMaxSize()) {
        // Slim unmistakable sandbox badge only shown in Virtual Box Test Mode
        Surface(
            color = verde.accent.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Science,
                    contentDescription = null,
                    tint = verde.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Virtual Box Test Account • Local only",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = verde.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onExitSandbox,
                    modifier = Modifier.testTag("exit_test_account_button"),
                ) {
                    Text("Exit", color = verde.accent, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        when (currentRoute) {
            is SandboxRoute.Settings -> {
                BackHandler { route = SandboxRoute.Home }
                SettingsScreen(
                    userPrivate = userPrivate,
                    themePreference = themePreference,
                    accentColorId = accentColorId,
                    wallpaperId = wallpaperId,
                    customWallpaperPath = customWallpaperPath,
                    wallpaperDimAlpha = wallpaperDimAlpha,
                    readReceipts = readReceipts,
                    appLockEnabled = appLockEnabled,
                    appLockPinHash = appLockPinHash,
                    appLockUseBiometric = appLockUseBiometric,
                    onBack = { route = SandboxRoute.Home },
                    onUpdateProfile = { name, about ->
                        userPrivate = userPrivate.copy(displayName = name, about = about)
                        notice("Profile updated locally")
                    },
                    onUpdateCustomAvatar = { dataUrl, reset ->
                        userPrivate = userPrivate.copy(photoUrl = if (reset) null else dataUrl)
                        notice(if (reset) "Avatar reset" else "Avatar updated locally")
                    },
                    onApplyThemeAndWallpaper = { theme, accent, wp, customPath, dim ->
                        onUpdateThemePrefs(theme, accent, wp, customPath, dim)
                        userPrivate = userPrivate.copy(themeMode = theme.name, accentColorId = accent, wallpaperId = wp)
                    },
                    onReadReceiptsChanged = { enabled ->
                        onReadReceiptsChanged(enabled)
                        userPrivate = userPrivate.copy(readReceipts = enabled)
                    },
                    onSetAppLockPin = onSetAppLockPin,
                    onDisableAppLock = onDisableAppLock,
                    onAppLockBiometricChanged = onAppLockBiometricChanged,
                    onTestNotification = { notice("Notifications are disabled in Virtual Box test mode.") },
                    onSignOut = onExitSandbox,
                )
            }

            is SandboxRoute.Starred -> {
                BackHandler { route = SandboxRoute.Home }
                val starred = messagesByChat.values.flatten().filter { TEST_UID in it.starredBy && !it.deletedForEveryone }
                StarredMessagesScreen(
                    starredMessages = starred,
                    chats = chats,
                    currentUserId = TEST_UID,
                    onBack = { route = SandboxRoute.Home },
                    onOpenChat = { cid -> route = SandboxRoute.Chat(cid) },
                    onUnstarMessage = { cid, msg ->
                        messagesByChat[cid] = messagesByChat[cid].orEmpty().map {
                            if (it.id == msg.id) it.copy(starredBy = it.starredBy - TEST_UID) else it
                        }
                    },
                )
            }

            is SandboxRoute.Chat -> {
                BackHandler { route = SandboxRoute.Home }
                val chat = chats.firstOrNull { it.id == currentRoute.chatId }
                if (chat != null) {
                    LaunchedEffect(chat.id) {
                        chats = chats.map {
                            if (it.id == chat.id && TEST_UID !in it.lastMessageReadBy) {
                                it.copy(lastMessageReadBy = it.lastMessageReadBy + TEST_UID)
                            } else it
                        }
                    }
                    ChatDetailScreen(
                        chat = chat,
                        allChats = chats,
                        currentUserId = TEST_UID,
                        messagesState = UiState.Success(messagesByChat[chat.id].orEmpty()),
                        publicUsers = publicUsers,
                        selfPhotoUrl = userPrivate.photoUrl,
                        scheduledMessages = emptyList(),
                        themePreference = themePreference,
                        accentColorId = accentColorId,
                        wallpaperId = wallpaperId,
                        customWallpaperPath = customWallpaperPath,
                        wallpaperDimAlpha = wallpaperDimAlpha,
                        hasChatWallpaperOverride = false,
                        downloadedMediaIds = emptySet(),
                        downloadingProgress = emptyMap(),
                        readReceiptsEnabled = readReceipts,
                        showBackButton = true,
                        consumeTopStatusBarInset = false,
                        onBack = { route = SandboxRoute.Home },
                        onSendText = { text, reply, burn, effect ->
                            sendLocalMessage(chat, MessageType.TEXT, text, replyTo = reply, burnAfterRead = burn, effect = effect)
                        },
                        onScheduleMessage = { _, _, _, _ -> notice("Scheduled send is local-only in test mode.") },
                        onSendScheduledNow = {},
                        onCancelScheduled = {},
                        onSendImage = { caption, data, reply ->
                            sendLocalMessage(chat, MessageType.IMAGE, caption, mediaData = data, replyTo = reply)
                        },
                        onSendGif = { caption, gifSource, reply ->
                            sendLocalMessage(chat, MessageType.GIF, caption, mediaData = gifSource, replyTo = reply)
                        },
                        onSendVideo = { caption, data, dur, reply ->
                            sendLocalMessage(chat, MessageType.VIDEO, caption, mediaData = data, durationSec = dur, replyTo = reply)
                        },
                        onSendVoiceNote = { data, dur, wave, reply ->
                            sendLocalMessage(chat, MessageType.AUDIO, "Voice note", mediaData = data, durationSec = dur, waveform = wave, replyTo = reply)
                        },
                        onDownloadMedia = {},
                        onSendPoll = { q, opts ->
                            sendLocalMessage(chat, MessageType.POLL, q)
                            notice("Poll created: ${opts.size} options")
                        },
                        onSendLocation = { name, _, _ -> sendLocalMessage(chat, MessageType.LOCATION, name) },
                        onSendDocument = { docName -> sendLocalMessage(chat, MessageType.DOCUMENT, docName) },
                        onSendSplitBill = { title, total -> sendLocalMessage(chat, MessageType.SPLIT_BILL, "$title ($$total)") },
                        onToggleSplitPaid = {},
                        onPinMessage = { msg ->
                            chats = chats.map {
                                if (it.id == chat.id) {
                                    it.copy(pinnedMessageId = msg?.id, pinnedMessagePreview = msg?.text?.take(120))
                                } else it
                            }
                        },
                        onForwardMessage = { target, msg ->
                            sendLocalMessage(target, MessageType.fromRaw(msg.messageType), msg.text, msg.mediaData, forwarded = true)
                            notice("Forwarded to ${target.resolveDisplayName(TEST_UID)}")
                        },
                        onForwardMessages = { targets, msgs ->
                            targets.forEach { target ->
                                msgs.forEach { msg ->
                                    sendLocalMessage(target, MessageType.fromRaw(msg.messageType), msg.text, msg.mediaData, forwarded = true)
                                }
                            }
                            notice(
                                if (msgs.size == 1 && targets.size == 1) "Forwarded to ${targets.first().resolveDisplayName(TEST_UID)}"
                                else "Forwarded ${msgs.size} message(s) to ${targets.size} chat(s)"
                            )
                        },
                        onToggleReaction = { msg, emoji ->
                            messagesByChat[chat.id] = messagesByChat[chat.id].orEmpty().map {
                                if (it.id == msg.id) {
                                    val next = it.reactions.toMutableMap()
                                    if (next[TEST_UID] == emoji) next.remove(TEST_UID) else next[TEST_UID] = emoji
                                    it.copy(reactions = next)
                                } else it
                            }
                        },
                        onToggleStar = { msg ->
                            messagesByChat[chat.id] = messagesByChat[chat.id].orEmpty().map {
                                if (it.id == msg.id) {
                                    val next = if (TEST_UID in it.starredBy) it.starredBy - TEST_UID else it.starredBy + TEST_UID
                                    it.copy(starredBy = next)
                                } else it
                            }
                        },
                        onVotePoll = { _, _ -> },
                        onMarkRead = {},
                        onEditMessage = { msgId, newText ->
                            messagesByChat[chat.id] = messagesByChat[chat.id].orEmpty().map {
                                if (it.id == msgId) it.copy(text = newText, edited = true) else it
                            }
                        },
                        onDeleteForEveryone = { msgId -> deleteForEveryoneLocal(chat.id, msgId) },
                        onDeleteForMe = { msg ->
                            messagesByChat[chat.id] = messagesByChat[chat.id].orEmpty().map {
                                if (it.id == msg.id) it.copy(deletedForUids = it.deletedForUids + TEST_UID) else it
                            }
                        },
                        onSetDisappearingTimer = { secs ->
                            chats = chats.map { if (it.id == chat.id) it.copy(disappearingSeconds = secs) else it }
                        },
                        onUpdateGroupPermissions = { editOnly, sendOnly, addOnly, approveNew ->
                            chats = chats.map {
                                if (it.id == chat.id) {
                                    it.copy(
                                        editSettingsAdminsOnly = editOnly,
                                        sendMessagesAdminsOnly = sendOnly,
                                        addMembersAdminsOnly = addOnly,
                                        approveNewMembers = approveNew,
                                    )
                                } else it
                            }
                        },
                        onUpdateGroupInfo = { title, desc, avatar, avatarChanged ->
                            chats = chats.map {
                                if (it.id == chat.id) {
                                    it.copy(
                                        title = title,
                                        description = desc,
                                        avatarUrl = if (avatarChanged) avatar else it.avatarUrl,
                                    )
                                } else it
                            }
                            notice("Group info updated")
                        },
                        onAddGroupMembers = { peers ->
                            chats = chats.map {
                                if (it.id == chat.id) {
                                    val nextIds = (it.memberUids + peers.map { p -> p.userId }).distinct()
                                    val nextNames = it.memberNames.toMutableMap().apply {
                                        peers.forEach { p -> put(p.userId, p.displayName) }
                                    }
                                    it.copy(memberUids = nextIds, memberNames = nextNames)
                                } else it
                            }
                            notice("Added ${peers.size} participant(s)")
                        },
                        onRemoveGroupMember = { targetUid, targetName ->
                            chats = chats.map {
                                if (it.id == chat.id) {
                                    val nextMembers = it.memberUids.filter { uid -> uid != targetUid }
                                    val nextAdmins = it.adminUids.filter { uid -> uid != targetUid }
                                        .ifEmpty { nextMembers.take(1) }
                                    val nextNames = it.memberNames.toMutableMap().apply { remove(targetUid) }
                                    it.copy(memberUids = nextMembers, adminUids = nextAdmins, memberNames = nextNames)
                                } else it
                            }
                            notice("Removed $targetName")
                        },
                        onToggleGroupAdmin = { targetUid, targetName, makeAdmin ->
                            chats = chats.map {
                                if (it.id == chat.id) {
                                    val nextAdmins = if (makeAdmin) {
                                        (it.adminUids + targetUid).distinct()
                                    } else {
                                        it.adminUids.filter { uid -> uid != targetUid }.ifEmpty { it.adminUids }
                                    }
                                    it.copy(adminUids = nextAdmins)
                                } else it
                            }
                            notice(if (makeAdmin) "$targetName is now an admin" else "Dismissed $targetName as admin")
                        },
                        onExitGroup = {
                            chats = chats.filter { it.id != chat.id }
                            route = SandboxRoute.Home
                            notice("You left ${chat.title}")
                        },
                        onDeleteGroup = {
                            chats = chats.filter { it.id != chat.id }
                            route = SandboxRoute.Home
                            notice("Deleted ${chat.title}")
                        },
                        onTypingChanged = {},
                        onStartCall = { notice("Calls require a real Firebase account.") },
                        onOpenWallpaperSettings = { route = SandboxRoute.Settings },
                        onApplyThemeAndWallpaper = { theme, accent, wp, customPath, dim, _ ->
                            onUpdateThemePrefs(theme, accent, wp, customPath, dim)
                        },
                        onResetChatWallpaper = {},
                        onToggleMute = {
                            chats = chats.map {
                                if (it.id == chat.id) {
                                    val next = if (TEST_UID in it.mutedBy) it.mutedBy - TEST_UID else it.mutedBy + TEST_UID
                                    it.copy(mutedBy = next)
                                } else it
                            }
                        },
                        onToggleArchive = {
                            chats = chats.map {
                                if (it.id == chat.id) {
                                    val next = if (TEST_UID in it.archivedBy) it.archivedBy - TEST_UID else it.archivedBy + TEST_UID
                                    it.copy(archivedBy = next)
                                } else it
                            }
                        },
                        onOpenStarredMessages = { route = SandboxRoute.Starred },
                        onPreviewNotification = { notice("Preview disabled in test mode") },
                    )
                } else {
                    LaunchedEffect(Unit) { route = SandboxRoute.Home }
                }
            }

            is SandboxRoute.Home -> {
                val unreadCount = chats.count { it.isUnreadFor(TEST_UID) }
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        Column {
                            HorizontalDivider(color = verde.divider.copy(alpha = 0.7f), thickness = 0.5.dp)
                            NavigationBar(
                                containerColor = verde.navBarContainer,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                SandboxTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val label = when (tab) {
                                        SandboxTab.CHATS -> stringResource(R.string.tab_chats)
                                        SandboxTab.UPDATES -> stringResource(R.string.tab_updates)
                                        SandboxTab.COMMUNITIES -> stringResource(R.string.tab_communities)
                                        SandboxTab.CALLS -> stringResource(R.string.tab_calls)
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = verde.chipSelectedBg,
                                            selectedIconColor = verde.chipSelectedText,
                                            selectedTextColor = verde.textPrimary,
                                            unselectedIconColor = verde.textSecondary,
                                            unselectedTextColor = verde.textSecondary,
                                        ),
                                        icon = {
                                            val icon = when (tab) {
                                                SandboxTab.CHATS -> if (selected) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat
                                                SandboxTab.UPDATES -> if (selected) Icons.Filled.DonutLarge else Icons.Outlined.DonutLarge
                                                SandboxTab.COMMUNITIES -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
                                                SandboxTab.CALLS -> if (selected) Icons.Filled.Call else Icons.Outlined.Call
                                            }
                                            if (tab == SandboxTab.CHATS && unreadCount > 0) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(containerColor = UnreadBadgeGreen, contentColor = Color.White) {
                                                            Text(unreadCount.toString())
                                                        }
                                                    },
                                                ) {
                                                    Icon(icon, contentDescription = label)
                                                }
                                            } else {
                                                Icon(icon, contentDescription = label)
                                            }
                                        },
                                        label = { Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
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
                        when (activeTab) {
                            SandboxTab.CHATS -> {
                                ChatsTab(
                                    currentUserId = TEST_UID,
                                    selfPhotoUrl = userPrivate.photoUrl,
                                    chatsState = UiState.Success(chats),
                                    publicUsersState = UiState.Success(publicUsers),
                                    selectedChatId = null,
                                    onOpenChat = { cid -> route = SandboxRoute.Chat(cid) },
                                    onOpenDirectChat = { peer ->
                                        val existing = chats.firstOrNull { peer.userId in it.memberUids && ChatType.fromRaw(it.chatType) == ChatType.DIRECT }
                                        if (existing != null) route = SandboxRoute.Chat(existing.id)
                                    },
                                    onCreateGroup = { title, _, peers ->
                                        val id = "vbox_grp_${UUID.randomUUID().toString().take(8)}"
                                        val grp = ChatThread(
                                            id = id,
                                            chatType = ChatType.GROUP.name,
                                            title = title,
                                            createdBy = TEST_UID,
                                            memberUids = listOf(TEST_UID) + peers.map { it.userId },
                                            adminUids = listOf(TEST_UID),
                                            memberNames = buildMap {
                                                put(TEST_UID, userPrivate.displayName)
                                                peers.forEach { put(it.userId, it.displayName) }
                                            },
                                            lastMessageText = "Group created",
                                            lastMessageType = MessageType.SYSTEM.name,
                                            updatedAt = Timestamp.now(),
                                        )
                                        chats = listOf(grp) + chats
                                        route = SandboxRoute.Chat(id)
                                    },
                                    onCreateGroupDetailed = { title, desc, peers, avatarUrl, editOnly, sendOnly, addOnly, approveNew ->
                                        val id = "vbox_grp_${UUID.randomUUID().toString().take(8)}"
                                        val grp = ChatThread(
                                            id = id,
                                            chatType = ChatType.GROUP.name,
                                            title = title,
                                            description = desc.ifBlank { null },
                                            avatarUrl = avatarUrl,
                                            createdBy = TEST_UID,
                                            memberUids = listOf(TEST_UID) + peers.map { it.userId },
                                            adminUids = listOf(TEST_UID),
                                            memberNames = buildMap {
                                                put(TEST_UID, userPrivate.displayName)
                                                peers.forEach { put(it.userId, it.displayName) }
                                            },
                                            lastMessageText = "Group created",
                                            lastMessageType = MessageType.SYSTEM.name,
                                            editSettingsAdminsOnly = editOnly,
                                            sendMessagesAdminsOnly = sendOnly,
                                            addMembersAdminsOnly = addOnly,
                                            approveNewMembers = approveNew,
                                            updatedAt = Timestamp.now(),
                                        )
                                        chats = listOf(grp) + chats
                                        route = SandboxRoute.Chat(id)
                                    },
                                    onToggleChatFlag = { chat, field ->
                                        chats = chats.map {
                                            if (it.id == chat.id) {
                                                when (field) {
                                                    "archivedBy" -> it.copy(archivedBy = if (TEST_UID in it.archivedBy) it.archivedBy - TEST_UID else it.archivedBy + TEST_UID)
                                                    "pinnedBy" -> it.copy(pinnedBy = if (TEST_UID in it.pinnedBy) it.pinnedBy - TEST_UID else it.pinnedBy + TEST_UID)
                                                    "mutedBy" -> it.copy(mutedBy = if (TEST_UID in it.mutedBy) it.mutedBy - TEST_UID else it.mutedBy + TEST_UID)
                                                    "favoritedBy" -> it.copy(favoritedBy = if (TEST_UID in it.favoritedBy) it.favoritedBy - TEST_UID else it.favoritedBy + TEST_UID)
                                                    else -> it
                                                }
                                            } else it
                                        }
                                    },
                                    onOpenStarredMessages = { route = SandboxRoute.Starred },
                                    onOpenSettings = { route = SandboxRoute.Settings },
                                    onQuickCameraClick = { notice("Use the Updates tab camera to test photo + song statuses.") },
                                    isChatUnread = { it.isUnreadFor(TEST_UID) },
                                )
                            }

                            SandboxTab.UPDATES -> {
                                UpdatesTab(
                                    currentUserId = TEST_UID,
                                    userPrivate = userPrivate,
                                    publicUsers = publicUsers,
                                    statusesState = UiState.Success(statuses),
                                    channelsState = UiState.Success(channels),
                                    onPostStatus = { type, text, bg, media, song ->
                                        val newStatus = StatusUpdate(
                                            id = "vst_${UUID.randomUUID().toString().take(8)}",
                                            authorId = TEST_UID,
                                            authorName = userPrivate.displayName,
                                            authorPhotoUrl = userPrivate.photoUrl,
                                            statusType = type.name,
                                            text = text,
                                            backgroundColorHex = bg,
                                            mediaData = media,
                                            songData = song?.dataUrl,
                                            songTitle = song?.title,
                                            songArtist = song?.artist,
                                            songDurationSec = song?.durationSec,
                                            visibility = "PUBLIC",
                                            createdAt = Timestamp.now(),
                                        )
                                        statuses = listOf(newStatus) + statuses
                                        notice("Status posted locally")
                                    },
                                    onMarkStatusViewed = { st ->
                                        if (TEST_UID !in st.viewedBy) {
                                            statuses = statuses.map {
                                                if (it.id == st.id) {
                                                    it.copy(
                                                        viewedBy = it.viewedBy + TEST_UID,
                                                        viewerTimestamps = it.viewerTimestamps + (TEST_UID to System.currentTimeMillis()),
                                                    )
                                                } else it
                                            }
                                        }
                                    },
                                    onReactToStatus = { st, emoji ->
                                        statuses = statuses.map {
                                            if (it.id == st.id) {
                                                val next = it.reactions.toMutableMap()
                                                if (next[TEST_UID] == emoji) next.remove(TEST_UID) else next[TEST_UID] = emoji
                                                it.copy(reactions = next)
                                            } else it
                                        }
                                    },
                                    onReplyToStatus = { st, replyText ->
                                        val targetChat = chats.firstOrNull { st.authorId in it.memberUids && ChatType.fromRaw(it.chatType) == ChatType.DIRECT }
                                        if (targetChat != null) {
                                            val preview = buildString {
                                                append(if (StatusType.fromRaw(st.statusType) == StatusType.IMAGE) "Photo status" else st.text)
                                                if (!st.songTitle.isNullOrBlank()) append(" • ♫ ${st.songTitle}")
                                            }.take(180)
                                            sendLocalMessage(
                                                chat = targetChat,
                                                type = MessageType.TEXT,
                                                text = replyText,
                                                replyTo = ChatMessage(
                                                    id = "status_${st.id}",
                                                    senderName = "${st.authorName} • Status",
                                                    text = preview,
                                                ),
                                            )
                                            notice("Reply sent to ${st.authorName}")
                                        }
                                    },
                                    onDeleteStatus = { st ->
                                        statuses = statuses.filterNot { it.id == st.id }
                                        notice("Status deleted")
                                    },
                                    onCreateChannel = { _, _ -> notice("Channel creation is disabled in test mode.") },
                                    onToggleFollowChannel = {},
                                    onOpenChannelPosts = {
                                        UiState.Success(
                                            listOf(
                                                ChannelPost(
                                                    id = "vcp_1",
                                                    channelId = "vch_1",
                                                    ownerId = PEER_ANJANA_UID,
                                                    text = "Status replies & music stickers are now live!",
                                                    createdAt = Timestamp(Date(nowMs - 3_600_000L)),
                                                )
                                            )
                                        )
                                    },
                                    onPostToChannel = { _, _ -> },
                                    onNotice = ::notice,
                                )
                            }

                            SandboxTab.COMMUNITIES -> {
                                CommunitiesTab(
                                    currentUserId = TEST_UID,
                                    communitiesState = UiState.Success(communities),
                                    chats = chats,
                                    onCreateCommunity = { name, desc, linked ->
                                        val comm = Community(
                                            id = "vcm_${UUID.randomUUID().toString().take(8)}",
                                            ownerId = TEST_UID,
                                            name = name.trim(),
                                            description = desc.trim(),
                                            memberUids = listOf(TEST_UID),
                                            linkedGroupIds = linked,
                                            announcementText = "Welcome to ${name.trim()}!",
                                            createdAt = Timestamp.now(),
                                        )
                                        communities = listOf(comm) + communities
                                        notice("Community created locally")
                                    },
                                    onCreateCommunityWithAvatar = { name, desc, linked, avatarUrl ->
                                        val comm = Community(
                                            id = "vcm_${UUID.randomUUID().toString().take(8)}",
                                            ownerId = TEST_UID,
                                            name = name.trim(),
                                            description = desc.trim(),
                                            memberUids = listOf(TEST_UID),
                                            linkedGroupIds = linked,
                                            announcementText = "Welcome to ${name.trim()}!",
                                            avatarUrl = avatarUrl,
                                            createdAt = Timestamp.now(),
                                        )
                                        communities = listOf(comm) + communities
                                        notice("Community created locally")
                                    },
                                    onUpdateCommunity = { commId, linked, announcement ->
                                        communities = communities.map {
                                            if (it.id == commId) {
                                                it.copy(
                                                    linkedGroupIds = linked ?: it.linkedGroupIds,
                                                    announcementText = announcement ?: it.announcementText,
                                                )
                                            } else it
                                        }
                                        notice(if (announcement != null) "Announcement posted" else "Groups updated")
                                    },
                                    onOpenGroupChat = { cid -> route = SandboxRoute.Chat(cid) },
                                )
                            }

                            SandboxTab.CALLS -> {
                                CallsTab(
                                    currentUserId = TEST_UID,
                                    callsState = UiState.Success(calls),
                                    publicUsers = publicUsers,
                                    onStartCall = { notice("Calls require a real Firebase account.") },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
