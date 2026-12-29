package com.rupeeledger.app.kharcha.ui.add

import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.data.ReceiptStore
import com.rupeeledger.app.ui.theme.KharchaColors

/** Loads a stored receipt off the main thread; null while loading or if it can't be read. */
@Composable
private fun rememberReceiptBitmap(stored: String?, maxSide: Int): Pair<Boolean, ImageBitmap?> {
    val context = LocalContext.current
    var state by remember(stored, maxSide) { mutableStateOf<Pair<Boolean, ImageBitmap?>>(true to null) }
    LaunchedEffect(stored, maxSide) {
        // Effects run on the main thread; decoding a photo there would stall the UI.
        val bitmap = withContext(Dispatchers.IO) { ReceiptStore.load(context, stored, maxSide)?.asImageBitmap() }
        state = false to bitmap
    }
    return state
}

/**
 * The square receipt button on the Add/Edit screen: a camera icon when empty, a thumbnail of the
 * photo once attached, a spinner while it's being saved, a broken-image icon if it can't be read.
 */
@Composable
fun ReceiptButton(
    receiptUri: String?,
    importing: Boolean,
    onClick: () -> Unit
) {
    val (loading, thumb) = rememberReceiptBitmap(receiptUri, maxSide = 160)
    val hasReceipt = receiptUri != null
    Surface(
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (hasReceipt) KharchaColors.IncomeSoft else KharchaColors.Surface,
        border = BorderStroke(1.dp, if (hasReceipt) KharchaColors.Income else KharchaColors.Border),
        onClick = onClick
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                importing -> CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = KharchaColors.Primary
                )
                thumb != null -> Image(
                    bitmap = thumb,
                    contentDescription = "View receipt photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))
                )
                hasReceipt && !loading -> Icon(
                    Icons.Rounded.BrokenImage,
                    contentDescription = "Receipt photo can't be opened",
                    tint = KharchaColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                else -> Icon(
                    Icons.Rounded.CameraAlt,
                    contentDescription = "Attach receipt photo",
                    tint = KharchaColors.Ink,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Full-screen receipt viewer (an overlay; place it last so it draws on top) with pinch-to-zoom (double-tap resets), plus Replace and Remove. */
@Composable
fun ReceiptViewer(
    receiptUri: String,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val (loading, image) = rememberReceiptBitmap(receiptUri, maxSide = 2048)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val zoom = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale == 1f) Offset.Zero else offset + panChange
    }

    // Drawn as a full-screen layer in the app's own window, not a Dialog: a dialog window on
    // this phone ran under the navigation bar and hid Replace/Remove. Back closes it.
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KharchaColors.Ink)
            // Swallow taps so they don't reach the Add screen underneath.
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = KharchaColors.Surface)
                }
                Text("Receipt", color = KharchaColors.Surface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    image != null -> Image(
                        bitmap = image,
                        contentDescription = "Receipt photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(onDoubleTap = { scale = 1f; offset = Offset.Zero })
                            }
                            .transformable(zoom)
                            .graphicsLayer(
                                scaleX = scale, scaleY = scale,
                                translationX = offset.x, translationY = offset.y
                            )
                    )
                    loading -> CircularProgressIndicator(color = KharchaColors.Surface)
                    else -> Text(
                        "This photo can't be opened any more.\nTap Replace to attach it again.",
                        color = KharchaColors.Surface,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ViewerAction("Replace", Icons.Rounded.PhotoLibrary, Modifier.weight(1f), onReplace)
                ViewerAction("Remove", Icons.Rounded.DeleteOutline, Modifier.weight(1f), onRemove)
            }
        }
    }
}

@Composable
private fun ViewerAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = KharchaColors.Surface.copy(alpha = 0.12f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = KharchaColors.Surface, modifier = Modifier.size(18.dp))
            Text(
                "  $label",
                color = KharchaColors.Surface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
