package app.still.ui.today

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.still.data.settings.SeasonalThemeAvailability
import app.still.ui.components.DurationHeadline
import app.still.ui.theme.LocalReduceMotion
import app.still.ui.theme.StillSpacing
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val NewYearInk = Color(0xFFD9D6EA)
private val Champagne = Color(0xFFF2D18B)

/** One firework: where it blooms (as fractions of the header), how big, its colour and its place in the loop. */
private data class Firework(val x: Float, val y: Float, val radiusDp: Float, val color: Color, val delay: Float, val sparks: Int)

private val Fireworks = listOf(
    Firework(.80f, .25f, 50f, Color(0xFFFFA8C5), 0f, 18),
    Firework(.60f, .20f, 30f, Color(0xFF8FDDF0), .34f, 14),
    Firework(.95f, .48f, 36f, Champagne, .63f, 16),
)

/**
 * Midnight over the new year: the celebrated year stands in champagne beside the headline while
 * fireworks rise and bloom above it in turn. With motion reduced they hold in full bloom.
 */
@Composable
internal fun NewYearTodayHeader(date: String, duration: String, day: LocalDate) {
    val animate = !LocalReduceMotion.current && ValueAnimator.areAnimatorsEnabled()
    // Read only inside the Canvas, so the show invalidates drawing and never recomposes.
    val clock: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "fireworks").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
            label = "fireworks clock",
        )
    } else remember { mutableFloatStateOf(-1f) }

    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF070A18), Color(0xFF12163A), Color(0xFF261D48)))),
    ) {
        Canvas(Modifier.matchParentSize()) {
            listOf(.10f to .82f, .34f to .12f, .48f to .30f, .70f to .58f, .97f to .12f).forEach { (x, y) ->
                drawCircle(NewYearInk.copy(alpha = .35f), 1.dp.toPx(), Offset(size.width * x, size.height * y))
            }
            Fireworks.forEach { drawFirework(it, clock.value) }
        }
        Column(Modifier.padding(StillSpacing.large)) {
            Text("Today · $date", style = MaterialTheme.typography.labelMedium, color = NewYearInk)
            Spacer(Modifier.height(StillSpacing.medium))
            DurationHeadline(duration, color = Color(0xFFFFF8FB))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text("Screen time today", style = MaterialTheme.typography.bodyMedium, color = NewYearInk,
                    modifier = Modifier.weight(1f).padding(bottom = 6.dp))
                CelebrationYear(SeasonalThemeAvailability.celebratedYear(day), clock)
            }
        }
    }
}

private fun DrawScope.drawFirework(firework: Firework, clock: Float) {
    val unit = 1.dp.toPx()
    val center = Offset(size.width * firework.x, size.height * firework.y)
    val radius = firework.radiusDp * unit
    val phase = if (clock < 0f) .5f else (clock + firework.delay) % 1f
    val rise = .16f
    val bloom = .62f
    if (phase < rise) {
        // Launch: a short fading trail climbs from below the header to the bloom point.
        val t = 1f - (1f - phase / rise).pow(2)
        val head = Offset(center.x, size.height + 8f * unit + (center.y - size.height - 8f * unit) * t)
        drawLine(Brush.verticalGradient(listOf(firework.color.copy(alpha = .8f), Color.Transparent),
            startY = head.y, endY = head.y + 18f * unit), head, head + Offset(0f, 18f * unit), 1.6f * unit)
        drawCircle(firework.color, 1.8f * unit, head)
        return
    }
    val q = (phase - rise) / bloom
    if (q >= 1f) return
    val reach = radius * (1f - (1f - q).pow(3))
    val alpha = if (clock < 0f) .95f else (1f - q * q).pow(1.6f)
    val fall = 10f * unit * q * q
    if (q < .14f) {
        val flash = 16f * unit
        drawCircle(Brush.radialGradient(listOf(firework.color.copy(alpha = .55f * (1f - q / .14f)), Color.Transparent),
            center = center, radius = flash), flash, center)
    }
    repeat(firework.sparks) { k ->
        val angle = 2f * PI.toFloat() * k / firework.sparks
        val direction = Offset(cos(angle), sin(angle))
        val tip = center + direction * reach + Offset(0f, fall)
        val tail = center + direction * (reach * .72f) + Offset(0f, fall * .7f)
        drawLine(firework.color.copy(alpha = .85f * alpha), tail, tip, 2f * unit)
        drawCircle(firework.color.copy(alpha = alpha), 2.1f * unit, tip)
        if (k % 2 == 0) drawCircle(Champagne.copy(alpha = .7f * alpha), 1f * unit, center + direction * (reach * .5f) + Offset(0f, fall * .5f))
    }
}

