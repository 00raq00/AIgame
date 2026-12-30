package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BlueprintBorder
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TacticalCyan
import kotlin.math.hypot

@Composable
fun VirtualJoystick(
    onVectorChange: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Canvas(
        modifier = modifier
            .size(size)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                val maxRadius = (this.size.width / 2f) * 0.68f
                detectDragGestures(
                    onDragStart = { start ->
                        val center = Offset(this.size.width / 2f, this.size.height / 2f)
                        val delta = start - center
                        val dist = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                        val clamped = if (dist > maxRadius && dist > 0f) {
                            Offset(delta.x / dist * maxRadius, delta.y / dist * maxRadius)
                        } else delta
                        knobOffset = clamped
                        onVectorChange(clamped.x / maxRadius, clamped.y / maxRadius)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val center = Offset(this.size.width / 2f, this.size.height / 2f)
                        val delta = change.position - center
                        val dist = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                        val clamped = if (dist > maxRadius && dist > 0f) {
                            Offset(delta.x / dist * maxRadius, delta.y / dist * maxRadius)
                        } else delta
                        knobOffset = clamped
                        onVectorChange(clamped.x / maxRadius, clamped.y / maxRadius)
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    },
                )
            },
    ) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outerRadius = this.size.minDimension / 2f - 4f
        val knobRadius = outerRadius * 0.34f
        val isActive = knobOffset != Offset.Zero
        val accent = if (isActive) com.example.ui.theme.MgsOliveKhaki else com.example.ui.theme.MgsOliveKhaki.copy(alpha = 0.55f)

        // Minimalist smoked glass tactical thumbstick ring (low opacity when idle)
        drawCircle(
            color = MidnightNavy.copy(alpha = if (isActive) 0.42f else 0.24f),
            radius = outerRadius,
            center = center,
        )
        drawCircle(
            color = if (isActive) com.example.ui.theme.MgsOliveKhaki.copy(alpha = 0.76f) else BlueprintBorder.copy(alpha = 0.48f),
            radius = outerRadius,
            center = center,
            style = Stroke(width = 1.4f),
        )
        drawCircle(
            color = com.example.ui.theme.MgsOliveKhaki.copy(alpha = if (isActive) 0.24f else 0.14f),
            radius = outerRadius * 0.56f,
            center = center,
            style = Stroke(width = 0.8f),
        )

        // Subtle tactical compass ticks
        val tickColor = com.example.ui.theme.MgsOliveKhaki.copy(alpha = if (isActive) 0.56f else 0.30f)
        drawLine(tickColor, Offset(center.x, center.y - outerRadius + 4f), Offset(center.x, center.y - outerRadius + 11f), 1.2f)
        drawLine(tickColor, Offset(center.x, center.y + outerRadius - 4f), Offset(center.x, center.y + outerRadius - 11f), 1.2f)
        drawLine(tickColor, Offset(center.x - outerRadius + 4f, center.y), Offset(center.x - outerRadius + 11f, center.y), 1.2f)
        drawLine(tickColor, Offset(center.x + outerRadius - 4f, center.y), Offset(center.x + outerRadius - 11f, center.y), 1.2f)

        // Sleek vector tether + translucent thumbstick reticle
        val knobCenter = center + knobOffset
        if (isActive) {
            drawLine(accent.copy(alpha = 0.52f), center, knobCenter, strokeWidth = 1.6f)
        }
        drawCircle(
            color = Color(0x880C1216),
            radius = knobRadius,
            center = knobCenter,
        )
        drawCircle(
            color = accent,
            radius = knobRadius,
            center = knobCenter,
            style = Stroke(width = 1.6f),
        )
        drawCircle(
            color = accent.copy(alpha = if (isActive) 0.92f else 0.58f),
            radius = knobRadius * 0.24f,
            center = knobCenter,
        )
    }
}
