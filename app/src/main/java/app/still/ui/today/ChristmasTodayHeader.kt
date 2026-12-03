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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.still.ui.components.DurationHeadline
import app.still.ui.theme.LocalReduceMotion
import app.still.ui.theme.StillSpacing
import kotlin.math.PI
import kotlin.math.cos

private val ChristmasInk = Color(0xFFE9E1CF)
private val LightColors = listOf(Color(0xFFF3C66E), Color(0xFFE8706E), Color(0xFFB9E3C6))
private val Gold = Color(0xFFF3C66E)

/**
 * Evergreen night: one decorated tree stands on snow at the right. Garland lights brighten in a
 * slow wave down the tree; with motion reduced every light stays fully lit.
 */
@Composable
internal fun ChristmasTodayHeader(date: String, duration: String) {
    val animate = !LocalReduceMotion.current && ValueAnimator.areAnimatorsEnabled()
    // Read only inside the Canvas, so the wave invalidates drawing and never recomposes.
    val wave: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "tree lights").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4800, easing = LinearEasing), RepeatMode.Restart),
            label = "light wave",
        )
    } else remember { mutableFloatStateOf(-1f) }

    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1912), Color(0xFF12291D), Color(0xFF1B3A29)))),
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawNight()
            drawTree(wave.value)
        }
        Column(Modifier.padding(StillSpacing.large)) {
            Text("Today · $date", style = MaterialTheme.typography.labelMedium, color = ChristmasInk)
            Spacer(Modifier.height(StillSpacing.medium))
            DurationHeadline(duration, color = Color(0xFFFFF8EC))
            Spacer(Modifier.height(StillSpacing.xSmall))
            Text("Screen time today", style = MaterialTheme.typography.bodyMedium, color = ChristmasInk)
        }
    }
}

private fun DrawScope.drawNight() {
    val unit = 1.dp.toPx()
    listOf(.48f to .16f, .58f to .40f, .66f to .10f, .96f to .30f, .53f to .62f).forEach { (x, y) ->
        drawCircle(Color(0xFFE9E1CF).copy(alpha = .45f), 1.1f * unit, Offset(size.width * x, size.height * y))
    }
    val snow = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, size.height * .95f)
        cubicTo(size.width * .40f, size.height * .93f, size.width * .66f, size.height * .86f, size.width, size.height * .88f)
        lineTo(size.width, size.height)
        close()
    }
    drawPath(snow, Color(0xFFDCE7E0))
}

private fun DrawScope.drawTree(wave: Float) {
    val unit = 1.dp.toPx()
    val height = (size.height * .72f).coerceAtMost(124f * unit)
    val center = size.width * .80f
    val ground = size.height * .90f
    val apex = ground - height
    val tiers = 4
    val tierHeight = height * .36f
    val step = (height * .86f - tierHeight) / (tiers - 1)
    val trunkTop = ground - height * .14f
    drawRect(Color(0xFF4A2E1E), Offset(center - 5f * unit, trunkTop), Size(10f * unit, ground - trunkTop + 2f * unit))
    drawOval(Color(0xFF0B1912).copy(alpha = .18f), Offset(center - height * .34f, ground - 3f * unit), Size(height * .68f, 8f * unit))

    fun tierShape(tier: Int, drop: Float = 0f): Path {
        val top = apex + tier * step + drop
        val bottom = top + tierHeight
        val half = height * (.16f + tier * .075f)
        return Path().apply {
            moveTo(center, top)
            quadraticTo(center + half * .45f, top + tierHeight * .55f, center + half, bottom)
            quadraticTo(center + half * .5f, bottom + 3f * unit, center, bottom - 1f * unit)
            quadraticTo(center - half * .5f, bottom + 3f * unit, center - half, bottom)
            quadraticTo(center - half * .45f, top + tierHeight * .55f, center, top)
            close()
        }
    }
    // Bottom tier first so each upper tier overlaps the one below, casting a soft shadow onto it.
    for (tier in tiers - 1 downTo 0) {
        if (tier < tiers - 1) drawPath(tierShape(tier, 3f * unit), Color(0xFF0B2A19).copy(alpha = .8f))
        val shape = tierShape(tier)
        drawPath(shape, Color(0xFF17472D))
        clipRect(right = center) { drawPath(shape, Color(0xFF22603D)) }
    }
    // Decorations go on last so no tier hides them.
    for (tier in 0 until tiers) {
        val top = apex + tier * step
        val bottom = top + tierHeight
        val half = height * (.16f + tier * .075f)

        // A garland sags across the lower part of every tier below the top one, carrying lights.
        if (tier > 0) {
            val from = Offset(center - half * .70f, bottom - tierHeight * .30f)
            val to = Offset(center + half * .70f, bottom - tierHeight * .40f)
            val sag = Offset(center, bottom - tierHeight * .06f)
            drawPath(Path().apply { moveTo(from.x, from.y); quadraticTo(sag.x, sag.y, to.x, to.y) },
                Gold.copy(alpha = .55f), style = Stroke(1.2f * unit))
            val lights = 2 + tier
            repeat(lights) { index ->
                val t = (index + .5f) / lights
                val u = 1f - t
                val at = from * (u * u) + sag * (2f * u * t) + to * (t * t)
                val order = (tier * 5 + index).toFloat() / 22f
                val lit = if (wave < 0f) 1f
                else .35f + .65f * (.5f + .5f * cos(2f * PI.toFloat() * (wave - order)))
                val color = LightColors[(tier + index) % LightColors.size]
                val glow = 8f * unit
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = .5f * lit), Color.Transparent),
                    center = at, radius = glow), glow, at)
                drawCircle(color.copy(alpha = .5f + .5f * lit), 2.1f * unit, at)
            }
        }
        // Two baubles per tier hang from its branch tips.
        if (tier in 1..3) {
            listOf(-.80f to Color(0xFFC7484B), .80f to Color(0xFFE8B866)).forEachIndexed { index, (dx, color) ->
                val at = Offset(center + half * (if (tier % 2 == 0) -dx else dx), bottom + 2.5f * unit)
                val radius = 3.6f * unit
                drawCircle(color, radius, at)
                drawCircle(Color.White.copy(alpha = .45f), radius * .32f, at + Offset(-radius * .35f, -radius * .35f))
            }
        }
    }

    val top = Offset(center, apex - 2f * unit)
    val halo = 26f * unit
    val pulse = if (wave < 0f) 1f else .8f + .2f * cos(2f * PI.toFloat() * wave)
    drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .38f * pulse), Color.Transparent),
        center = top, radius = halo), halo, top)
    drawPath(star(top, 9f * unit), Gold)
}

private fun star(center: Offset, radius: Float) = Path().apply {
    repeat(8) { k ->
        val angle = PI / 2 + PI / 4 * k
        val r = if (k % 2 == 0) radius else radius * .34f
        val point = Offset(center.x + (r * cos(angle)).toFloat(), center.y - (r * kotlin.math.sin(angle)).toFloat())
        if (k == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
    close()
}
