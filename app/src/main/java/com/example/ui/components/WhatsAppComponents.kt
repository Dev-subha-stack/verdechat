package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalDensity
import com.example.R
import com.example.data.ChatMessage
import com.example.data.MediaHelper
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.ReadReceiptBlue
import com.google.firebase.Timestamp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

private val avatarPalette = listOf(
    Color(0xFF00A884),
    Color(0xFF00897B),
    Color(0xFF1E88E5),
    Color(0xFF8E24AA),
    Color(0xFFD81B60),
    Color(0xFFF4511E),
    Color(0xFF3949AB),
)

// Bounded in-memory caches so scrolling Chats/Calls/Updates/Viewers never re-decodes bitmaps on the main thread
private val avatarBitmapCache = LruCache<String, ImageBitmap>(64)
private val mediaBitmapCache = LruCache<String, ImageBitmap>(16)

private fun decodeAvatarDataUrl(dataUrl: String): ImageBitmap? {
    val key = "${dataUrl.length}_${dataUrl.hashCode()}"
    avatarBitmapCache.get(key)?.let { return it }
    val bytes = MediaHelper.decodeBase64Bytes(dataUrl) ?: return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (bounds.outWidth / sample > 192 || bounds.outHeight / sample > 192) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap() ?: return null
    avatarBitmapCache.put(key, bmp)
    return bmp
}

private fun decodeCachedMediaDataUrl(dataUrl: String, maxDimPx: Int): ImageBitmap? {
    val key = "${dataUrl.length}_${dataUrl.hashCode()}_$maxDimPx"
    mediaBitmapCache.get(key)?.let { return it }
    val bmp = MediaHelper.decodeSampledBitmapFromDataUrl(dataUrl, maxDimPx)?.asImageBitmap() ?: return null
    mediaBitmapCache.put(key, bmp)
    return bmp
}

@Composable
fun UserAvatar(
    name: String,
    photoUrl: String? = null,
    isGroup: Boolean = false,
    isOnline: Boolean = false,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }
    val bgColor = remember(name) {
        avatarPalette[name.hashCode().absoluteValue % avatarPalette.size]
    }
    val initials = remember(name) {
        name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "?" }
    }

    var imageLoadFailed by remember(photoUrl) { mutableStateOf(false) }
    val decodedBase64: ImageBitmap? = remember(photoUrl) {
        if (photoUrl != null && photoUrl.startsWith("data:")) {
            decodeAvatarDataUrl(photoUrl)
        } else {
            null
        }
    }

    Box(modifier = modifier.size(size)) {
        if (decodedBase64 != null) {
            Image(
                bitmap = decodedBase64,
                contentDescription = "$name profile picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else if (!photoUrl.isNullOrBlank() && !photoUrl.startsWith("data:") && !imageLoadFailed) {
            val imageRequest = remember(photoUrl, sizePx) {
                ImageRequest.Builder(context)
                    .data(photoUrl)
                    .size(sizePx)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = "$name profile picture",
                contentScale = ContentScale.Crop,
                onError = { imageLoadFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(if (isGroup) verde.accent.copy(alpha = 0.2f) else bgColor),
                contentAlignment = Alignment.Center,
            ) {
                if (isGroup) {
                    Icon(
                        imageVector = Icons.Filled.Group,
                        contentDescription = "$name group icon",
                        tint = verde.accent,
                        modifier = Modifier.size(size * 0.55f),
                    )
                } else if (name.isBlank()) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "Default contact icon",
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.55f),
                    )
                } else {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (size.value * 0.36f).sp,
                    )
                }
            }
        }

        if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-1).dp, y = (-1).dp)
                    .size(size * 0.26f)
                    .clip(CircleShape)
                    .background(OnlineGreen)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
    }
}

@Composable
fun MessageStatusTicks(
    isSentByMe: Boolean,
    isReadByPeer: Boolean,
    isDelivered: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (!isSentByMe) return
    val colors = LocalVerdeColors.current
    val icon = if (isDelivered || isReadByPeer) Icons.Filled.DoneAll else Icons.Filled.Check
    val tint = if (isReadByPeer) ReadReceiptBlue else colors.textSecondary
    Icon(
        imageVector = icon,
        contentDescription = if (isReadByPeer) "Read" else "Delivered",
        tint = tint,
        modifier = modifier.size(16.dp),
    )
}

