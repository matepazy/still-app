package app.still.ui.review

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.still.domain.model.StatisticsApp
import app.still.domain.review.YearReview
import app.still.ui.components.AppIcon
import app.still.ui.components.StillIcons
import app.still.ui.components.compactDuration
import app.still.ui.theme.LocalReduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random
import java.time.format.TextStyle as DateTextStyle

/* ---------- The world ---------- */

/**
 * Still Life's universe: Still's own dark green atmosphere with the lights dimmed further. Fixed to
 * the built-in palette so the review looks the same whichever theme is active.
 */
@Immutable
internal class ScenePalette(
    val canvas: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
) {
    val accents: List<Color> get() = listOf(primary, secondary, tertiary)
}

internal val StillLifePalette: ScenePalette = run {
    val still = app.still.ui.theme.StillDarkColors
    val canvas = Color(0xFF0A0F0C)
    val text = Color(0xFFE9F5EC)
    ScenePalette(
        canvas = canvas,
        surface = Color(0xFF151C17),
        text = text,
        muted = Color(0xFFAAB7AD),
        primary = still.primary,
        secondary = still.secondary,
        tertiary = still.tertiary,
    )
}

@Composable
internal fun rememberScenePalette(): ScenePalette = StillLifePalette

/* ---------- Time ---------- */

/** Elapsed time that means "fully revealed": reduced motion and finished summaries use it. */
private const val Finished = 600_000L
private val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val ChromeHeight = 64.dp

private fun easeOutExpo(t: Float): Float = if (t >= 1f) 1f else 1f - 2f.pow(-10f * t)
private fun easeOutBack(t: Float): Float {
    val overshoot = 1.70158f
    val x = t - 1f
    return 1f + (overshoot + 1f) * x * x * x + overshoot * x * x
}
private fun phase(elapsed: Long, at: Long, duration: Long): Float =
    ((elapsed - at).toFloat() / duration).coerceIn(0f, 1f)

/** Fades, rises or slides into place at [at] ms on the slide's clock, sharpening from an optional blur. */
private fun Modifier.reveal(
    clock: () -> Long,
    at: Long,
    rise: Dp = 20.dp,
    slide: Dp = 0.dp,
    blur: Dp = 0.dp,
    duration: Long = 900L,
): Modifier = graphicsLayer {
    val eased = easeOutExpo(phase(clock(), at, duration))
    alpha = eased
    translationY = (1f - eased) * rise.toPx()
    translationX = (1f - eased) * slide.toPx()
    val radius = (1f - eased) * blur.toPx()
    renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
}

/** One haptic beat when the slide's clock reaches [at]; skipped when revisiting a finished slide. */
@Composable
private fun HapticAt(clock: () -> Long, at: Long, type: HapticFeedbackType = HapticFeedbackType.Confirm) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(at) {
        if (reduceMotion) return@LaunchedEffect
        snapshotFlow { clock() >= at }.first { it }
        if (clock() < at + 300) haptics.performHapticFeedback(type)
    }
}

/* ---------- Slides ---------- */

private class Caption(val title: String, val medium: String)

private class SlideScope(
    val review: YearReview,
    val palette: ScenePalette,
    val clock: () -> Long,
    val ambient: () -> Long,
)

private class SlideSpec(
    /** When the last element has landed and the tap hint appears. */
    val settlesAt: Long,
    val caption: Caption?,
    val backdrop: (@Composable SlideScope.() -> Unit)? = null,
    val content: @Composable SlideScope.() -> Unit,
)

@Composable
fun YearReviewScreen(viewModel: YearReviewViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = rememberScenePalette()
    ImmersiveSystemBars()
    when (val current = state) {
        YearReviewState.Loading -> StoryMessage(palette, "Gathering your year…", null, onClose)
        YearReviewState.Empty -> StoryMessage(
            palette,
            "Nothing to show yet",
            "Still needs a few days of your screen time before it can piece your year together. Come back soon.",
            onClose,
        )
        is YearReviewState.Error -> StoryMessage(palette, "Your year didn't load", current.message, onClose, retry = viewModel::load)
        is YearReviewState.Ready -> YearReviewStory(current.review, palette, onClose)
    }
}

