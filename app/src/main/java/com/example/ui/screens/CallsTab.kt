package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.CallDirection
import com.example.data.CallLog
import com.example.data.CallSession
import com.example.data.CallStatus
import com.example.data.CallType
import com.example.data.UiState
import com.example.data.UserPublic
import com.example.data.WebRtcCallManager
import com.example.ui.MessagingViewModel
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.MissedCallRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection
import org.webrtc.SurfaceViewRenderer
import java.util.UUID

data class ActiveCallSession(
    val peerUid: String,
    val peerName: String,
    val peerPhotoUrl: String?,
    val callType: CallType,
    val sessionId: String = "call_${UUID.randomUUID().toString().replace("-", "").take(18)}",
    val isCaller: Boolean = true,
    val offerSdp: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallsTab(
    currentUserId: String,
    callsState: UiState<List<CallLog>>,
    publicUsers: List<UserPublic>,
    onStartCall: (ActiveCallSession) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var showNewCallSheet by remember { mutableStateOf(false) }
    val callableUsers = remember(publicUsers, currentUserId) {
        publicUsers.filter { it.userId != currentUserId }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = verde.topBarContainer),
                title = {
                    Text(
                        text = "Calls",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp,
                    )
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewCallSheet = true },
                containerColor = EmeraldPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .pressScale()
                    .testTag("new_call_fab"),
            ) {
                Icon(Icons.Filled.AddIcCall, contentDescription = "Start call")
            }
        },
    ) { innerPadding ->
        when (callsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(callsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val calls = callsState.data
                if (calls.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = null,
                            tint = EmeraldPrimary.copy(alpha = 0.6f),
                            modifier = Modifier.size(64.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("No recent calls", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tap the call button below or inside any chat to start a voice or video call.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        item(key = "recent_header") {
                            Text(
                                text = "Recent",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                        items(calls, key = { it.id }) { log ->
                            val isMissed = CallDirection.fromRaw(log.direction) == CallDirection.MISSED
                            val callType = CallType.fromRaw(log.callType)
                            val resolvedPeerPhoto = publicUsers.firstOrNull { it.userId == log.peerUid }?.photoUrl
                                ?: log.peerPhotoUrl
                            val dirIcon = when (CallDirection.fromRaw(log.direction)) {
                                CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
                                CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
                                CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
                            }
                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = log.peerName,
                                        color = if (isMissed) MissedCallRed else verde.textPrimary,
                                        fontWeight = FontWeight.Medium,
                                    )
                                },
                                supportingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = dirIcon,
                                            contentDescription = null,
                                            tint = if (isMissed) MissedCallRed else EmeraldPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        val durText = if (log.durationSeconds > 0L) " • ${log.durationSeconds}s" else ""
                                        Text(
                                            text = "${TimestampFormatter.formatChatListTime(log.createdAt)}$durText",
                                            color = verde.textSecondary,
                                        )
                                    }
                                },
                                leadingContent = {
                                    UserAvatar(name = log.peerName, photoUrl = resolvedPeerPhoto, size = 46.dp)
                                },
                                trailingContent = {
                                    if (log.peerUid != currentUserId) {
                                        IconButton(onClick = {
                                            onStartCall(
                                                ActiveCallSession(
                                                    peerUid = log.peerUid,
                                                    peerName = log.peerName,
                                                    peerPhotoUrl = resolvedPeerPhoto,
                                                    callType = callType,
                                                )
                                            )
                                        }) {
                                            Icon(
                                                imageVector = if (callType == CallType.VIDEO) Icons.Filled.Videocam else Icons.Filled.Call,
                                                contentDescription = "Call again",
                                                tint = EmeraldPrimary,
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewCallSheet) {
        ModalBottomSheet(onDismissRequest = { showNewCallSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Start a call",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                if (callableUsers.isEmpty()) {
                    Text(
                        text = "No other contacts are signed in to VerdeChat yet. Once another user joins, you can place voice or video calls here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(callableUsers, key = { it.userId }) { user ->
                            ListItem(
                                headlineContent = { Text(user.displayName, fontWeight = FontWeight.Medium) },
                                supportingContent = {
                                    Text(
                                        text = if (user.online) "Online" else user.about,
                                        color = if (user.online) EmeraldPrimary else verde.textSecondary,
                                        maxLines = 1,
                                    )
                                },
                                leadingContent = {
                                    UserAvatar(
                                        name = user.displayName,
                                        photoUrl = user.photoUrl,
                                        isOnline = user.online,
                                        size = 42.dp,
                                    )
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = {
                                            showNewCallSheet = false
                                            onStartCall(
                                                ActiveCallSession(
                                                    peerUid = user.userId,
                                                    peerName = user.displayName,
                                                    peerPhotoUrl = user.photoUrl,
                                                    callType = CallType.VOICE,
                                                )
                                            )
                                        }) {
                                            Icon(Icons.Filled.Call, contentDescription = "Voice call", tint = EmeraldPrimary)
                                        }
                                        IconButton(onClick = {
                                            showNewCallSheet = false
                                            onStartCall(
                                                ActiveCallSession(
                                                    peerUid = user.userId,
                                                    peerName = user.displayName,
                                                    peerPhotoUrl = user.photoUrl,
                                                    callType = CallType.VIDEO,
                                                )
                                            )
                                        }) {
                                            Icon(Icons.Filled.Videocam, contentDescription = "Video call", tint = EmeraldPrimary)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IncomingCallDialog(
    session: CallSession,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val isVideo = CallType.fromRaw(session.callType) == CallType.VIDEO
    val pulseTransition = rememberInfiniteTransition(label = "incomingCallPulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringScale",
    )

    Dialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(28.dp),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = EmeraldPrimary.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isVideo) "Incoming video call" else "Incoming voice call",
                            color = EmeraldPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .scale(ringScale)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.18f)),
                    )
                    UserAvatar(
                        name = session.callerName,
                        photoUrl = session.callerPhotoUrl,
                        size = 116.dp,
                    )
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    text = session.callerName,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "VerdeChat end-to-end encrypted",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp, start = 24.dp, end = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = MissedCallRed,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(66.dp)
                            .pressScale()
                            .clip(CircleShape)
                            .clickable(onClick = onDecline)
                            .testTag("decline_incoming_call"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "Decline call",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Decline", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = EmeraldPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(66.dp)
                            .pressScale()
                            .clip(CircleShape)
                            .clickable(onClick = onAccept)
                            .testTag("accept_incoming_call"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                                contentDescription = "Accept call",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Accept", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun CallOverlayDialog(
    session: ActiveCallSession,
    currentUserId: String,
    vm: MessagingViewModel,
    onEndCall: (CallDirection, Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isVideoCall = session.callType == CallType.VIDEO
    val requiredPermissions = remember(isVideoCall) {
        if (isVideoCall) {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
    }

    var permissionsGranted by remember(session.sessionId) {
        mutableStateOf(
            requiredPermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    var elapsedSeconds by remember(session.sessionId) { mutableLongStateOf(0L) }
    var muted by remember(session.sessionId) { mutableStateOf(false) }
    var speaker by remember(session.sessionId) { mutableStateOf(isVideoCall) }
    var videoEnabled by remember(session.sessionId) { mutableStateOf(isVideoCall) }
    var remoteVideoAvailable by remember(session.sessionId) { mutableStateOf(false) }
    var callStatusLabel by remember(session.sessionId) {
        mutableStateOf(if (session.isCaller) "Calling..." else "Connecting...")
    }
    var callConnected by remember(session.sessionId) { mutableStateOf(false) }
    var callError by remember(session.sessionId) { mutableStateOf<String?>(null) }
    var finished by remember(session.sessionId) { mutableStateOf(false) }

    val latestOnEndCall by rememberUpdatedState(onEndCall)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allGranted = requiredPermissions.all { result[it] == true }
        permissionsGranted = allGranted
        if (!allGranted) {
            callError = if (isVideoCall) {
                "Microphone and camera permissions are required for video calls."
            } else {
                "Microphone permission is required for voice calls."
            }
        }
    }

    LaunchedEffect(session.sessionId) {
        if (!permissionsGranted) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    val rtcManager = remember(session.sessionId, permissionsGranted) {
        if (!permissionsGranted) {
            null
        } else {
            WebRtcCallManager(
                context = context,
                isVideoCall = isVideoCall,
                onLocalIceCandidate = { cand ->
                    scope.launch {
                        vm.sendIceCandidate(
                            sessionId = session.sessionId,
                            memberUids = listOf(currentUserId, session.peerUid),
                            sdpMid = cand.sdpMid ?: "0",
                            sdpMLineIndex = cand.sdpMLineIndex,
                            candidate = cand.sdp,
                        )
                    }
                },
                onIceStateChanged = { iceState ->
                    when (iceState) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            callConnected = true
                            callStatusLabel = "Connected"
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED -> {
                            if (callConnected) callStatusLabel = "Reconnecting..."
                        }
                        PeerConnection.IceConnectionState.FAILED -> {
                            callError = "Connection lost"
                        }
                        else -> {}
                    }
                },
                onRemoteVideoChanged = { hasVideo ->
                    remoteVideoAvailable = hasVideo
                },
                onCallError = { msg ->
                    callError = msg
                },
            )
        }
    }

    val terminateCall: (CallStatus, CallDirection) -> Unit = { targetStatus, dir ->
        if (!finished) {
            finished = true
            val finalDuration = elapsedSeconds
            scope.launch {
                vm.updateCallSessionStatus(session.sessionId, targetStatus)
            }
            rtcManager?.release()
            latestOnEndCall(dir, finalDuration)
        }
    }

    DisposableEffect(session.sessionId, rtcManager) {
        onDispose {
            rtcManager?.release()
        }
    }

    // Signaling setup (Create offer OR accept offer + answer)
    LaunchedEffect(session.sessionId, rtcManager) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (session.isCaller) {
            val offerRes = rtc.createOfferSdp()
            if (offerRes.isFailure) {
                callError = offerRes.exceptionOrNull()?.localizedMessage ?: "Failed to initiate call"
                return@LaunchedEffect
            }
            val offerSdp = offerRes.getOrThrow()
            callStatusLabel = "Ringing..."
            val createRes = vm.createCallSession(
                sessionId = session.sessionId,
                calleeUid = session.peerUid,
                calleeName = session.peerName,
                calleePhotoUrl = session.peerPhotoUrl,
                callType = session.callType,
                offerSdp = offerSdp,
            )
            if (createRes.isFailure) {
                callError = createRes.exceptionOrNull()?.localizedMessage ?: "Unable to reach recipient"
            }
        } else {
            val offerSdp = session.offerSdp
            if (offerSdp.isNullOrBlank()) {
                callError = "Call offer unavailable"
                return@LaunchedEffect
            }
            val ansRes = rtc.acceptOfferAndCreateAnswer(offerSdp)
            if (ansRes.isFailure) {
                callError = ansRes.exceptionOrNull()?.localizedMessage ?: "Could not answer call"
                return@LaunchedEffect
            }
            val answerSdp = ansRes.getOrThrow()
            vm.answerCallSession(session.sessionId, answerSdp)
                .onSuccess {
                    callConnected = true
                    callStatusLabel = "Connected"
                }
                .onFailure {
                    callError = it.localizedMessage ?: "Failed to connect call"
                }
        }
    }

    // Observe Firestore call_session status & answer SDP
    LaunchedEffect(session.sessionId, rtcManager) {
        val rtc = rtcManager ?: return@LaunchedEffect
        var appliedAnswer = false
        vm.observeCallSession(session.sessionId).collect { doc ->
            val remote = doc ?: return@collect
            if (!appliedAnswer && session.isCaller && !remote.answerSdp.isNullOrBlank()) {
                appliedAnswer = true
                callConnected = true
                callStatusLabel = "Connected"
                rtc.applyRemoteAnswer(remote.answerSdp)
            }
            when (CallStatus.fromRaw(remote.status)) {
                CallStatus.CONNECTED -> {
                    callConnected = true
                    callStatusLabel = "Connected"
                }
                CallStatus.DECLINED -> {
                    callStatusLabel = "Call declined"
                    delay(900L)
                    terminateCall(
                        CallStatus.DECLINED,
                        if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                    )
                }
                CallStatus.MISSED -> {
                    callStatusLabel = "No answer"
                    delay(900L)
                    terminateCall(
                        CallStatus.MISSED,
                        if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                    )
                }
                CallStatus.ENDED -> {
                    callStatusLabel = "Call ended"
                    delay(600L)
                    terminateCall(
                        CallStatus.ENDED,
                        if (session.isCaller) CallDirection.OUTGOING else CallDirection.INCOMING,
                    )
                }
                CallStatus.RINGING -> Unit
            }
        }
    }

    // Observe peer ICE candidates
    LaunchedEffect(session.sessionId, rtcManager) {
        val rtc = rtcManager ?: return@LaunchedEffect
        val seenCandidateIds = mutableSetOf<String>()
        vm.observeCallCandidates(session.sessionId).collect { records ->
            records.forEach { rec ->
                if (rec.senderId != currentUserId && seenCandidateIds.add(rec.id)) {
                    rtc.addRemoteIceCandidate(
                        IceCandidate(rec.sdpMid, rec.sdpMLineIndex, rec.candidate)
                    )
                }
            }
        }
    }

    // Ring timeout for unanswered outgoing calls (45 seconds)
    LaunchedEffect(session.sessionId, callConnected, permissionsGranted) {
        if (session.isCaller && permissionsGranted && !callConnected) {
            delay(45_000L)
            if (!callConnected && !finished) {
                callStatusLabel = "No answer"
                terminateCall(CallStatus.MISSED, CallDirection.OUTGOING)
            }
        }
    }

    // Call duration timer (starts only once connected)
    LaunchedEffect(session.sessionId, callConnected) {
        if (callConnected) {
            while (!finished) {
                delay(1000L)
                elapsedSeconds += 1L
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "outgoingRingPulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )

    Dialog(
        onDismissRequest = {
            val endDir = when {
                !callConnected && session.isCaller -> CallDirection.OUTGOING
                !callConnected -> CallDirection.MISSED
                session.isCaller -> CallDirection.OUTGOING
                else -> CallDirection.INCOMING
            }
            val endStatus = if (callConnected) CallStatus.ENDED else CallStatus.MISSED
            terminateCall(endStatus, endDir)
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Remote full-screen video when connected on a video call
            if (isVideoCall && rtcManager != null) {
                AnimatedVisibility(
                    visible = remoteVideoAvailable,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).also { rtcManager.initRemoteRenderer(it) }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Center / top avatar & call info (shown during audio calls or before remote video starts)
            if (!isVideoCall || !remoteVideoAvailable) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 72.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!callConnected && permissionsGranted && callError == null) {
                            Box(
                                modifier = Modifier
                                    .size(142.dp)
                                    .scale(ringScale)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.2f)),
                            )
                        }
                        UserAvatar(
                            name = session.peerName,
                            photoUrl = session.peerPhotoUrl,
                            size = 112.dp,
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = session.peerName,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (callConnected) {
                            val mins = elapsedSeconds / 60
                            val secs = elapsedSeconds % 60
                            "%02d:%02d".format(mins, secs)
                        } else {
                            callStatusLabel
                        },
                        color = if (callConnected) EmeraldPrimary else Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (callConnected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            } else {
                // Compact top overlay during active video call
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(20.dp),
                ) {
                    Text(
                        text = session.peerName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Local PiP Video Preview (top-right)
            if (isVideoCall && videoEnabled && rtcManager != null && permissionsGranted) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(width = 104.dp, height = 148.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .background(Color(0xFF101D25)),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).also { rtcManager.initLocalRenderer(it) }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Permission or WebRTC error card
            if (!permissionsGranted || callError != null) {
                Surface(
                    color = Color(0xFF1F2C34),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = callError ?: "Microphone permission is needed to place this call.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!permissionsGranted) {
                                Button(
                                    onClick = { permissionLauncher.launch(requiredPermissions) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                ) {
                                    Text("Allow")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    terminateCall(
                                        CallStatus.ENDED,
                                        if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                                    )
                                },
                            ) {
                                Text("Close", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Bottom Call Control Bar
            Surface(
                color = Color(0xFF1F2C34).copy(alpha = 0.94f),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        speaker = !speaker
                        rtcManager?.setSpeakerphone(speaker)
                    }) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "Speaker",
                            tint = if (speaker) EmeraldPrimary else Color.White,
                        )
                    }
                    IconButton(onClick = {
                        videoEnabled = !videoEnabled
                        rtcManager?.setVideoEnabled(videoEnabled)
                    }) {
                        Icon(
                            imageVector = if (videoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                            contentDescription = "Toggle video",
                            tint = if (videoEnabled) EmeraldPrimary else Color.White,
                        )
                    }
                    if (isVideoCall && videoEnabled) {
                        IconButton(onClick = { rtcManager?.switchCamera() }) {
                            Icon(
                                imageVector = Icons.Filled.Cameraswitch,
                                contentDescription = "Switch camera",
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(onClick = {
                        muted = !muted
                        rtcManager?.setMuted(muted)
                    }) {
                        Icon(
                            imageVector = if (muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = "Mute microphone",
                            tint = if (muted) EmeraldPrimary else Color.White,
                        )
                    }
                    Surface(
                        color = MissedCallRed,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(54.dp)
                            .pressScale()
                            .clip(CircleShape)
                            .clickable {
                                val endDir = when {
                                    callConnected && session.isCaller -> CallDirection.OUTGOING
                                    callConnected -> CallDirection.INCOMING
                                    session.isCaller -> CallDirection.OUTGOING
                                    else -> CallDirection.MISSED
                                }
                                val endStatus = if (callConnected) CallStatus.ENDED else CallStatus.ENDED
                                terminateCall(endStatus, endDir)
                            }
                            .testTag("end_call_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CallEnd, contentDescription = "End call", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
