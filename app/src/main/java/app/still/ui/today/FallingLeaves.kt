package app.still.ui.today

import android.view.Choreographer
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.sin

/** What drifts down a seasonal Today header. [cycleSeconds] is one full pass of the slowest layer. */
internal enum class Precipitation(val cycleSeconds: Double) { Leaves(14.0), Snow(26.0) }

internal fun Modifier.fallingLeaves(lifecycle: Lifecycle, reduceMotion: Boolean = false): Modifier =
    precipitation(Precipitation.Leaves, lifecycle, reduceMotion)

internal fun Modifier.fallingSnow(lifecycle: Lifecycle, reduceMotion: Boolean = false): Modifier =
    precipitation(Precipitation.Snow, lifecycle, reduceMotion)

private fun Modifier.precipitation(kind: Precipitation, lifecycle: Lifecycle, reduceMotion: Boolean): Modifier =
    then(FallingLeavesElement(kind, lifecycle, reduceMotion))

private data class FallingLeavesElement(val kind: Precipitation, val lifecycle: Lifecycle, val reduceMotion: Boolean) :
    ModifierNodeElement<FallingLeavesNode>() {
    override fun create() = FallingLeavesNode(kind, lifecycle, reduceMotion)
    override fun update(node: FallingLeavesNode) = node.update(kind, lifecycle, reduceMotion)
    override fun InspectorInfo.inspectableProperties() { name = "precipitation" }
}

/** Repaints its own layer without snapshot writes or continuous recomposer frame requests. */
private class FallingLeavesNode(
    private var kind: Precipitation,
    private var lifecycle: Lifecycle,
    private var reduceMotion: Boolean,
) : Modifier.Node(), DrawModifierNode,
    Choreographer.FrameCallback {
    private val choreographer = Choreographer.getInstance()
    private var running = false
    private var lastFrameNanos = 0L
    private var progress = .12
    private val observer = LifecycleEventObserver { _, _ -> updateRunning() }
    private val colors = arrayOf(
        Color(0xFFF7C877).copy(alpha = .38f),
        Color(0xFFE8A15C).copy(alpha = .38f),
        Color(0xFFFFD899).copy(alpha = .38f),
    )
    private val nearSnow = Color.White.copy(alpha = .78f)
    private val farSnow = Color(0xFFDDEBF6).copy(alpha = .42f)
    private val veinColor = Color(0xFFFFE1AA).copy(alpha = .32f)
    private val leaf = Path().apply {
        moveTo(10f, 1f)
        cubicTo(18f, 5f, 21f, 11f, 17f, 17f)
        cubicTo(14f, 22f, 9f, 24f, 5f, 23f)
        cubicTo(3f, 16f, 3f, 10f, 10f, 1f)
        close()
    }

    override fun onAttach() {
        lifecycle.addObserver(observer)
        updateRunning()
    }

    override fun onDetach() {
        stop()
        lifecycle.removeObserver(observer)
    }

    fun update(precipitation: Precipitation, value: Lifecycle, motionReduced: Boolean) {
        if (kind != precipitation) {
            kind = precipitation
            invalidateDraw()
        }
        if (lifecycle === value && reduceMotion == motionReduced) return
        stop()
        if (isAttached) lifecycle.removeObserver(observer)
        lifecycle = value
        reduceMotion = motionReduced
        if (isAttached) {
            lifecycle.addObserver(observer)
            updateRunning()
        }
    }

    private fun updateRunning() {
        if (isAttached && !reduceMotion && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            if (!running) {
                running = true
                lastFrameNanos = 0L
                choreographer.postFrameCallback(this)
            }
        } else stop()
    }

    private fun stop() {
        running = false
        lastFrameNanos = 0L
        choreographer.removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running || !isAttached) return
        // Keep ambient drift independent of the system animator duration scale.
        // Reset the timestamp on pause so resuming never fast-forwards the leaves.
        if (lastFrameNanos != 0L) {
            progress = (progress + (frameTimeNanos - lastFrameNanos) / (kind.cycleSeconds * 1_000_000_000.0)) % 1.0
            invalidateDraw()
        }
        lastFrameNanos = frameTimeNanos
        choreographer.postFrameCallback(this)
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        when (kind) {
            Precipitation.Leaves -> drawLeaves()
            Precipitation.Snow -> drawSnow()
        }
    }

    /**
     * Two depths: small faint far flakes on the full cycle and larger near flakes at exactly twice
     * the speed, so both layers wrap seamlessly when progress does.
     */
    private fun ContentDrawScope.drawSnow() {
        repeat(SNOWFLAKES) { index ->
            val near = index % 3 == 0
            val laps = if (near) 2f else 1f
            val phase = (progress.toFloat() * laps + index * .137f) % 1f
            val sway = (if (near) 9 else 5).dp.toPx()
            val x = size.width * ((index * .381f + .04f) % 1f) + sin(phase * 6.28f * laps + index) * sway
            val y = -6.dp.toPx() + phase * (size.height + 12.dp.toPx())
            drawCircle(
                if (near) nearSnow else farSnow,
                radius = (if (near) 2.2f else 1.3f).dp.toPx(),
                center = Offset(x, y),
            )
        }
    }

    private fun ContentDrawScope.drawLeaves() {
        repeat(6) { index ->
            val phase = (progress.toFloat() + index * .173f) % 1f
            val x = size.width * (.12f + (index * .227f) % .80f) +
                sin(phase * 6.28f + index) * 17.dp.toPx()
            val y = -30.dp.toPx() + phase * (size.height + 60.dp.toPx())
            val leafScale = (if (index % 3 == 0) 1f else .7f) * density
            withTransform({
                translate(x, y)
                rotate(phase * 125f + index * 39f, Offset(10f, 12f))
                scale(leafScale, leafScale, Offset(10f, 12f))
            }) {
                drawPath(leaf, colors[index % colors.size])
                drawLine(veinColor, Offset(10f, 4f), Offset(10f, 21f), strokeWidth = 1f)
            }
        }
    }
}

private const val SNOWFLAKES = 21