@Composable
private fun YearReviewStory(review: YearReview, palette: ScenePalette, onClose: () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    val slides = remember(review) { buildSlides(review) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var restart by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var ambient by remember { mutableLongStateOf(0L) }
    val elapsed = remember(slides) { mutableStateListOf<Long>().apply { repeat(slides.size) { add(0L) } } }

    LaunchedEffect(index, restart, reduceMotion) { elapsed[index] = if (reduceMotion) Finished else 0L }
    if (!reduceMotion) {
        // One clock for the whole world. Slides never advance on their own; the visitor taps on.
        LaunchedEffect(Unit) {
            var last = withFrameMillis { it }
            while (true) {
                val now = withFrameMillis { it }
                // Real time even at low frame rates; only long gaps (backgrounded app) are clipped.
                val step = (now - last).coerceIn(0L, 250L)
                last = now
                if (!paused) {
                    ambient += step
                    val current = index
                    if (elapsed[current] < Finished) elapsed[current] += step
                }
            }
        }
    }

    fun next() {
        if (index < slides.lastIndex) index += 1
    }
    fun previous() {
        if (index > 0) index -= 1 else restart += 1
    }
    fun replay() {
        index = 0
        restart += 1
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        paused = true
                        tryAwaitRelease()
                        paused = false
                    },
                    onTap = { offset -> if (offset.x < size.width * 0.3f) previous() else next() },
                )
            }
            .pointerInput(Unit) {
                var travel = 0f
                detectHorizontalDragGestures(
                    onDragStart = { travel = 0f },
                    onDragEnd = {
                        val threshold = 72.dp.toPx()
                        if (travel < -threshold) next() else if (travel > threshold) previous()
                    },
                ) { _, delta -> travel += delta }
            }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Next") { next(); true },
                    CustomAccessibilityAction("Previous") { previous(); true },
                    CustomAccessibilityAction("Close") { onClose(); true },
                )
            },
    ) {
        SceneBackground(palette, index, { ambient })
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                if (reduceMotion) fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                else fadeIn(tween(700, delayMillis = 200)) togetherWith fadeOut(tween(450))
            },
            label = "still-life-slide",
        ) { slideIndex ->
            // Works dissolve through the world: the outgoing one blurs and recedes, the next one focuses.
            val focus by transition.animateFloat(
                transitionSpec = { tween(if (reduceMotion) 0 else 900, easing = EaseOutExpo) },
                label = "focus",
            ) { if (it == EnterExitState.Visible) 1f else 0f }
            val forward = slideIndex >= index
            val scope = remember(slideIndex, palette) {
                SlideScope(review, palette, { elapsed[slideIndex] }, { ambient })
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val away = 1f - focus
                        val scale = if (forward) 1f + 0.06f * away else 1f - 0.06f * away
                        scaleX = scale
                        scaleY = scale
                        val radius = away * 24.dp.toPx()
                        renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
                    },
            ) {
                if (slideIndex == slides.lastIndex) SummarySlide(scope, onReplay = ::replay)
                else SlideFrame(slides[slideIndex], scope)
            }
        }
        StoryChrome(
            palette = palette,
            year = review.year,
            count = slides.size,
            index = index,
            progress = { i -> elapsed[i].toFloat() / slides[i].settlesAt },
            onClose = onClose,
        )
        if (index < slides.lastIndex) {
            TapHint(palette, Modifier.align(Alignment.BottomEnd)) {
                if (elapsed[index] < slides[index].settlesAt) 0f
                else easeOutExpo(phase(elapsed[index], slides[index].settlesAt, 800L)) *
                    (0.6f + 0.4f * sin(ambient / 1000f * 2.4f))
            }
        }
    }
}

@Composable
private fun SceneBackground(palette: ScenePalette, index: Int, ambient: () -> Long) {
    val layout = glowLayout(index)
    val motion = tween<Offset>(1800, easing = FastOutSlowInEasing)
    val colorMotion = tween<Color>(1800, easing = FastOutSlowInEasing)
    val first by animateOffsetAsState(layout[0].first, motion, label = "glow-1")
    val second by animateOffsetAsState(layout[1].first, motion, label = "glow-2")
    val third by animateOffsetAsState(layout[2].first, motion, label = "glow-3")
    val firstColor by animateColorAsState(palette.accents[layout[0].second], colorMotion, label = "glow-1-color")
    val secondColor by animateColorAsState(palette.accents[layout[1].second], colorMotion, label = "glow-2-color")
    val thirdColor by animateColorAsState(palette.accents[layout[2].second], colorMotion, label = "glow-3-color")
    val motes = remember {
        val random = Random(2026)
        List(72) { Mote(random.nextFloat(), random.nextFloat(), 0.004f + random.nextFloat() * 0.018f,
            0.6f + random.nextFloat() * 1.6f, 0.12f + random.nextFloat() * 0.3f, random.nextFloat() * 6.28f) }
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(palette.canvas)
        val t = ambient() / 1000f
        fun glow(anchor: Offset, color: Color, scale: Float, seed: Float) {
            val center = Offset(
                (anchor.x + 0.05f * sin(t * 0.19f + seed)) * size.width,
                (anchor.y + 0.04f * cos(t * 0.15f + seed)) * size.height,
            )
            val radius = size.maxDimension * scale
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0f)), center, radius), radius, center)
        }
        glow(first, firstColor, 0.55f, 0f)
        glow(second, secondColor, 0.45f, 2.1f)
        glow(third, thirdColor, 0.5f, 4.2f)
        motes.forEach { mote ->
            val y = ((mote.y - t * mote.speed) % 1f + 1f) % 1f
            val x = mote.x + 0.012f * sin(t * 0.6f + mote.phase)
            val twinkle = 0.65f + 0.35f * sin(t * 1.3f + mote.phase)
            drawCircle(palette.text.copy(alpha = mote.alpha * twinkle), mote.radius.dp.toPx(), Offset(x * size.width, y * size.height))
        }
        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)), center, size.maxDimension * 0.8f))
    }
}

private class Mote(val x: Float, val y: Float, val speed: Float, val radius: Float, val alpha: Float, val phase: Float)

