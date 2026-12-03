package app.still.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.still.ui.components.DurationHeadline
import app.still.ui.theme.LocalReduceMotion
import app.still.ui.theme.StillSpacing

private val WinterInk = Color(0xFFD3E4F1)

/** Winter dusk: the sky deepens upward, a low sun sets behind two snow drifts, and snow drifts down. */
@Composable
internal fun WinterTodayHeader(date: String, duration: String) {
    val lifecycleOwner = LocalLifecycleOwner.current
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF17304A), Color(0xFF2C5275), Color(0xFF557EA0))),
            ),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val sun = Offset(size.width * .78f, size.height * .80f)
            val radius = 22.dp.toPx()
            val haze = radius * 3.4f
            drawCircle(
                Brush.radialGradient(
                    0f to Color(0xFFF4DDBF).copy(alpha = .34f),
                    .3f to Color(0xFFF4DDBF).copy(alpha = .16f),
                    1f to Color.Transparent,
                    center = sun, radius = haze,
                ),
                haze, sun,
            )
            drawCircle(Color(0xFFF7E7D2).copy(alpha = .9f), radius, sun)

            val farDrift = Path().apply {
                moveTo(size.width * .30f, size.height)
                cubicTo(size.width * .52f, size.height * .80f,
                    size.width * .74f, size.height * .76f, size.width, size.height * .79f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(farDrift, Color(0xFFB7CCDE))
            val nearDrift = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * .95f)
                cubicTo(size.width * .38f, size.height * .93f,
                    size.width * .70f, size.height * .97f, size.width, size.height * .86f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(nearDrift, Color(0xFFE8F0F6))
        }
        Spacer(
            Modifier.matchParentSize()
                .graphicsLayer()
                .fallingSnow(lifecycleOwner.lifecycle, LocalReduceMotion.current),
        )
        Column(Modifier.padding(StillSpacing.large)) {
            Text("Today · $date", style = MaterialTheme.typography.labelMedium, color = WinterInk)
            Spacer(Modifier.height(StillSpacing.medium))
            DurationHeadline(duration, color = Color.White)
            Spacer(Modifier.height(StillSpacing.xSmall))
            Text("Screen time today", style = MaterialTheme.typography.bodyMedium, color = WinterInk)
        }
    }
}
