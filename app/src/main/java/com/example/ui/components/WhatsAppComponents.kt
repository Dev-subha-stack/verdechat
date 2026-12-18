package com.example.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaHelper
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.ReadReceiptBlue
import com.google.firebase.Timestamp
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

@Composable
fun UserAvatar(
    name: String,
    photoUrl: String? = null,
    isGroup: Boolean = false,
    isOnline: Boolean = false,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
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

    Box(modifier = modifier.size(size)) {
        if (!photoUrl.isNullOrBlank() && !photoUrl.startsWith("data:") && !imageLoadFailed) {
            AsyncImage(
                model = photoUrl,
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
                    .background(if (isGroup) EmeraldPrimary.copy(alpha = 0.2f) else bgColor),
                contentAlignment = Alignment.Center,
            ) {
                if (isGroup) {
                    Icon(
                        imageVector = Icons.Filled.Group,
                        contentDescription = "$name group icon",
                        tint = EmeraldPrimary,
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
) {
    val bitmap: ImageBitmap? = remember(dataUrl) {
        val bytes = MediaHelper.decodeBase64Bytes(dataUrl) ?: return@remember null
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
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
fun ChatWallpaperBackground(
    wallpaperId: String,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    when (wallpaperId) {
        "mint" -> Box(modifier.background(if (verde.isDark) Color(0xFF0A221E) else Color(0xFFE3F5EC)))
        "ocean" -> Box(modifier.background(if (verde.isDark) Color(0xFF0C1B2A) else Color(0xFFE3EEF8)))
        "sand" -> Box(modifier.background(if (verde.isDark) Color(0xFF1F1A14) else Color(0xFFF3ECE0)))
        "midnight" -> Box(modifier.background(Color(0xFF090F14)))
        else -> {
            val resId = if (verde.isDark) R.drawable.img_chat_wallpaper_dark else R.drawable.img_chat_wallpaper
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier,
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