/** Where each work's light falls, as fractions of the screen, and which accent lights it. */
private fun glowLayout(index: Int): List<Pair<Offset, Int>> = when (index % 6) {
    0 -> listOf(Offset(0.15f, 0.2f) to 0, Offset(0.9f, 0.65f) to 2, Offset(0.4f, 1.0f) to 1)
    1 -> listOf(Offset(0.85f, 0.15f) to 1, Offset(0.1f, 0.7f) to 0, Offset(0.7f, 1.05f) to 2)
    2 -> listOf(Offset(0.5f, 1.05f) to 0, Offset(0.05f, 0.3f) to 1, Offset(0.95f, 0.4f) to 2)
    3 -> listOf(Offset(0.2f, 0.45f) to 1, Offset(0.85f, 0.85f) to 0, Offset(0.75f, 0.05f) to 2)
    4 -> listOf(Offset(0.5f, 0.3f) to 0, Offset(0.0f, 0.9f) to 2, Offset(1f, 0.95f) to 1)
    else -> listOf(Offset(0.7f, 0.25f) to 2, Offset(0.15f, 0.6f) to 0, Offset(0.6f, 1f) to 1)
}

@Composable
private fun StoryChrome(
    palette: ScenePalette,
    year: Int,
    count: Int,
    index: Int,
    progress: (Int) -> Float,
    onClose: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 12.dp, end = 4.dp, top = 10.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(count) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.text.copy(alpha = 0.22f))
                        .drawBehind {
                            val fill = when {
                                i < index -> 1f
                                i > index -> 0f
                                else -> easeOutExpo(progress(i).coerceIn(0f, 1f))
                            }
                            drawRect(palette.text, size = Size(size.width * fill, size.height))
                        },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Still Life $year",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = palette.text,
            )
            IconButton(onClick = onClose) {
                Icon(painterResource(StillIcons.Close), contentDescription = "Close Still Life", tint = palette.text)
            }
        }
    }
}

@Composable
private fun TapHint(palette: ScenePalette, modifier: Modifier, visibility: () -> Float) {
    Row(
        modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(end = 20.dp, bottom = 28.dp)
            .graphicsLayer { alpha = visibility() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Tap to continue", style = MaterialTheme.typography.labelLarge, color = palette.muted)
        Icon(painterResource(StillIcons.ChevronRight), contentDescription = null, tint = palette.muted)
    }
}

@Composable
private fun SlideFrame(spec: SlideSpec, scope: SlideScope) {
    Box(Modifier.fillMaxSize()) {
        spec.backdrop?.invoke(scope)
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = ChromeHeight, start = 28.dp, end = 28.dp, bottom = 24.dp),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) { spec.content(scope) }
            }
            spec.caption?.let { caption ->
                Spacer(Modifier.height(16.dp))
                Column(Modifier.padding(end = 140.dp).reveal(scope.clock, 700L, rise = 8.dp)) {
                    Text(caption.title, style = MaterialTheme.typography.labelLarge, color = scope.palette.text)
                    Text(caption.medium, style = MaterialTheme.typography.bodySmall, color = scope.palette.muted)
                }
            }
        }
    }
}

/* ---------- Type ---------- */

@Composable
private fun SlideScope.Hero(
    text: String,
    modifier: Modifier = Modifier,
    max: TextUnit = 96.sp,
    color: Color = palette.text,
    align: TextAlign = TextAlign.Start,
) {
    BasicText(
        text,
        modifier.fillMaxWidth(),
        style = MaterialTheme.typography.displayLarge.copy(
            color = color,
            lineHeight = 1.05.em,
            letterSpacing = (-0.03).em,
            textAlign = align,
            fontFeatureSettings = "tnum",
        ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = max, stepSize = 2.sp),
    )
}

@Composable
private fun SlideScope.Headline(text: String, modifier: Modifier = Modifier, color: Color = palette.text) {
    Text(
        text,
        modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.02).em),
        color = color,
    )
}

@Composable
private fun SlideScope.Body(
    text: String,
    modifier: Modifier = Modifier,
    quiet: Boolean = false,
    small: Boolean = false,
    align: TextAlign = TextAlign.Start,
) {
    Text(
        text,
        modifier,
        style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Medium,
            fontSize = if (small) 16.sp else 20.sp,
            lineHeight = if (small) 23.sp else 28.sp,
            textAlign = align,
        ),
        color = if (quiet) palette.muted else palette.text,
    )
}

@Composable
private fun SlideScope.CountUp(
    target: Long,
    at: Long,
    duration: Long,
    format: (Long) -> String,
    color: Color = palette.text,
    max: TextUnit = 104.sp,
) {
    val progress = phase(clock(), at, duration)
    val eased = 1f - (1f - progress).pow(3)
    Hero(format((target * eased).roundToLong()), Modifier.reveal(clock, at, duration = 500L), max = max, color = color)
}

/* ---------- Formatting ---------- */

private val numbers: NumberFormat get() = NumberFormat.getIntegerInstance()
private val shortDate = DateTimeFormatter.ofPattern("MMM d")
private val longDate = DateTimeFormatter.ofPattern("EEE, MMM d")

private fun hourLabel(hour: Int) = "%02d:00".format(hour)

/** Whole hours once the figure is large enough to read that way; minutes before that. */
private fun bigDuration(minutes: Long): String =
    if (minutes >= 600) "${numbers.format(minutes / 60)} h" else Duration.ofMinutes(minutes).compactDuration()

/* ---------- The works ---------- */

