package com.krisna.stickerwamaker.ui.editor

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.krisna.stickerwamaker.editor.crop.CropTransform
import com.krisna.stickerwamaker.editor.crop.SquareCropper
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SquareCropScreen(
    bitmap: Bitmap,
    initialTransform: CropTransform,
    onCancel: () -> Unit,
    onApply: (viewportSize: Float, transform: CropTransform) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap: ImageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    var viewportSize by remember { mutableFloatStateOf(0f) }
    var transform by remember(initialTransform) { mutableStateOf(initialTransform) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF121212),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Crop 1:1",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { transform = CropTransform() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset"
                        )
                    }
                    Button(
                        onClick = {
                            if (viewportSize > 0f) {
                                val clamped = SquareCropper.clampTransform(
                                    transform = transform,
                                    imageWidth = bitmap.width,
                                    imageHeight = bitmap.height,
                                    viewportSize = viewportSize
                                )
                                onApply(viewportSize, clamped)
                            }
                        },
                        enabled = viewportSize > 0f,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Apply")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1E1E1E),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Drag & pinch to position inside 1:1 frame",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clipToBounds()
                    .background(Color.Black)
                    .border(2.dp, Color.White.copy(alpha = 0.85f))
                    .onSizeChanged { size ->
                        val newViewport = size.width.toFloat()
                        if (newViewport > 0f) {
                            viewportSize = newViewport
                            transform = SquareCropper.clampTransform(
                                transform = transform,
                                imageWidth = bitmap.width,
                                imageHeight = bitmap.height,
                                viewportSize = newViewport
                            )
                        }
                    }
                    .pointerInput(bitmap, viewportSize) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (viewportSize <= 0f) return@detectTransformGestures
                            val updated = transform.copy(
                                scale = transform.scale * zoom,
                                offsetX = transform.offsetX + pan.x,
                                offsetY = transform.offsetY + pan.y
                            )
                            transform = SquareCropper.clampTransform(
                                transform = updated,
                                imageWidth = bitmap.width,
                                imageHeight = bitmap.height,
                                viewportSize = viewportSize
                            )
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 0f) return@Canvas
                    val vSize = size.width
                    val clamped = SquareCropper.clampTransform(
                        transform = transform,
                        imageWidth = bitmap.width,
                        imageHeight = bitmap.height,
                        viewportSize = vSize
                    )
                    val baseScale = SquareCropper.computeBaseScale(
                        imageWidth = bitmap.width,
                        imageHeight = bitmap.height,
                        viewportSize = vSize
                    )
                    val totalScale = baseScale * clamped.scale
                    val drawWidth = (bitmap.width * totalScale).roundToInt()
                    val drawHeight = (bitmap.height * totalScale).roundToInt()
                    val dstLeft = ((vSize - drawWidth) / 2f + clamped.offsetX).roundToInt()
                    val dstTop = ((vSize - drawHeight) / 2f + clamped.offsetY).roundToInt()

                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(dstLeft, dstTop),
                        dstSize = IntSize(drawWidth, drawHeight)
                    )

                    // Rule-of-thirds guide lines
                    val gridColor = Color.White.copy(alpha = 0.35f)
                    val third = vSize / 3f
                    val twoThirds = third * 2f
                    drawLine(gridColor, Offset(third, 0f), Offset(third, vSize), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(twoThirds, 0f), Offset(twoThirds, vSize), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(0f, third), Offset(vSize, third), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(0f, twoThirds), Offset(vSize, twoThirds), strokeWidth = 1.dp.toPx())
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { transform = CropTransform() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Reset", color = Color.White)
                }
                Button(
                    onClick = {
                        if (viewportSize > 0f) {
                            val clamped = SquareCropper.clampTransform(
                                transform = transform,
                                imageWidth = bitmap.width,
                                imageHeight = bitmap.height,
                                viewportSize = viewportSize
                            )
                            onApply(viewportSize, clamped)
                        }
                    },
                    enabled = viewportSize > 0f,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Apply 1:1")
                }
            }
        }
    }
}
