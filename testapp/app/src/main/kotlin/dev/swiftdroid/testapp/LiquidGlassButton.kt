package dev.swiftdroid.testapp

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Liquid-Glass-style button.
 *  - Refraction: a blurred, slightly magnified copy of the backdrop is drawn inside the button.
 *  - Specular light: a highlight follows your finger.
 *  - Jelly motion: press depth + wobble come from the Swift spring (SwiftGlass.tick).
 */
@Composable
fun LiquidGlassButton(
    label: String,
    rootSize: IntSize,
    modifier: Modifier = Modifier,
    background: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val shape = RoundedCornerShape(40.dp)
    var pos by remember { mutableStateOf(Offset.Zero) }
    var btn by remember { mutableStateOf(IntSize.Zero) }
    var touch by remember { mutableStateOf(Offset(0.5f, 0.25f)) }
    var depth by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            depth = SwiftGlass.tick((now - last) / 1_000_000_000f)   // <- Swift
            speed = SwiftGlass.velocity()                              // <- Swift
            last = now
        }
    }

    val scale = 1f - 0.07f * depth
    val magnify = 1.05f + 0.10f * depth + 0.01f * abs(speed)
    val press = depth.coerceIn(0f, 1f)
    val rootDp = with(density) { DpSize(rootSize.width.toDp(), rootSize.height.toDp()) }
    val origin = if (rootSize.width > 0 && rootSize.height > 0) {
        TransformOrigin(
            (pos.x + btn.width / 2f) / rootSize.width,
            (pos.y + btn.height / 2f) / rootSize.height,
        )
    } else TransformOrigin.Center

    Box(
        modifier
            .onGloballyPositioned { pos = it.positionInRoot(); btn = it.size }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .border(
                1.5.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.45f))),
                shape,
            )
            .clip(shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    touch = Offset(down.position.x / w, down.position.y / h)
                    SwiftGlass.press(1f)
                    var inside = true
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.first()
                        touch = Offset((c.position.x / w).coerceIn(0f, 1f), (c.position.y / h).coerceIn(0f, 1f))
                        inside = c.position.x in 0f..w && c.position.y in 0f..h
                        if (!c.pressed) break
                    }
                    SwiftGlass.press(0f)
                    if (inside) onClick()
                }
            },
    ) {
        // 1) refracted + blurred backdrop
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier
                    .requiredSize(rootDp)
                    .offset { IntOffset(-pos.x.roundToInt(), -pos.y.roundToInt()) }
                    .graphicsLayer { scaleX = magnify; scaleY = magnify; transformOrigin = origin }
                    .blur((6f + 8f * press).dp),
            ) { background() }
        }
        // 2) glass tint + moving specular highlight
        Box(
            Modifier.matchParentSize().drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.14f)),
                    ),
                )
                val c = Offset(touch.x * size.width, touch.y * size.height)
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.30f + 0.25f * press), Color.Transparent),
                        center = c,
                        radius = size.width * 0.55f,
                    ),
                )
            },
        )
        // 3) label
        Text(
            label,
            Modifier.padding(horizontal = 44.dp, vertical = 22.dp),
            color = Color.White,
            style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}