private fun buildSlides(review: YearReview): List<SlideSpec> = buildList {
    add(SlideSpec(3200L, Caption("Still Life, ${review.year}", "Screen, ${review.daysInYear} days, partly estimated")) { IntroSlide() })
    add(SlideSpec(
        6800L,
        if (review.lateArrival) Caption("Portrait of a Late Arrival", "Calendar and good intentions")
        else Caption("Portrait of an Early Friendship", "Calendar, nearly complete"),
    ) { ConfessionSlide() })
    add(SlideSpec(5200L, Caption("Hours, Gathered", "Glass, light and one patient thumb"), backdrop = { Tide() }) { TotalSlide() })
    add(SlideSpec(7200L, Caption("Study in Extrapolation", "Arithmetic on partial evidence")) { MathSlide() })
    if (review.topApps.isNotEmpty()) {
        val lift = topAppsLift(review)
        add(SlideSpec(lift + 1400L, Caption("The Regulars", "Icons, tapped repeatedly")) { TopAppsSlide(lift) })
    }
    review.peakHour?.let { hour ->
        add(SlideSpec(6800L, Caption("Self-Portrait at ${hourLabel(hour)}", "Backlight on face")) { PersonaSlide(hour) })
    }
    if (review.calmestDay != null || review.quickCheckShare != null || review.longestBreakAverage != null) {
        add(SlideSpec(6200L, Caption("The Quiet Between", "Pockets, tables and actual life"), backdrop = { Breathing() }) { CalmSlide() })
    }
    add(SlideSpec(1400L, null) { })
}

@Composable
private fun SlideScope.IntroSlide() {
    Hero("Still Life", Modifier.reveal(clock, 150L, blur = 16.dp, duration = 1300L))
    Hero("${review.year}", Modifier.reveal(clock, 600L), color = palette.primary)
    Spacer(Modifier.height(32.dp))
    DaylineDrift(Modifier.reveal(clock, 800L, rise = 0.dp))
    Spacer(Modifier.height(32.dp))
    Body("Your year in minutes and hours. Some of it seen, some of it… calculated.", Modifier.reveal(clock, 2000L))
}

