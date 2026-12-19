package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MediaHelper
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun CircularAvatarCropDialog(
    uri: Uri,
    onCancel: () -> Unit,
    onCropped: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    var previewBitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(uri) { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var zoom by remember(uri) { mutableFloatStateOf(1f) }
    var normOffsetX by remember(uri) { mutableFloatStateOf(0f) }
    var normOffsetY by remember(uri) { mutableFloatStateOf(0f) }

    LaunchedEffect(uri) {
        isLoading = true
        val decoded = MediaHelper.decodeOrientedPreviewBitmap(context, uri, maxDimPx = 1080)
        previewBitmap = decoded
        isLoading = false
        if (decoded == null) {
            onError("Could not load selected image.")
            onCancel()
        }
    }

    DisposableEffect(previewBitmap) {
        val bmp = previewBitmap
        onDispose {
            if (bmp != null && !bmp.isRecycled) {
                bmp.recycle()
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onCancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Color(0xFF0A0F12),
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { if (!isSaving) onCancel() },
                        enabled = !isSaving,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = Color.White)
                    }
                    Text(
                        text = "Move and zoom",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                        onClick = {
                            zoom = 1f
                            normOffsetX = 0f
                            normOffsetY = 0f
                        },
                        enabled = !isSaving && (zoom > 1.01f || normOffsetX != 0f || normOffsetY != 0f),
                        modifier = Modifier.testTag("avatar_crop_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = "Reset crop",
                            tint = if (zoom > 1.01f || normOffsetX != 0f || normOffsetY != 0f) Color.White else Color.White.copy(alpha = 0.35f),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Interactive circular crop viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = previewBitmap
                    if (isLoading || bmp == null) {
                        CircularProgressIndicator(color = verde.accent)
                    } else {
                        val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                        val density = LocalDensity.current

                        BoxWithConstraints(
                            modifier = Modifier
                                .widthIn(max = 360.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center,
                        ) {
                            val sidePx = with(density) { maxWidth.toPx() }
                            val baseScale = max(sidePx / bmp.width.toFloat(), sidePx / bmp.height.toFloat())
                            val maxOffX = ((bmp.width * baseScale * zoom - sidePx) / 2f).coerceAtLeast(0f)
                            val maxOffY = ((bmp.height * baseScale * zoom - sidePx) / 2f).coerceAtLeast(0f)

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(bmp, sidePx) {
                                        detectTransformGestures { _, pan, gestureZoom, _ ->
                                            val newZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                            val oldMaxX = ((bmp.width * baseScale * zoom - sidePx) / 2f).coerceAtLeast(0f)
                                            val oldMaxY = ((bmp.height * baseScale * zoom - sidePx) / 2f).coerceAtLeast(0f)
                                            val newMaxX = ((bmp.width * baseScale * newZoom - sidePx) / 2f).coerceAtLeast(0f)
                                            val newMaxY = ((bmp.height * baseScale * newZoom - sidePx) / 2f).coerceAtLeast(0f)

                                            val currentOffX = normOffsetX * oldMaxX
                                            val currentOffY = normOffsetY * oldMaxY
                                            val targetOffX = (currentOffX + pan.x).coerceIn(-newMaxX, newMaxX)
                                            val targetOffY = (currentOffY + pan.y).coerceIn(-newMaxY, newMaxY)

                                            zoom = newZoom
                                            normOffsetX = if (newMaxX > 0.5f) (targetOffX / newMaxX).coerceIn(-1f, 1f) else 0f
                                            normOffsetY = if (newMaxY > 0.5f) (targetOffY / newMaxY).coerceIn(-1f, 1f) else 0f
                                        }
                                    }
                                    .testTag("avatar_crop_viewport"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    bitmap = imageBitmap,
                                    contentDescription = "Profile photo crop preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = zoom,
                                            scaleY = zoom,
                                            translationX = normOffsetX * maxOffX,
                                            translationY = normOffsetY * maxOffY,
                                        ),
                                )

                                // Circular cutout mask & crisp border ring
                                val ringColor = verde.accent
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val path = Path().apply {
                                        fillType = PathFillType.EvenOdd
                                        addRect(Rect(0f, 0f, size.width, size.height))
                                        addOval(Rect(0f, 0f, size.width, size.height))
                                    }
                                    drawPath(path = path, color = Color.Black.copy(alpha = 0.62f))
                                    drawCircle(
                                        color = ringColor,
                                        radius = (size.minDimension / 2f) - 1.5.dp.toPx(),
                                        style = Stroke(width = 3.dp.toPx()),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Drag to reposition • Pinch or slide to zoom",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                )

                Spacer(Modifier.height(10.dp))

                // Accessible zoom slider
                Row(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = "Zoom level",
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Slider(
                        value = zoom,
                        onValueChange = { nextZoom ->
                            zoom = nextZoom.coerceIn(1f, 4f)
                        },
                        valueRange = 1f..4f,
                        enabled = !isLoading && !isSaving,
                        colors = SliderDefaults.colors(
                            thumbColor = verde.accent,
                            activeTrackColor = verde.accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("avatar_crop_zoom_slider"),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = String.format("%.1fx", zoom),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Bottom Cancel / Set Photo controls
                Row(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Text("Cancel", color = Color.White)
                    }
                    Button(
                        enabled = !isLoading && !isSaving && previewBitmap != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = verde.accent,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(24.dp),
                        onClick = {
                            scope.launch {
                                isSaving = true
                                val dataUrl = MediaHelper.encodeCroppedAvatarToDataUrl(
                                    context = context,
                                    uri = uri,
                                    zoom = zoom,
                                    normOffsetX = normOffsetX,
                                    normOffsetY = normOffsetY,
                                )
                                isSaving = false
                                if (dataUrl != null) {
                                    onCropped(dataUrl)
                                } else {
                                    onError("Could not process selected profile photo.")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("confirm_avatar_save_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Set Photo", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