/** Confetti around the year: x, y as fractions of the numerals' box, rotation, colour, ribbon or dot. */
private data class Confetto(val x: Float, val y: Float, val turn: Float, val color: Color, val ribbon: Boolean)

private val ConfettiPieces = listOf(
    Confetto(-.22f, .05f, 25f, Color(0xFFFFA8C5), true),
    Confetto(-.12f, .70f, -40f, Color(0xFF8FDDF0), true),
    Confetto(-.34f, .45f, 0f, Champagne, false),
    Confetto(.08f, -.32f, 60f, Color(0xFF8FDDF0), true),
    Confetto(.36f, -.40f, -15f, Champagne, true),
    Confetto(.62f, -.30f, 0f, Color(0xFFFFA8C5), false),
    Confetto(.78f, -.48f, 35f, Color(0xFFFFA8C5), true),
    Confetto(1.06f, -.12f, -55f, Champagne, true),
    Confetto(-.40f, -.10f, 0f, Color(0xFF8FDDF0), false),
    Confetto(-.05f, -.18f, 0f, Champagne, false),
)

/** Sparkles that twinkle at the numerals' corners: x, y as fractions of the box, size in dp. */
private val Sparkles = listOf(
    Triple(-.05f, .12f, 8f), Triple(1.0f, .02f, 10f), Triple(.50f, -.10f, 6f),
    Triple(.92f, .96f, 7f), Triple(.22f, .98f, 5f),
)

/**
 * The celebrated year as poster lettering: heavy gold-foil numerals with an embossed shadow,
 * a glint sweeping across the foil once per show, twinkling sparkles and scattered confetti.
 */
@Composable
internal fun CelebrationYear(year: Int, clock: State<Float> = remember { mutableFloatStateOf(-1f) }) {
    val unit = with(androidx.compose.ui.platform.LocalDensity.current) { 1.dp.toPx() }
    Box(
        Modifier.drawWithContent {
            ConfettiPieces.forEach { piece ->
                val at = Offset(size.width * piece.x, size.height * piece.y)
                if (piece.ribbon) {
                    rotate(piece.turn, at) {
                        drawRect(piece.color.copy(alpha = .9f), at - Offset(1.6f * unit, 4f * unit),
                            androidx.compose.ui.geometry.Size(3.2f * unit, 8f * unit))
                    }
                } else drawCircle(piece.color.copy(alpha = .9f), 2.2f * unit, at)
            }
            drawContent()
            val time = clock.value
            Sparkles.forEachIndexed { index, (x, y, sizeDp) ->
                val twinkle = if (time < 0f) 1f else .35f + .65f * (.5f + .5f * sin(2f * PI.toFloat() * (time * 3f + index * .37f)))
                drawSparkle(Offset(size.width * x, size.height * y), sizeDp * unit * twinkle,
                    if (index % 2 == 0) Color(0xFFFFF4CF) else Champagne)
            }
        },
    ) {
        Text(
            year.toString(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 54.sp,
                lineHeight = 56.sp,
                letterSpacing = (-1.5).sp,
                fontWeight = FontWeight.Black,
                brush = Brush.verticalGradient(
                    0f to Color(0xFFFFF4CF),
                    .42f to Color(0xFFF2CF82),
                    .58f to Color(0xFFD29A3E),
                    1f to Color(0xFFF6D893),
                ),
                shadow = androidx.compose.ui.graphics.Shadow(Color(0xFF6B420E), Offset(0f, 2.5f * unit), .6f * unit),
            ),
            modifier = Modifier
                .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val time = clock.value
                    // The glint crosses during the first fifth of each show and is confined to the foil.
                    if (time in 0f..0.2f) {
                        val x = -size.width * .4f + (time / .2f) * size.width * 1.8f
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = .75f), Color.Transparent),
                                start = Offset(x - 18f * unit, 0f), end = Offset(x + 18f * unit, size.height),
                            ),
                            blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop,
                        )
                    }
                },
        )
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val path = androidx.compose.ui.graphics.Path()
    repeat(8) { k ->
        val angle = PI / 2 + PI / 4 * k
        val r = if (k % 2 == 0) radius else radius * .22f
        val point = Offset(center.x + (r * kotlin.math.cos(angle)).toFloat(), center.y - (r * kotlin.math.sin(angle)).toFloat())
        if (k == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = .45f), Color.Transparent), center = center, radius = radius * 1.4f),
        radius * 1.4f, center)
    drawPath(path, color)
}