/** Still's dayline, multiplied: rows of active time drifting past like a year going by. */
@Composable
private fun SlideScope.DaylineDrift(modifier: Modifier = Modifier) {
    val rows = remember {
        List(6) { row ->
            val random = Random(row * 31 + 7)
            List(5) {
                val start = random.nextFloat()
                start to start + 0.03f + random.nextFloat() * 0.11f
            }
        }
    }
    Canvas(modifier.fillMaxWidth().height(156.dp)) {
        val e = clock()
        val t = ambient() / 1000f
        val rowHeight = 12.dp.toPx()
        val gap = (size.height - rowHeight * rows.size) / (rows.size - 1)
        val corner = CornerRadius(rowHeight / 2)
        rows.forEachIndexed { row, segments ->
            val grown = easeOutExpo(phase(e, 800L + row * 140L, 1100L))
            if (grown <= 0f) return@forEachIndexed
            val y = row * (rowHeight + gap)
            val width = size.width * grown
            drawRoundRect(palette.text.copy(alpha = 0.10f), Offset(0f, y), Size(width, rowHeight), corner)
            val drift = t * (0.010f + row * 0.005f) * (if (row % 2 == 0) 1f else -1f)
            val accent = palette.accents[row % 3]
            clipRect(0f, y, width, y + rowHeight) {
                segments.forEach { (start, end) ->
                    for (wrap in -1..1) {
                        val x = ((start + drift) % 1f + wrap) * size.width
                        drawRoundRect(accent, Offset(x, y), Size((end - start) * size.width, rowHeight), corner)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideScope.ConfessionSlide() {
    val met = review.firstTrackedDate.format(shortDate)
    val unseen = review.daysInYear - review.trackedDays
    val estimateAt = 5400L
    Headline("First, a confession.", Modifier.reveal(clock, 150L))
    Spacer(Modifier.height(8.dp))
    Body(
        if (review.lateArrival) "We only met on $met." else "We met on $met. Practically childhood friends.",
        Modifier.reveal(clock, 900L), quiet = true,
    )
    Spacer(Modifier.height(24.dp))
    YearGrid(lightAt = 1700L, estimateAt = estimateAt)
    Spacer(Modifier.height(20.dp))
    Body("Still saw ${numbers.format(review.trackedDays)} of your ${review.daysInYear} days.", Modifier.reveal(clock, 2700L))
    Spacer(Modifier.height(8.dp))
    Body(
        "For the other ${numbers.format(unseen)}, we did what any reasonable app would do:",
        Modifier.reveal(clock, 3900L), quiet = true,
    )
    Hero("Math.", Modifier.reveal(clock, estimateAt, blur = 18.dp, duration = 1100L), max = 80.sp, color = palette.secondary)
    HapticAt(clock, estimateAt)
}

/** The year as one dot per day: what Still saw lights up, the rest fills in as an estimate. */
@Composable
private fun SlideScope.YearGrid(lightAt: Long, estimateAt: Long, modifier: Modifier = Modifier, legend: Boolean = true) {
    val days = review.daysInYear
    val columns = 24
    val rows = (days + columns - 1) / columns
    val levels = remember(review) {
        FloatArray(days) { day -> review.dailyMinutes[LocalDate.ofYearDay(review.year, day + 1)]?.toFloat() ?: -1f }
    }
    val peak = remember(levels) { (levels.maxOrNull() ?: 1f).coerceAtLeast(1f) }
    val order = remember(levels) {
        var seen = 0
        IntArray(days) { if (levels[it] >= 0f) seen++ else 0 }
    }
    val seen = remember(levels) { levels.count { it >= 0f } }
    val lightStep = (1400L / seen.coerceAtLeast(1)).coerceIn(2L, 60L)
    val estimateStep = 1100f / (days - seen).coerceAtLeast(1)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(columns / rows.toFloat())) {
            val e = clock()
            val cell = size.width / columns
            val dot = cell * 0.7f
            val corner = CornerRadius(dot * 0.32f)
            val outline = Stroke(width = 1.25.dp.toPx())
            for (day in 0 until days) {
                val column = day % columns
                val row = day / columns
                val appear = easeOutExpo(phase(e, 100L + (column + row) * 22L, 700L))
                if (appear <= 0f) continue
                val center = Offset(column * cell + cell / 2, row * cell + cell / 2)
                fun box(scale: Float) = Size(dot * scale, dot * scale)
                fun corner(scale: Float) = Offset(center.x - dot * scale / 2, center.y - dot * scale / 2)
                val level = levels[day]
                if (level >= 0f) {
                    val lit = easeOutExpo(phase(e, lightAt + order[day] * lightStep, 600L))
                    drawRoundRect(palette.text.copy(alpha = 0.10f * appear * (1f - lit)), corner(1f), box(1f), corner)
                    if (lit > 0f) {
                        val scale = 0.4f + 0.6f * lit + 0.3f * sin(lit * PI.toFloat())
                        val color = lerp(palette.primary.copy(alpha = 0.5f), palette.primary, level / peak)
                        drawRoundRect(color.copy(alpha = color.alpha * lit), corner(scale), box(scale), corner)
                    }
                } else {
                    val estimated = easeOutExpo(phase(e, estimateAt + (day * estimateStep).toLong(), 500L))
                    drawRoundRect(palette.text.copy(alpha = 0.10f * appear * (1f - estimated)), corner(1f), box(1f), corner)
                    if (estimated > 0f) {
                        val scale = 0.6f + 0.4f * estimated
                        drawRoundRect(palette.secondary.copy(alpha = 0.8f * estimated), corner(scale), box(scale), corner, style = outline)
                    }
                }
            }
        }
        if (legend) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.reveal(clock, estimateAt, rise = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendKey(palette.primary, filled = true, "Seen by Still")
                LegendKey(palette.secondary, filled = false, "Estimated")
            }
        }
    }
}

@Composable
private fun SlideScope.LegendKey(color: Color, filled: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(10.dp)) {
            if (filled) drawRoundRect(color, cornerRadius = CornerRadius(3.dp.toPx()))
            else drawRoundRect(color, cornerRadius = CornerRadius(3.dp.toPx()), style = Stroke(1.25.dp.toPx()))
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.muted)
    }
}

@Composable
private fun SlideScope.TotalSlide() {
    val minutes = review.total.toMinutes()
    val days = minutes / (24.0 * 60)
    val films = minutes / 120
    Body("Since ${review.firstTrackedDate.format(shortDate)}, your screen held your gaze for", Modifier.reveal(clock, 150L))
    Spacer(Modifier.height(8.dp))
    CountUp(minutes, at = 800L, duration = 2600L, format = ::bigDuration, color = palette.primary)
    HapticAt(clock, 3400L)
    Spacer(Modifier.height(16.dp))
    Body(
        if (days >= 1) "That's ${"%.1f".format(days)} full days, or about ${numbers.format(films)} feature films back to back."
        else "That's about ${numbers.format(films.coerceAtLeast(1))} feature films back to back.",
        Modifier.reveal(clock, 3400L),
    )
    Spacer(Modifier.height(12.dp))
    Body("Popcorn not included.", Modifier.reveal(clock, 4600L), quiet = true, small = true)
}

/** The hours pooling up from the bottom of the screen while they count. */
@Composable
private fun SlideScope.Tide() {
    Canvas(Modifier.fillMaxSize()) {
        val level = easeOutExpo(phase(clock(), 800L, 3000L)) * 0.46f
        if (level <= 0f) return@Canvas
        val t = ambient() / 1000f
        fun wave(color: Color, amplitude: Float, speed: Float, offset: Float, lift: Float) {
            val top = size.height * (1f - level - lift)
            val path = Path().apply {
                moveTo(0f, size.height)
                val steps = 48
                for (step in 0..steps) {
                    val x = size.width * step / steps
                    val y = top + amplitude * sin(x / size.width * 2f * PI.toFloat() * 1.3f + t * speed + offset)
                    lineTo(x, y)
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path, color)
        }
        wave(palette.secondary.copy(alpha = 0.10f), 14.dp.toPx(), 0.9f, 1.3f, 0.015f)
        wave(palette.primary.copy(alpha = 0.16f), 10.dp.toPx(), 1.3f, 0f, 0f)
    }
}

@Composable
private fun SlideScope.MathSlide() {
    val percent = (review.wakingShare * 100).roundToLong().coerceAtMost(100)
    val equation = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
    Headline("Now, the math part.", Modifier.reveal(clock, 150L))
    Spacer(Modifier.height(24.dp))
    Text("${review.dailyAverage.compactDuration()} a day", Modifier.reveal(clock, 1000L), style = equation, color = palette.text)
    Text("× ${review.daysInYear} days", Modifier.reveal(clock, 1900L), style = equation, color = palette.text)
    Spacer(Modifier.height(16.dp))
    DayTicks(at = 2400L)
    Spacer(Modifier.height(16.dp))
    Hero(
        "≈ ${numbers.format(review.estimatedYear.toHours())} h",
        Modifier.reveal(clock, 4600L, blur = 16.dp, duration = 1100L),
        color = palette.primary,
    )
    HapticAt(clock, 4600L)
    Spacer(Modifier.height(12.dp))
    Body("Your full ${review.year}, estimated. About $percent% of your waking hours.", Modifier.reveal(clock, 5600L))
    Spacer(Modifier.height(8.dp))
    Body("Estimates are estimates. Your thumbs know the truth.", Modifier.reveal(clock, 6600L), quiet = true, small = true)
}

/** One bar per day of the year, rising in sequence: measured days in primary, estimated in secondary. */
@Composable
private fun SlideScope.DayTicks(at: Long) {
    val seen = remember(review) {
        BooleanArray(review.daysInYear) { review.dailyMinutes.containsKey(LocalDate.ofYearDay(review.year, it + 1)) }
    }
    Canvas(Modifier.fillMaxWidth().height(64.dp)) {
        val e = clock()
        val t = ambient() / 1000f
        val rows = 5
        val perRow = (seen.size + rows - 1) / rows
        val gap = 4.dp.toPx()
        val rowHeight = (size.height - gap * (rows - 1)) / rows
        val pitch = size.width / perRow
        val width = (pitch * 0.55f).coerceAtLeast(1f)
        for (day in seen.indices) {
            val grown = easeOutExpo(phase(e, at + day * 5L, 500L))
            if (grown <= 0f) continue
            val wobble = 0.75f + 0.25f * sin(t * 2.2f + day * 0.37f)
            val height = rowHeight * grown * wobble
            val bottom = (day / perRow) * (rowHeight + gap) + rowHeight
            drawRect(
                if (seen[day]) palette.primary else palette.secondary.copy(alpha = 0.7f),
                Offset((day % perRow) * pitch, bottom - height),
                Size(width, height),
            )
        }
    }
}

private fun topAppsLift(review: YearReview): Long = 900L + (review.topApps.size - 1) * 550L + 900L

@Composable
private fun SlideScope.TopAppsSlide(lift: Long) {
    val winner = review.topApps.first()
    val runners = review.topApps.drop(1)
    Headline("The regulars", Modifier.reveal(clock, 150L))
    Spacer(Modifier.height(12.dp))
    Spotlight(winner, lift)
    HapticAt(clock, lift)
    Spacer(Modifier.height(20.dp))
    runners.forEachIndexed { position, app ->
        val at = 900L + (runners.lastIndex - position) * 550L
        HapticAt(clock, at, HapticFeedbackType.SegmentTick)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).reveal(clock, at, rise = 0.dp, slide = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${position + 2}", Modifier.width(32.dp),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = palette.muted,
            )
            AppIcon(app.packageName, app.label, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                app.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium, color = palette.text,
            )
            Text(
                app.total.compactDuration(),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = palette.muted,
            )
        }
    }
}

