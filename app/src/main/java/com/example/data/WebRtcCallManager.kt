package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.suspendCancellableCoroutine
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera1Enumerator
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RendererCommon
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoCapturer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.JavaAudioDeviceModule
import kotlin.coroutines.resume

class WebRtcCallManager(
    context: Context,
    private val isVideoCall: Boolean,
    private val onLocalIceCandidate: (IceCandidate) -> Unit,
    private val onIceStateChanged: (PeerConnection.IceConnectionState) -> Unit,
    private val onRemoteVideoChanged: (Boolean) -> Unit,
    private val onCallError: (String) -> Unit,
    private val onCameraWarning: ((String) -> Unit)? = null,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val eglBase: EglBase? = if (isVideoCall) {
        runCatching { EglBase.create(null, EglBase.CONFIG_PLAIN) }
            .getOrElse { runCatching { EglBase.create() }.getOrNull() }
    } else {
        null
    }

    private var audioDeviceModule: JavaAudioDeviceModule? = null
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var remoteAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var remoteVideoTrack: VideoTrack? = null
    private var videoCapturer: VideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null
    @Volatile
    private var remoteFirstFrameRendered = false
    @Volatile
    private var hasRetriedIceRestart = false

    @Volatile
    private var remoteDescriptionSet = false
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    @Volatile
    private var isReleased = false
    @Volatile
    private var isMuted = false

    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerState: Boolean = false
    private var previousMicMute: Boolean = false
    private var audioFocusRequest: AudioFocusRequest? = null
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        Log.d(TAG, "Audio focus changed: $change")
    }

    init {
        try {
            initializeAudio(isVideoCall)
            initializePeerConnectionFactory()
            createPeerConnection()
            setupLocalMedia()
        } catch (t: Throwable) {
            Log.e(TAG, "WebRTC initialization failed", t)
            postMain { onCallError(t.localizedMessage ?: "Failed to initialize audio/video hardware") }
        }
    }

    private fun postMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun initializeAudio(speakerDefault: Boolean) {
        previousAudioMode = audioManager.mode
        @Suppress("DEPRECATION")
        previousSpeakerState = audioManager.isSpeakerphoneOn
        previousMicMute = audioManager.isMicrophoneMute

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(audioFocusListener, mainHandler)
                .build()
            audioFocusRequest = focusReq
            audioManager.requestAudioFocus(focusReq)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_VOICE_CALL,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE,
            )
        }

        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isMicrophoneMute = false
        setSpeakerphone(speakerDefault)
    }

    private fun initializePeerConnectionFactory() {
        if (!factoryInitialized) {
            synchronized(initLock) {
                if (!factoryInitialized) {
                    PeerConnectionFactory.initialize(
                        PeerConnectionFactory.InitializationOptions.builder(appContext)
                            .setEnableInternalTracer(false)
                            .createInitializationOptions()
                    )
                    factoryInitialized = true
                }
            }
        }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val adm = JavaAudioDeviceModule.builder(appContext)
            .setUseHardwareAcousticEchoCanceler(JavaAudioDeviceModule.isBuiltInAcousticEchoCancelerSupported())
            .setUseHardwareNoiseSuppressor(JavaAudioDeviceModule.isBuiltInNoiseSuppressorSupported())
            .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
            .setAudioAttributes(audioAttrs)
            .setAudioRecordErrorCallback(object : JavaAudioDeviceModule.AudioRecordErrorCallback {
                override fun onWebRtcAudioRecordInitError(errorMessage: String?) {
                    Log.e(TAG, "AudioRecord init error: $errorMessage")
                }

                override fun onWebRtcAudioRecordStartError(
                    errorCode: JavaAudioDeviceModule.AudioRecordStartErrorCode?,
                    errorMessage: String?,
                ) {
                    Log.e(TAG, "AudioRecord start error [$errorCode]: $errorMessage")
                }

                override fun onWebRtcAudioRecordError(errorMessage: String?) {
                    Log.e(TAG, "AudioRecord error: $errorMessage")
                }
            })
            .setAudioTrackErrorCallback(object : JavaAudioDeviceModule.AudioTrackErrorCallback {
                override fun onWebRtcAudioTrackInitError(errorMessage: String?) {
                    Log.e(TAG, "AudioTrack init error: $errorMessage")
                }

                override fun onWebRtcAudioTrackStartError(
                    errorCode: JavaAudioDeviceModule.AudioTrackStartErrorCode?,
                    errorMessage: String?,
                ) {
                    Log.e(TAG, "AudioTrack start error [$errorCode]: $errorMessage")
                }

                override fun onWebRtcAudioTrackError(errorMessage: String?) {
                    Log.e(TAG, "AudioTrack error: $errorMessage")
                }
            })
            .createAudioDeviceModule()

        adm.setMicrophoneMute(false)
        adm.setSpeakerMute(false)
        audioDeviceModule = adm

        val factoryBuilder = PeerConnectionFactory.builder()
            .setAudioDeviceModule(adm)
        val egl = eglBase
        if (isVideoCall && egl != null) {
            val encoderFactory = DefaultVideoEncoderFactory(egl.eglBaseContext, true, true)
            val decoderFactory = DefaultVideoDecoderFactory(egl.eglBaseContext)
            factoryBuilder
                .setVideoEncoderFactory(encoderFactory)
                .setVideoDecoderFactory(decoderFactory)
        }
        factory = factoryBuilder.createPeerConnectionFactory()
    }

    private fun createPeerConnection() {
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun3.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun4.l.google.com:19302").createIceServer(),
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            iceCandidatePoolSize = 4
        }
        peerConnection = factory?.createPeerConnection(
            rtcConfig,
            object : PeerConnection.Observer {
                override fun onSignalingChange(newState: PeerConnection.SignalingState?) {}

                override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                    if (newState != null && !isReleased) {
                        postMain { onIceStateChanged(newState) }
                    }
                }

                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}

                override fun onIceCandidate(candidate: IceCandidate?) {
                    if (candidate != null && !isReleased) {
                        postMain { onLocalIceCandidate(candidate) }
                    }
                }

                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {
                    stream?.audioTracks?.forEach { track ->
                        attachRemoteAudioTrack(track)
                    }
                    val remoteTrack = stream?.videoTracks?.firstOrNull()
                    if (remoteTrack != null && remoteVideoTrack == null) {
                        remoteVideoTrack = remoteTrack
                        postMain {
                            remoteRenderer?.let { remoteTrack.addSink(it) }
                            if (remoteFirstFrameRendered) {
                                onRemoteVideoChanged(true)
                            }
                        }
                    }
                }

                override fun onRemoveStream(stream: MediaStream?) {}
                override fun onDataChannel(dc: DataChannel?) {}
                override fun onRenegotiationNeeded() {}

                override fun onTrack(transceiver: RtpTransceiver?) {
                    val track = transceiver?.receiver?.track() ?: return
                    if (isReleased) return
                    when (track) {
                        is AudioTrack -> attachRemoteAudioTrack(track)
                        is VideoTrack -> {
                            remoteVideoTrack = track
                            postMain {
                                remoteRenderer?.let { track.addSink(it) }
                                if (remoteFirstFrameRendered) {
                                    onRemoteVideoChanged(true)
                                }
                            }
                        }
                    }
                }
            },
        )
        runCatching {
            peerConnection?.setAudioPlayout(true)
            peerConnection?.setAudioRecording(true)
        }
    }

    private fun attachRemoteAudioTrack(track: AudioTrack) {
        remoteAudioTrack = track
        runCatching {
            track.setEnabled(true)
            track.setVolume(1.0)
            audioDeviceModule?.setSpeakerMute(false)
        }
    }

    private fun setupLocalMedia() {
        val pcFactory = factory ?: return
        val pc = peerConnection ?: return

        val audioConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        }
        val aSource = pcFactory.createAudioSource(audioConstraints)
        val aTrack = pcFactory.createAudioTrack("ARDAMSa0", aSource).apply { setEnabled(true) }
        audioSource = aSource
        localAudioTrack = aTrack
        pc.addTrack(aTrack, listOf("ARDAMS"))

        if (isVideoCall) {
            startCameraCapture()
        }
    }

    private fun startCameraCapture() {
        val pcFactory = factory ?: return
        val pc = peerConnection ?: return
        if (localVideoTrack != null) return

        val capturer = createCameraCapturer() ?: run {
            postMain { onCameraWarning?.invoke("No camera available — continuing with audio") }
            return
        }
        val egl = eglBase ?: return
        try {
            val helper = SurfaceTextureHelper.create("VerdeCaptureThread", egl.eglBaseContext)
            val vSource = pcFactory.createVideoSource(capturer.isScreencast)
            capturer.initialize(helper, appContext, vSource.capturerObserver)
            try {
                capturer.startCapture(720, 1280, 30)
            } catch (_: Exception) {
                capturer.startCapture(640, 480, 24)
            }
            val vTrack = pcFactory.createVideoTrack("ARDAMSv0", vSource).apply { setEnabled(true) }
            videoCapturer = capturer
            surfaceTextureHelper = helper
            videoSource = vSource
            localVideoTrack = vTrack
            pc.addTrack(vTrack, listOf("ARDAMS"))
            localRenderer?.let { vTrack.addSink(it) }
        } catch (t: Throwable) {
            Log.w(TAG, "Camera capture failed", t)
            runCatching { capturer.dispose() }
            postMain { onCameraWarning?.invoke("Camera unavailable — continuing with audio") }
        }
    }

    private fun createCameraCapturer(): VideoCapturer? {
        val enumerator = if (Camera2Enumerator.isSupported(appContext)) {
            Camera2Enumerator(appContext)
        } else {
            Camera1Enumerator(false)
        }
        val deviceNames = enumerator.deviceNames
        val front = deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
        if (front != null) {
            enumerator.createCapturer(front, null)?.let { return it }
        }
        val back = deviceNames.firstOrNull { !enumerator.isFrontFacing(it) }
        if (back != null) {
            enumerator.createCapturer(back, null)?.let { return it }
        }
        return null
    }

    fun initLocalRenderer(renderer: SurfaceViewRenderer) {
        if (isReleased) return
        val egl = eglBase ?: return
        if (localRenderer === renderer) return
        localRenderer?.let { old ->
            runCatching {
                localVideoTrack?.removeSink(old)
                old.clearImage()
                old.release()
            }
        }
        localRenderer = renderer
        runCatching {
            renderer.init(egl.eglBaseContext, null)
            renderer.setMirror(true)
            renderer.setZOrderMediaOverlay(true)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            // Keep hardware scaler off so SurfaceView does not call setFixedSize(), avoiding
            // BLASTBufferQueue active_size/buffer mismatches inside Compose AndroidView.
            renderer.setEnableHardwareScaler(false)
            localVideoTrack?.addSink(renderer)
        }.onFailure { t ->
            Log.w(TAG, "Failed initializing local renderer", t)
        }
    }

    fun releaseLocalRenderer(renderer: SurfaceViewRenderer) {
        if (localRenderer === renderer) {
            localRenderer = null
        }
        runCatching {
            localVideoTrack?.removeSink(renderer)
            renderer.clearImage()
            renderer.release()
        }
    }

    fun initRemoteRenderer(renderer: SurfaceViewRenderer) {
        if (isReleased) return
        val egl = eglBase ?: return
        if (remoteRenderer === renderer) return
        remoteRenderer?.let { old ->
            runCatching {
                remoteVideoTrack?.removeSink(old)
                old.clearImage()
                old.release()
            }
        }
        remoteRenderer = renderer
        remoteFirstFrameRendered = false
        runCatching {
            renderer.init(
                egl.eglBaseContext,
                object : RendererCommon.RendererEvents {
                    override fun onFirstFrameRendered() {
                        if (!isReleased) {
                            remoteFirstFrameRendered = true
                            postMain { onRemoteVideoChanged(true) }
                        }
                    }

                    override fun onFrameResolutionChanged(
                        videoWidth: Int,
                        videoHeight: Int,
                        rotation: Int,
                    ) {
                        if (!isReleased && videoWidth > 0 && videoHeight > 0 && !remoteFirstFrameRendered) {
                            remoteFirstFrameRendered = true
                            postMain { onRemoteVideoChanged(true) }
                        }
                    }
                },
            )
            renderer.setMirror(false)
            renderer.setZOrderMediaOverlay(false)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            // Keep hardware scaler off to avoid SurfaceHolder fixed-size race conditions with Compose.
            renderer.setEnableHardwareScaler(false)
            remoteVideoTrack?.addSink(renderer)
        }.onFailure { t ->
            Log.w(TAG, "Failed initializing remote renderer", t)
        }
    }

    fun releaseRemoteRenderer(renderer: SurfaceViewRenderer) {
        if (remoteRenderer === renderer) {
            remoteRenderer = null
            remoteFirstFrameRendered = false
            postMain { onRemoteVideoChanged(false) }
        }
        runCatching {
            remoteVideoTrack?.removeSink(renderer)
            renderer.clearImage()
            renderer.release()
        }
    }

    fun tryRestartIceOnce(): Boolean {
        if (isReleased || hasRetriedIceRestart) return false
        val pc = peerConnection ?: return false
        hasRetriedIceRestart = true
        return runCatching {
            pc.restartIce()
            true
        }.getOrDefault(false)
    }

    suspend fun createOfferSdp(): Result<String> {
        val pc = peerConnection ?: return Result.failure(IllegalStateException("PeerConnection not initialized"))
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (isVideoCall) "true" else "false"))
        }
        val offer = suspendCancellableCoroutine<Result<SessionDescription>> { cont ->
            pc.createOffer(
                object : SimpleSdpObserver() {
                    override fun onCreateSuccess(sdp: SessionDescription?) {
                        if (cont.isActive) {
                            if (sdp != null) cont.resume(Result.success(sdp))
                            else cont.resume(Result.failure(IllegalStateException("Empty offer SDP")))
                        }
                    }

                    override fun onCreateFailure(error: String?) {
                        if (cont.isActive) {
                            cont.resume(Result.failure(IllegalStateException(error ?: "Failed to create call offer")))
                        }
                    }
                },
                constraints,
            )
        }.getOrElse { return Result.failure(it) }

        return setLocalDescription(offer).map { offer.description }
    }

    suspend fun acceptOfferAndCreateAnswer(offerSdp: String): Result<String> {
        val pc = peerConnection ?: return Result.failure(IllegalStateException("PeerConnection not initialized"))
        val setRemoteResult = setRemoteDescription(
            SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        )
        if (setRemoteResult.isFailure) {
            return Result.failure(setRemoteResult.exceptionOrNull() ?: IllegalStateException("Invalid call offer"))
        }

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (isVideoCall) "true" else "false"))
        }
        val answer = suspendCancellableCoroutine<Result<SessionDescription>> { cont ->
            pc.createAnswer(
                object : SimpleSdpObserver() {
                    override fun onCreateSuccess(sdp: SessionDescription?) {
                        if (cont.isActive) {
                            if (sdp != null) cont.resume(Result.success(sdp))
                            else cont.resume(Result.failure(IllegalStateException("Empty answer SDP")))
                        }
                    }

                    override fun onCreateFailure(error: String?) {
                        if (cont.isActive) {
                            cont.resume(Result.failure(IllegalStateException(error ?: "Failed to create call answer")))
                        }
                    }
                },
                constraints,
            )
        }.getOrElse { return Result.failure(it) }

        return setLocalDescription(answer).map { answer.description }
    }

    suspend fun applyRemoteAnswer(answerSdp: String): Result<Unit> {
        if (remoteDescriptionSet) return Result.success(Unit)
        return setRemoteDescription(
            SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
        )
    }

    private suspend fun setLocalDescription(sdp: SessionDescription): Result<Unit> {
        val pc = peerConnection ?: return Result.failure(IllegalStateException("PeerConnection disposed"))
        return suspendCancellableCoroutine { cont ->
            pc.setLocalDescription(
                object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        if (cont.isActive) cont.resume(Result.success(Unit))
                    }

                    override fun onSetFailure(error: String?) {
                        if (cont.isActive) {
                            cont.resume(Result.failure(IllegalStateException(error ?: "Failed setting local SDP")))
                        }
                    }
                },
                sdp,
            )
        }
    }

    private suspend fun setRemoteDescription(sdp: SessionDescription): Result<Unit> {
        val pc = peerConnection ?: return Result.failure(IllegalStateException("PeerConnection disposed"))
        val res = suspendCancellableCoroutine<Result<Unit>> { cont ->
            pc.setRemoteDescription(
                object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        if (cont.isActive) cont.resume(Result.success(Unit))
                    }

                    override fun onSetFailure(error: String?) {
                        if (cont.isActive) {
                            cont.resume(Result.failure(IllegalStateException(error ?: "Failed setting remote SDP")))
                        }
                    }
                },
                sdp,
            )
        }
        if (res.isSuccess) {
            synchronized(pendingRemoteCandidates) {
                remoteDescriptionSet = true
                pendingRemoteCandidates.forEach { pc.addIceCandidate(it) }
                pendingRemoteCandidates.clear()
            }
        }
        return res
    }

    fun addRemoteIceCandidate(candidate: IceCandidate) {
        if (isReleased) return
        val pc = peerConnection ?: return
        synchronized(pendingRemoteCandidates) {
            if (remoteDescriptionSet) {
                pc.addIceCandidate(candidate)
            } else {
                pendingRemoteCandidates.add(candidate)
            }
        }
    }

    fun ensureAudioActive(speakerEnabled: Boolean) {
        if (isReleased) return
        runCatching {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isMicrophoneMute = isMuted
            setSpeakerphone(speakerEnabled)
            audioDeviceModule?.setMicrophoneMute(isMuted)
            audioDeviceModule?.setSpeakerMute(false)
            peerConnection?.setAudioPlayout(true)
            peerConnection?.setAudioRecording(true)
            localAudioTrack?.setEnabled(!isMuted)
            remoteAudioTrack?.let {
                it.setEnabled(true)
                it.setVolume(1.0)
            }
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        localAudioTrack?.setEnabled(!muted)
        audioDeviceModule?.setMicrophoneMute(muted)
        runCatching { audioManager.isMicrophoneMute = muted }
    }

    fun setVideoEnabled(enabled: Boolean) {
        if (enabled && localVideoTrack == null) {
            startCameraCapture()
        }
        localVideoTrack?.setEnabled(enabled)
    }

    fun switchCamera() {
        (videoCapturer as? CameraVideoCapturer)?.switchCamera(null)
    }

    fun setSpeakerphone(enabled: Boolean) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = audioManager.availableCommunicationDevices
                val target = if (enabled) {
                    devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                } else {
                    devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
                        ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET }
                        ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
                        ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                        ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                }
                if (target != null) {
                    val routed = audioManager.setCommunicationDevice(target)
                    if (!routed) {
                        Log.w(TAG, "setCommunicationDevice returned false for ${target.type}")
                    }
                }
            }
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = enabled
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to toggle speakerphone", t)
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        runCatching {
            localRenderer?.let { r ->
                localVideoTrack?.removeSink(r)
                r.clearImage()
                r.release()
            }
            localRenderer = null
        }
        runCatching {
            remoteRenderer?.let { r ->
                remoteVideoTrack?.removeSink(r)
                r.clearImage()
                r.release()
            }
            remoteRenderer = null
        }
        runCatching { videoCapturer?.stopCapture() }
        runCatching { videoCapturer?.dispose() }
        videoCapturer = null
        runCatching { surfaceTextureHelper?.dispose() }
        surfaceTextureHelper = null
        runCatching { localVideoTrack?.dispose() }
        localVideoTrack = null
        runCatching { videoSource?.dispose() }
        videoSource = null
        runCatching { localAudioTrack?.dispose() }
        localAudioTrack = null
        remoteAudioTrack = null
        runCatching { audioSource?.dispose() }
        audioSource = null
        runCatching { peerConnection?.close() }
        runCatching { peerConnection?.dispose() }
        peerConnection = null
        runCatching { factory?.dispose() }
        factory = null
        runCatching { audioDeviceModule?.release() }
        audioDeviceModule = null
        runCatching { eglBase?.release() }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            }
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = previousSpeakerState
            audioManager.isMicrophoneMute = previousMicMute
            audioManager.mode = previousAudioMode
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(audioFocusListener)
            }
        }
    }

    private abstract class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }

    private companion object {
        const val TAG = "WebRtcCallManager"
        private val initLock = Any()
        @Volatile
        private var factoryInitialized = false
    }
}