@Composable
fun Base64Image(
    dataUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxDimPx: Int = 1280,
) {
    val bitmap: ImageBitmap? = remember(dataUrl, maxDimPx) {
        if (dataUrl.isNullOrBlank()) null else decodeCachedMediaDataUrl(dataUrl, maxDimPx)
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Media unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun LocalOrBase64Image(
    message: ChatMessage,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxDimPx: Int = 1280,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val localFile = remember(message.id, message.mediaFileName, message.mediaMimeType, message.mediaPurged) {
        MediaHelper.findLocalMediaFile(context, message)
    }
    val bitmap: ImageBitmap? = remember(localFile?.absolutePath, localFile?.lastModified(), message.mediaData, maxDimPx) {
        val fileKey = localFile?.let { "f_${it.absolutePath}_${it.lastModified()}_$maxDimPx" }
        val cachedFile = fileKey?.let { mediaBitmapCache.get(it) }
        val fromDisk = cachedFile ?: localFile?.let { f ->
            MediaHelper.decodeSampledBitmapFromFile(f, maxDimPx)?.asImageBitmap()?.also { bmp ->
                if (fileKey != null) mediaBitmapCache.put(fileKey, bmp)
            }
        }
        fromDisk ?: message.mediaData?.takeIf { it.isNotBlank() }?.let { decodeCachedMediaDataUrl(it, maxDimPx) }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (message.mediaPurged) "Cleared from cloud" else "Media unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ChatWallpaperBackground(
    wallpaperId: String,
    customWallpaperPath: String? = null,
    dimAlpha: Float = 0.12f,
    modifier: Modifier = Modifier,
    isDarkOverride: Boolean? = null,
) {
    val verde = LocalVerdeColors.current
    val effectiveIsDark = isDarkOverride ?: verde.isDark
    val customBitmap: ImageBitmap? = remember(wallpaperId, customWallpaperPath) {
        if (wallpaperId == "custom_photo" && !customWallpaperPath.isNullOrBlank()) {
            val f = File(customWallpaperPath)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
        } else {
            null
        }
    }

    Box(modifier = modifier) {
        when {
            customBitmap != null -> {
                Image(
                    bitmap = customBitmap,
                    contentDescription = "Custom chat wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            wallpaperId.startsWith("pattern:") -> {
                WallpaperPatternCanvas(
                    patternId = wallpaperId,
                    isDark = effectiveIsDark,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            wallpaperId.startsWith("solid:") -> {
                val parsed = WallpaperCatalog.parseHexColor(wallpaperId)
                    ?: if (effectiveIsDark) Color(0xFF0E1D24) else Color(0xFFE7F3EE)
                Box(modifier = Modifier.fillMaxSize().background(parsed))
            }
            wallpaperId.startsWith("color:") -> {
                val parsed = WallpaperCatalog.parseHexColor(wallpaperId)
                    ?: if (effectiveIsDark) Color(0xFF0E1D24) else Color(0xFFE7F3EE)
                Box(modifier = Modifier.fillMaxSize().background(parsed))
                val patternRes = if (effectiveIsDark) R.drawable.img_chat_wallpaper_dark else R.drawable.img_chat_wallpaper
                Image(
                    painter = painterResource(id = patternRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.14f),
                )
            }
            wallpaperId == "mint" -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (effectiveIsDark) listOf(Color(0xFF071E1A), Color(0xFF0C2E27))
                            else listOf(Color(0xFFDFF6EB), Color(0xFFCDEEE0)),
                        ),
                    ),
            )
            wallpaperId == "ocean" -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (effectiveIsDark) listOf(Color(0xFF081726), Color(0xFF0F2740))
                            else listOf(Color(0xFFDEF0FA), Color(0xFFCCE3F6)),
                        ),
                    ),
            )
            wallpaperId == "sunset" -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (effectiveIsDark) listOf(Color(0xFF23131A), Color(0xFF331B16))
                            else listOf(Color(0xFFFFEDE4), Color(0xFFFEDBD0)),
                        ),
                    ),
            )
            wallpaperId == "aurora" -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (effectiveIsDark) listOf(Color(0xFF091B24), Color(0xFF102A2E), Color(0xFF1A1E36))
                            else listOf(Color(0xFFDDF7F3), Color(0xFFE3ECFD)),
                        ),
                    ),
            )
            wallpaperId == "lavender" -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (effectiveIsDark) listOf(Color(0xFF18112B), Color(0xFF24193F))
                            else listOf(Color(0xFFF0E8FF), Color(0xFFE4D8FC)),
                        ),
                    ),
            )
            wallpaperId == "sand" -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (effectiveIsDark) listOf(Color(0xFF1E1913), Color(0xFF2A221A))
                            else listOf(Color(0xFFF6EFE4), Color(0xFFEDE2D1)),
                        ),
                    ),
            )
            wallpaperId == "midnight" -> Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF060B10), Color(0xFF0E161E)))),
            )
            else -> {
                val resId = if (effectiveIsDark) R.drawable.img_chat_wallpaper_dark else R.drawable.img_chat_wallpaper
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        val effectiveScrim = when {
            customBitmap != null -> dimAlpha.coerceIn(0f, 0.78f)
            effectiveIsDark -> (dimAlpha * 0.4f).coerceIn(0f, 0.45f)
            else -> (dimAlpha * 0.25f).coerceIn(0f, 0.3f)
        }
        if (effectiveScrim > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = effectiveScrim)),
            )
        }
    }
}