/** A silhouette that breathes while the runners-up arrive, then the winner steps into the light. */
@Composable
private fun SlideScope.Spotlight(app: StatisticsApp, lift: Long) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(152.dp)
                .drawBehind {
                    val e = clock()
                    val t = ambient() / 1000f
                    val revealed = easeOutExpo(phase(e, lift, 900L))
                    val base = size.minDimension * 0.30f
                    for (ring in 0 until 3) {
                        val cycle = (t * 0.45f + ring / 3f) % 1f
                        drawCircle(
                            palette.primary.copy(alpha = (1f - cycle) * 0.4f * revealed),
                            radius = base + cycle * size.minDimension * 0.2f,
                            style = Stroke(1.5.dp.toPx()),
                        )
                    }
                    val flash = if (e >= lift) 1f - phase(e, lift, 1400L) else 0f
                    val glowRadius = size.minDimension * 0.6f
                    drawCircle(
                        Brush.radialGradient(
                            listOf(palette.primary.copy(alpha = 0.55f * flash + 0.18f * revealed), Color.Transparent),
                            center, glowRadius,
                        ),
                        glowRadius,
                    )
                    val waiting = (1f - revealed) * easeOutExpo(phase(e, 300L, 700L))
                    if (waiting > 0f) {
                        drawCircle(palette.text.copy(alpha = 0.10f * waiting), radius = base * (1f + 0.05f * sin(t * 3f)))
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "?",
                Modifier.graphicsLayer {
                    alpha = easeOutExpo(phase(clock(), 300L, 700L)) * (1f - easeOutExpo(phase(clock(), lift, 400L)))
                },
                style = MaterialTheme.typography.headlineLarge, color = palette.muted,
            )
            AppIcon(
                app.packageName, app.label, size = 72.dp,
                modifier = Modifier.graphicsLayer {
                    val p = phase(clock(), lift, 900L)
                    val scale = 0.4f + 0.6f * easeOutBack(p)
                    scaleX = scale
                    scaleY = scale
                    alpha = easeOutExpo(p)
                    val radius = (1f - easeOutExpo(p)) * 14.dp.toPx()
                    renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
                },
            )
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Body(
                "And your number one…",
                Modifier.graphicsLayer {
                    alpha = easeOutExpo(phase(clock(), 500L, 700L)) * (1f - easeOutExpo(phase(clock(), lift, 400L)))
                },
                quiet = true, align = TextAlign.Center,
            )
            Hero(app.label, Modifier.reveal(clock, lift + 250L, blur = 10.dp), max = 44.sp, align = TextAlign.Center)
        }
        Body(
            "${app.total.compactDuration()} this year · ${app.dailyAverage.compactDuration()} a day",
            Modifier.fillMaxWidth().reveal(clock, lift + 500L), quiet = true, small = true, align = TextAlign.Center,
        )
    }
}

