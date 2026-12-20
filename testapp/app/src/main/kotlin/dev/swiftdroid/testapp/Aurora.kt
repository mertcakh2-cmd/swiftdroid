package dev.swiftdroid.testapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

/** Animated colourful backdrop; the glass button samples a blurred, magnified copy of it. */
@Composable
fun AuroraBackground(time: State<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val t = time.value
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0B1020), Color(0xFF1B1446), Color(0xFF0A3D3A))))
        fun blob(cx: Float, cy: Float, r: Float, c: Color) {
            drawCircle(
                brush = Brush.radialGradient(listOf(c.copy(alpha = 0.85f), Color.Transparent), center = Offset(cx, cy), radius = r),
                radius = r,
                center = Offset(cx, cy),
            )
        }
        blob(w * (0.25f + 0.15f * sin(t)), h * (0.30f + 0.08f * cos(t * 1.3f)), w * 0.55f, Color(0xFFFF8A3D))
        blob(w * (0.75f + 0.12f * cos(t * 0.8f)), h * (0.55f + 0.10f * sin(t * 1.1f)), w * 0.60f, Color(0xFF3DDC84))
        blob(w * (0.50f + 0.20f * sin(t * 0.6f)), h * (0.85f + 0.05f * cos(t)), w * 0.50f, Color(0xFF7C4DFF))
    }
}