object TimestampFormatter {
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
    private val fullDateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())

    fun formatMessageTime(ts: Timestamp?): String {
        val date = ts?.toDate() ?: Date()
        return timeFormat.format(date)
    }

    fun formatChatListTime(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return ""
        val cal = Calendar.getInstance()
        val msgCal = Calendar.getInstance().apply { time = date }
        return when {
            cal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR) -> timeFormat.format(date)
            cal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) - 1 == msgCal.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
            else -> dateFormat.format(date)
        }
    }

    fun formatDayHeader(ts: Timestamp?): String {
        val date = ts?.toDate() ?: Date()
        val cal = Calendar.getInstance()
        val msgCal = Calendar.getInstance().apply { time = date }
        return when {
            cal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR) -> "TODAY"
            cal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) - 1 == msgCal.get(Calendar.DAY_OF_YEAR) -> "YESTERDAY"
            else -> fullDateFormat.format(date).uppercase(Locale.getDefault())
        }
    }

    fun formatStatusTime(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "Just now"
        val nowMs = System.currentTimeMillis()
        val diffMs = (nowMs - date.time).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        return when {
            diffMs < 60_000L -> "Just now"
            minutes == 1L -> "1 minute ago"
            minutes < 60L -> "$minutes minutes ago"
            else -> {
                val cal = Calendar.getInstance()
                val msgCal = Calendar.getInstance().apply { time = date }
                val sameDay = cal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                    cal.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR)
                if (sameDay) {
                    timeFormat.format(date).lowercase(Locale.getDefault())
                } else {
                    "Yesterday, ${timeFormat.format(date).lowercase(Locale.getDefault())}"
                }
            }
        }
    }

    private val callDateFormat = SimpleDateFormat("d MMMM", Locale.getDefault())

    fun formatCallTime(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return ""
        val cal = Calendar.getInstance()
        val msgCal = Calendar.getInstance().apply { time = date }
        val timeText = timeFormat.format(date).lowercase(Locale.getDefault())
        return when {
            cal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR) -> "Today, $timeText"
            cal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) - 1 == msgCal.get(Calendar.DAY_OF_YEAR) -> "Yesterday, $timeText"
            else -> "${callDateFormat.format(date)}, $timeText"
        }
    }
}

fun Modifier.pressScale(
    pressedScale: Float = 0.94f,
    interactionSource: MutableInteractionSource? = null,
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun rememberCameraCaptureLauncher(
    onPhotoCaptured: (Uri) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        pendingCaptureUri = null
        if (success && uri != null) {
            onPhotoCaptured(uri)
        }
    }

    val launchCameraIntent: () -> Unit = {
        try {
            val uri = MediaHelper.createCameraPhotoUri(context)
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCaptureUri = null
            onError("No camera app is available on this device.")
        } catch (t: Throwable) {
            pendingCaptureUri = null
            onError(t.localizedMessage ?: "Unable to open camera.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraIntent()
        } else {
            onError("Camera permission is required to take photos.")
        }
    }

    return {
        val hasHardware = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        if (!hasHardware) {
            onError("No camera hardware detected on this device.")
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                launchCameraIntent()
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
}

private class CompactCaptureVideoContract : ActivityResultContract<Uri, Boolean>() {
    override fun createIntent(context: Context, input: Uri): Intent {
        return Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, input)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0)
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, 12)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Boolean {
        return resultCode == Activity.RESULT_OK
    }
}

@Composable
fun rememberVideoCaptureLauncher(
    onVideoCaptured: (Uri) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        CompactCaptureVideoContract()
    ) { success ->
        val uri = pendingVideoUri
        pendingVideoUri = null
        if (success && uri != null) {
            onVideoCaptured(uri)
        }
    }

    val launchVideoIntent: () -> Unit = {
        try {
            val uri = MediaHelper.createCameraVideoUri(context)
            pendingVideoUri = uri
            recordVideoLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingVideoUri = null
            onError("No video recorder app is available on this device.")
        } catch (t: Throwable) {
            pendingVideoUri = null
            onError(t.localizedMessage ?: "Unable to open video camera.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchVideoIntent()
        } else {
            onError("Camera permission is required to record videos.")
        }
    }

    return {
        val hasHardware = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        if (!hasHardware) {
            onError("No camera hardware detected on this device.")
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                launchVideoIntent()
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
}