@Composable
private fun SlideScope.PersonaSlide(hour: Int) {
    val persona = review.persona ?: return
    Body("Your screen glowed brightest at", Modifier.reveal(clock, 150L))
    Spacer(Modifier.height(8.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth(0.86f).widthIn(max = 340.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
            HourDial(hour, Modifier.fillMaxSize())
            Hero(
                hourLabel(hour), Modifier.padding(horizontal = 72.dp).reveal(clock, 2300L, blur = 10.dp),
                max = 60.sp, align = TextAlign.Center,
            )
        }
    }
    HapticAt(clock, 2300L)
    review.busiestWeekday?.let { weekday ->
        Body(
            "and on ${weekday.getDisplayName(DateTextStyle.FULL, Locale.getDefault())}s most of all.",
            Modifier.reveal(clock, 3000L),
        )
    }
    Spacer(Modifier.height(24.dp))
    Body("Which makes you…", Modifier.reveal(clock, 4000L), quiet = true, small = true)
    Text(
        persona.title,
        Modifier.reveal(clock, 5000L, blur = 16.dp, duration = 1100L),
        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.02).em),
        color = palette.tertiary,
    )
    HapticAt(clock, 5000L)
    Spacer(Modifier.height(8.dp))
    Body(persona.line, Modifier.reveal(clock, 6000L), quiet = true)
}

/** A 24-hour clock face: a hand sweeps round, raising a bar for each hour's average use. */
@Composable
private fun SlideScope.HourDial(peak: Int, modifier: Modifier = Modifier) {
    val hourly = review.hourly
    val most = (hourly?.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = palette.muted)
    val labels = remember(measurer, labelStyle) { listOf(0, 6, 12, 18).map { it to measurer.measure("%02d".format(it), labelStyle) } }
    Canvas(modifier) {
        val e = clock()
        val t = ambient() / 1000f
        val sweep = easeOutExpo(phase(e, 500L, 1800L)) * 360f
        val outer = size.minDimension / 2 - 22.dp.toPx()
        val inner = outer * 0.6f
        fun direction(hour: Float): Offset {
            val radians = Math.toRadians(hour * 15.0 - 90.0)
            return Offset(cos(radians).toFloat(), sin(radians).toFloat())
        }
        val faceIn = easeOutExpo(phase(e, 300L, 800L))
        drawCircle(palette.text.copy(alpha = 0.10f * faceIn), radius = inner, style = Stroke(1.dp.toPx()))
        labels.forEach { (hour, layout) ->
            val at = center + direction(hour.toFloat()) * (outer + 12.dp.toPx())
            drawText(layout, topLeft = at - Offset(layout.size.width / 2f, layout.size.height / 2f), alpha = faceIn)
        }
        for (hour in 0 until 24) {
            val angle = hour * 15f
            if (angle > sweep) continue
            val grown = easeOutExpo(((sweep - angle) / 45f).coerceIn(0f, 1f))
            val value = hourly?.get(hour)?.div(most) ?: if (hour == peak) 1f else 0.15f
            val length = (outer - inner) * (0.12f + 0.88f * value) * grown
            val dir = direction(hour.toFloat())
            val isPeak = hour == peak
            drawLine(
                if (isPeak) palette.tertiary else palette.primary.copy(alpha = 0.35f + 0.5f * value),
                center + dir * inner, center + dir * (inner + length),
                strokeWidth = (if (isPeak) 7.dp else 5.dp).toPx(), cap = StrokeCap.Round,
            )
            if (isPeak && e > 2300L) {
                val pulse = 0.5f + 0.5f * sin(t * 2.4f)
                val tip = center + dir * (inner + length)
                val radius = 28.dp.toPx()
                drawCircle(Brush.radialGradient(listOf(palette.tertiary.copy(alpha = 0.5f * pulse), Color.Transparent), tip, radius), radius, tip)
            }
        }
        if (sweep < 360f) {
            val hand = direction(sweep / 15f)
            drawLine(palette.text.copy(alpha = 0.6f), center + hand * inner * 0.2f, center + hand * outer, 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun SlideScope.CalmSlide() {
    Headline("Not every moment was screen time.", Modifier.reveal(clock, 150L))
    Spacer(Modifier.height(20.dp))
    val calmest = review.calmestDay
    val calmestTotal = review.calmestDayTotal
    if (calmest != null && calmestTotal != null) {
        Body("Your calmest day was ${calmest.format(longDate)}: just ${calmestTotal.compactDuration()}.", Modifier.reveal(clock, 1200L))
        Spacer(Modifier.height(20.dp))
    }
    review.quickCheckShare?.let { share ->
        CountUp((share * 100).roundToLong(), at = 2400L, duration = 1600L, format = { "$it%" }, color = palette.secondary, max = 88.sp)
        Body("of check-ins lasted under a minute. Quick peeks, mostly.", Modifier.reveal(clock, 3000L))
        Spacer(Modifier.height(20.dp))
    }
    review.estimatedCheckIns?.let { checkIns ->
        Body(
            "About ${numbers.format(checkIns)} check-ins across ${review.year}. Yes, estimated. We're consistent.",
            Modifier.reveal(clock, 4400L), quiet = true, small = true,
        )
        Spacer(Modifier.height(12.dp))
    }
    review.longestBreakAverage?.let { pause ->
        Body("On a typical day, your longest break lasted ${pause.compactDuration()}.", Modifier.reveal(clock, 5400L), quiet = true, small = true)
    }
}

/** Slow concentric light, breathing on an eight-second cycle. */
@Composable
private fun SlideScope.Breathing() {
    Canvas(Modifier.fillMaxSize()) {
        val appear = easeOutExpo(phase(clock(), 0L, 1600L))
        val t = ambient() / 1000f
        val breath = 0.5f + 0.5f * sin(t * 2f * PI.toFloat() / 8f - PI.toFloat() / 2f)
        val focus = Offset(size.width * 0.5f, size.height * 0.4f)
        for (ring in 0 until 5) {
            drawCircle(
                palette.secondary.copy(alpha = (0.12f - ring * 0.02f) * appear),
                radius = size.minDimension * (0.16f + ring * 0.11f) * (0.9f + 0.14f * breath),
                center = focus,
            )
        }
    }
}

/* ---------- Summary ---------- */

@Composable
private fun SummarySlide(scope: SlideScope, onReplay: () -> Unit) {
    val review = scope.review
    val palette = scope.palette
    val clock = scope.clock
    val context = LocalContext.current
    val coroutines = rememberCoroutineScope()
    val cardLayer = rememberGraphicsLayer()
    var sharing by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = ChromeHeight, start = 24.dp, end = 24.dp, bottom = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SummaryCard(
            SlideScope(review, palette, { Finished }, { 0L }),
            Modifier
                .widthIn(max = 420.dp)
                .drawWithContent {
                    cardLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(cardLayer)
                }
                .reveal(clock, 100L, rise = 40.dp, blur = 10.dp, duration = 1100L),
        )
        Spacer(Modifier.height(24.dp))
        Row(
            Modifier.reveal(clock, 600L, rise = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = {
                    if (sharing) return@Button
                    sharing = true
                    coroutines.launch {
                        runCatching { shareCard(context, cardLayer.toImageBitmap().asAndroidBitmap(), review.year) }
                        sharing = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.canvas),
            ) {
                Icon(painterResource(StillIcons.Export), contentDescription = null, Modifier.padding(end = 8.dp))
                Text("Share")
            }
            TextButton(onClick = onReplay, colors = ButtonDefaults.textButtonColors(contentColor = palette.text)) {
                Text("Watch again")
            }
        }
    }
}

@Composable
private fun SummaryCard(scope: SlideScope, modifier: Modifier = Modifier) {
    val review = scope.review
    val palette = scope.palette
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .padding(20.dp),
    ) {
        scope.YearGrid(lightAt = 0L, estimateAt = 0L, legend = false)
        Spacer(Modifier.height(20.dp))
        Text(
            "Still Life ${review.year}",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.text,
        )
        Spacer(Modifier.height(16.dp))
        Row {
            SummaryStat(palette, "Tracked", bigDuration(review.total.toMinutes()), Modifier.weight(1f))
            SummaryStat(palette, "Full year, est.", "≈ ${numbers.format(review.estimatedYear.toHours())} h", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row {
            SummaryStat(palette, "Top app", review.topApps.firstOrNull()?.label ?: "—", Modifier.weight(1f))
            SummaryStat(palette, "Peak hour", review.peakHour?.let(::hourLabel) ?: "—", Modifier.weight(1f))
        }
        review.persona?.let { persona ->
            Spacer(Modifier.height(12.dp))
            SummaryStat(palette, "You are", persona.title, accent = palette.tertiary)
        }
        Spacer(Modifier.height(16.dp))
        Text("Pieced together from ${review.trackedDays} days in Still", style = MaterialTheme.typography.bodySmall, color = palette.muted)
    }
}

@Composable
private fun SummaryStat(palette: ScenePalette, label: String, value: String, modifier: Modifier = Modifier, accent: Color = palette.text) {
    Column(modifier.padding(end = 12.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.muted)
        Text(
            value, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = accent,
        )
    }
}

private suspend fun shareCard(context: Context, bitmap: android.graphics.Bitmap, year: Int) {
    val file = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "still-life").apply { mkdirs() }
        File(directory, "still-life-$year.png").also { target ->
            target.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Share your Still Life"))
}

/* ---------- States and system chrome ---------- */

@Composable
private fun StoryMessage(
    palette: ScenePalette,
    title: String,
    body: String?,
    onClose: () -> Unit,
    retry: (() -> Unit)? = null,
) {
    Box(Modifier.fillMaxSize()) {
        SceneBackground(palette, 0) { 0L }
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                title, Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.text,
            )
            body?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, style = MaterialTheme.typography.bodyLarge, color = palette.muted)
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    retry?.let { action ->
                        Button(
                            onClick = action,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.canvas),
                        ) { Text("Try again") }
                    }
                    TextButton(onClick = onClose, colors = ButtonDefaults.textButtonColors(contentColor = palette.text)) { Text("Close") }
                }
            }
        }
    }
}

/** Dims the house lights: hides the status bar and keeps system bar icons light on the dark canvas. */
@Composable
private fun ImmersiveSystemBars() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val lightStatus = controller?.isAppearanceLightStatusBars
        val lightNavigation = controller?.isAppearanceLightNavigationBars
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        controller?.hide(WindowInsetsCompat.Type.statusBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.statusBars())
            lightStatus?.let { controller.isAppearanceLightStatusBars = it }
            lightNavigation?.let { controller.isAppearanceLightNavigationBars = it }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
