package app.still.ui.settings

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import app.still.ui.components.StillBottomSheet
import app.still.R
import app.still.data.settings.ThemePreference
import app.still.data.settings.SeasonalThemeAvailability
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import app.still.ui.components.StillIcons
import app.still.ui.theme.StillDarkColors
import app.still.ui.theme.StillLightColors
import app.still.ui.theme.StillSpacing
import app.still.ui.theme.simpleThemeColors

@Composable
fun ThemeSettingsScreen(
    selectedTheme: ThemePreference,
    promotedSimpleTheme: ThemePreference?,
    onThemeChange: (ThemePreference) -> Unit,
    onDrawerThemeChange: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    onCreateTheme: () -> Unit = {},
    onEditTheme: (String) -> Unit = {},
) {
    androidx.compose.material3.Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        ThemeSettingsContent(selectedTheme, promotedSimpleTheme, onThemeChange, onDrawerThemeChange, onCreateTheme = onCreateTheme, onEditTheme = onEditTheme)
    }
}

@Composable
private fun ThemeSettingsContent(
    selectedTheme: ThemePreference,
    promotedSimpleTheme: ThemePreference?,
    onThemeChange: (ThemePreference) -> Unit,
    onDrawerThemeChange: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    onCreateTheme: () -> Unit = {},
    onEditTheme: (String) -> Unit = {},
) {
    val themeContext = LocalContext.current
    val communityRepository = (themeContext.applicationContext as app.still.StillApplication).container.communityThemes
    val communityState by communityRepository.state.collectAsStateWithLifecycle()
    val communityScope = rememberCoroutineScope()
    fun selectBuiltIn(theme: ThemePreference, fromDrawer: Boolean = false) {
        communityScope.launch {
            communityRepository.select(null)
            if (fromDrawer) onDrawerThemeChange(theme) else onThemeChange(theme)
        }
    }
    val supportsWallpaper = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val defaultThemes = listOf(ThemePreference.System, ThemePreference.Light, ThemePreference.Dark, ThemePreference.Wallpaper)
    val simpleThemes = listOf(
        ThemePreference.Black, ThemePreference.White, ThemePreference.LightBlue,
        ThemePreference.Sage, ThemePreference.Sand, ThemePreference.Midnight,
        ThemePreference.Lavender, ThemePreference.Rose, ThemePreference.Peach,
        ThemePreference.Mint, ThemePreference.Amber, ThemePreference.Plum,
    )
    val orderedSimpleThemes = simpleThemes.promotedFirst(promotedSimpleTheme)
    var showAllSimpleThemes by remember { mutableStateOf(false) }
    var infoTheme by remember { mutableStateOf<ThemePreference?>(null) }
    val simpleThemesScrollState = rememberScrollState()
    var scrollToFrontRequest by remember { mutableIntStateOf(0) }
    LaunchedEffect(promotedSimpleTheme, scrollToFrontRequest) {
        simpleThemesScrollState.scrollTo(0)
    }
    val context = LocalContext.current
    val wallpaperColors = if (supportsWallpaper) {
        if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = StillSpacing.large)) {
        Text(
            "Default themes",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = StillSpacing.large),
        )
        Spacer(Modifier.height(StillSpacing.medium))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()
                .padding(horizontal = StillSpacing.large),
            horizontalArrangement = Arrangement.spacedBy(StillSpacing.medium),
        ) {
            defaultThemes.forEach { option ->
                val available = option != ThemePreference.Wallpaper || supportsWallpaper
                ThemeCard(
                    option = option,
                    selected = selectedTheme == option && communityState.activeId == null,
                    enabled = available,
                    wallpaperBackground = wallpaperColors?.primaryContainer ?: MaterialTheme.colorScheme.surfaceContainerHighest,
                    wallpaperInk = wallpaperColors?.onPrimaryContainer ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { selectBuiltIn(option) },
                )
            }
        }
        if (!supportsWallpaper) {
            Text(
                "Wallpaper colors are available on Android 12 and later.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = StillSpacing.large, vertical = StillSpacing.medium),
            )
        }
        Text(
            "Simple colors",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(
                start = StillSpacing.large,
                end = StillSpacing.large,
                top = StillSpacing.xLarge,
                bottom = StillSpacing.medium,
            ),
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(simpleThemesScrollState).selectableGroup()
                .padding(horizontal = StillSpacing.large),
            horizontalArrangement = Arrangement.spacedBy(StillSpacing.medium),
        ) {
            orderedSimpleThemes.take(4).forEach { option ->
                ThemeCard(
                    option = option,
                    selected = selectedTheme == option && communityState.activeId == null,
                    enabled = true,
                    wallpaperBackground = Color.Unspecified,
                    wallpaperInk = Color.Unspecified,
                    onClick = { selectBuiltIn(option) },
                )
            }
            if (simpleThemes.size > 4) {
                ShowAllThemesCard(onClick = { showAllSimpleThemes = true })
            }
        }
        Text(
            "Special themes",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(
                start = StillSpacing.large,
                end = StillSpacing.large,
                top = StillSpacing.xLarge,
                bottom = StillSpacing.medium,
            ),
        )
        val specialThemes = specialThemeOrder(selectedTheme)
        Column(Modifier.fillMaxWidth().padding(horizontal = StillSpacing.large).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(StillSpacing.medium)) {
            specialThemes.forEach { theme ->
                SpecialThemeCard(
                    theme = theme,
                    selected = selectedTheme == theme && communityState.activeId == null,
                    enabled = SeasonalThemeAvailability.selectable(theme),
                    onClick = { selectBuiltIn(theme) },
                    onInfoClick = { infoTheme = theme },
                )
            }
        }
        Spacer(Modifier.height(StillSpacing.xLarge))
        CustomThemesSection(onCustomThemeSelected = { onThemeChange(ThemePreference.System) }, onCreateTheme = onCreateTheme, onEditTheme = onEditTheme)
        Spacer(Modifier.height(StillSpacing.xLarge))
    }

    if (showAllSimpleThemes) {
        SimpleThemesSheet(
            themes = orderedSimpleThemes,
            selectedTheme = selectedTheme,
            onDismiss = { showAllSimpleThemes = false },
            onSelect = { option ->
                selectBuiltIn(option, fromDrawer = true)
                scrollToFrontRequest++
                showAllSimpleThemes = false
            },
        )
    }
    infoTheme?.let { theme ->
        SpecialThemeInfoSheet(theme, onDismiss = { infoTheme = null })
    }
}

private val SpecialThemes = listOf(ThemePreference.NewYear, ThemePreference.Christmas, ThemePreference.Winter, ThemePreference.Halloween, ThemePreference.Fall)

/**
 * Selected first, then everything in season with the most recently opened first (so New Year
 * leads Christmas, which leads Winter), then only the next edition to open.
 */
private fun specialThemeOrder(selected: ThemePreference, date: LocalDate = LocalDate.now()): List<ThemePreference> {
    val (open, closed) = SpecialThemes.partition { SeasonalThemeAvailability.selectable(it, date) }
    val next = closed.filter { it != selected }.minByOrNull { daysUntilOpening(it, date) }
    return (open.sortedBy { daysSinceOpening(it, date) } + closed.filter { it == selected || it == next })
        .sortedWith(compareByDescending<ThemePreference> { it == selected }.thenByDescending { it in open })
}

/** Off season the card previews the next celebration, so its year is the coming one. */
private fun nextNewYearDate(today: LocalDate = LocalDate.now()): LocalDate =
    if (SeasonalThemeAvailability.available(ThemePreference.NewYear, today)) today else LocalDate.of(today.year, 12, 31)

private fun daysSinceOpening(theme: ThemePreference, date: LocalDate): Long {
    val start = SeasonalThemeAvailability.window(theme)?.start ?: return 0
    val thisYear = start.atYear(date.year)
    return ChronoUnit.DAYS.between(if (thisYear.isAfter(date)) start.atYear(date.year - 1) else thisYear, date)
}

private fun daysUntilOpening(theme: ThemePreference, date: LocalDate): Long {
    val start = SeasonalThemeAvailability.window(theme)?.start ?: return 0
    val thisYear = start.atYear(date.year)
    return ChronoUnit.DAYS.between(date, if (thisYear.isBefore(date)) start.atYear(date.year + 1) else thisYear)
}

private data class SpecialThemeInfo(
    val name: String,
    val dates: String,
    val opening: String,
    val badgeContainer: Color,
    val badgeContent: Color,
    val features: List<String>,
)

private fun specialThemeInfo(theme: ThemePreference): SpecialThemeInfo = when (theme) {
    ThemePreference.Halloween -> SpecialThemeInfo(
        name = "Halloween",
        dates = "October 15 – November 15",
        opening = "Coming on Oct 15",
        badgeContainer = Color(0xFF513751),
        badgeContent = Color(0xFFFFE2B8),
        features = listOf(
            "Midnight plum, candlelight orange, and moonlit lavender throughout the app",
            "Moonlit Today scene with a gentle glow",
            "Halloween wordmark, mark, and launcher icon",
            "Moon and bat artwork on Screen time and Dayline widgets",
        ),
    )
    ThemePreference.NewYear -> SpecialThemeInfo(
        name = "New Year",
        dates = "December 28 – January 10",
        opening = "Coming on Dec 28",
        badgeContainer = Color(0xFF1B1F35),
        badgeContent = Color(0xFFF2D18B),
        features = listOf(
            "Midnight blue with sparkler pink and champagne gold throughout the app",
            "Fireworks over ${SeasonalThemeAvailability.celebratedYear(nextNewYearDate())} on Today",
            "New Year wordmark and launcher icon",
            "Firework artwork on Screen time and Dayline widgets",
            "Continues as Winter from January 11 to the end of February",
        ),
    )
    ThemePreference.Christmas -> SpecialThemeInfo(
        name = "Christmas",
        dates = "December 18 – January 3",
        opening = "Coming on Dec 18",
        badgeContainer = Color(0xFF15301F),
        badgeContent = Color(0xFFF3D592),
        features = listOf(
            "Evergreen night, candle gold, and cranberry throughout the app",
            "A decorated tree with softly twinkling lights on Today",
            "Christmas wordmark and launcher icon",
            "Christmas tree artwork on Screen time and Dayline widgets",
            "Continues as Winter from January 4 to the end of February",
        ),
    )
    ThemePreference.Winter -> SpecialThemeInfo(
        name = "Winter",
        dates = "December 1 – end of February",
        opening = "Coming on Dec 1",
        badgeContainer = Color(0xFF1E3A55),
        badgeContent = Color(0xFFE4F0F8),
        features = listOf(
            "Snowlight blues and dusk lilac throughout the app",
            "Slow snowfall over a winter dusk on Today",
            "Winter wordmark and launcher icon",
            "Snowflake artwork on Screen time and Dayline widgets",
        ),
    )
    else -> SpecialThemeInfo(
        name = "Fall",
        dates = "September 1 – November 30",
        opening = "Coming on Sep 1",
        badgeContainer = Color(0xFF693A2A),
        badgeContent = Color(0xFFFFE5C4),
        features = listOf(
            "Warm autumn colors throughout the app",
            "Falling leaves on Today",
            "Fall wordmark and app icon",
            "Autumn sprig on Screen time and Dayline widgets",
        ),
    )
}

private fun List<ThemePreference>.promotedFirst(promotedTheme: ThemePreference?): List<ThemePreference> =
    promotedTheme?.takeIf { it in this }?.let { theme -> listOf(theme) + filterNot { it == theme } } ?: this

@Composable
private fun SpecialThemeCard(theme: ThemePreference, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit, onInfoClick: () -> Unit) {
    val info = specialThemeInfo(theme)
    val shape = RoundedCornerShape(16.dp)
    val inset = if (selected) 2.dp else 3.dp
    val innerRadius = 16.dp - inset
    val innerShape = RoundedCornerShape(innerRadius)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier.fillMaxWidth()
            .border(if (selected) 2.dp else 1.dp, borderColor, shape)
            .padding(inset)
            .clip(innerShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        SpecialThemePreview(
            theme,
            Modifier.fillMaxWidth().height(104.dp),
            shape = RoundedCornerShape(topStart = innerRadius, topEnd = innerRadius),
        )
        Row(
            Modifier.fillMaxWidth().padding(StillSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(info.name,
                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (!enabled) {
                    Text(
                        info.opening,
                        style = MaterialTheme.typography.labelSmall,
                        color = info.badgeContent,
                        modifier = Modifier.padding(top = StillSpacing.xSmall)
                            .background(info.badgeContainer, RoundedCornerShape(8.dp))
                            .padding(horizontal = StillSpacing.small, vertical = StillSpacing.xSmall),
                    )
                } else {
                    Text(info.dates,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(
                onClick = onInfoClick,
                modifier = Modifier.size(48.dp),
            ) {
                Box(
                    Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(StillIcons.Info),
                        contentDescription = "About ${info.name} theme",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (selected) {
                Box(
                    Modifier.padding(start = StillSpacing.medium).size(28.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(StillIcons.Check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecialThemePreview(
    theme: ThemePreference,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
    if (theme == ThemePreference.Halloween) {
        Box(modifier.clip(shape).background(Color(0xFF251A31))) {
            Image(
                painter = painterResource(R.drawable.ic_halloween_jack_o_lantern),
                contentDescription = null,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 2.dp).size(86.dp),
            )
            Image(
                painter = painterResource(R.drawable.ic_widget_halloween_bats),
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFD8BFEA)),
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 99.dp, top = 6.dp).size(38.dp),
            )
            Image(
                painter = painterResource(R.drawable.ic_still_wordmark_halloween),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = StillSpacing.large)
                    .width(100.dp).height(50.dp),
            )
        }
        return
    }
    if (theme == ThemePreference.NewYear) {
        Box(modifier.clip(shape).background(Brush.verticalGradient(listOf(Color(0xFF070A18), Color(0xFF1A1C40))))) {
            Image(
                painter = painterResource(R.drawable.ic_widget_new_year_fireworks),
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFFFA8C5)),
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 152.dp, top = 4.dp).size(58.dp),
            )
            Image(
                painter = painterResource(R.drawable.ic_widget_new_year_fireworks),
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF8FDDF0)),
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 200.dp, top = 40.dp).size(32.dp),
            )
            Box(Modifier.align(Alignment.BottomEnd).padding(end = StillSpacing.large, bottom = StillSpacing.xSmall)) {
                app.still.ui.today.CelebrationYear(SeasonalThemeAvailability.celebratedYear(nextNewYearDate()))
            }
            Image(
                painter = painterResource(R.drawable.ic_still_wordmark_new_year),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = StillSpacing.large)
                    .width(100.dp).height(50.dp),
            )
        }
        return
    }
    if (theme == ThemePreference.Christmas) {
        Box(modifier.clip(shape).background(Color(0xFF12291D))) {
            Canvas(Modifier.matchParentSize()) {
                val snow = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, size.height * .86f)
                    cubicTo(size.width * .35f, size.height * .80f, size.width * .7f, size.height * .92f, size.width, size.height * .80f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(snow, Color(0xFF2A4335))
            }
            Image(
                painter = painterResource(R.drawable.ic_christmas_tree),
                contentDescription = null,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 2.dp).size(96.dp),
            )
            Image(
                painter = painterResource(R.drawable.ic_still_wordmark_christmas),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = StillSpacing.large)
                    .width(100.dp).height(50.dp),
            )
        }
        return
    }
    if (theme == ThemePreference.Winter) {
        Box(modifier.clip(shape).background(Color(0xFFEDF2F7))) {
            Canvas(Modifier.matchParentSize()) {
                val drift = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, size.height * .82f)
                    cubicTo(size.width * .3f, size.height * .7f, size.width * .62f, size.height * .9f, size.width, size.height * .68f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(drift, Color(0xFFDCE6EF))
            }
            Image(
                painter = painterResource(R.drawable.ic_widget_winter_snowflakes),
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF2F5D7C).copy(alpha = .55f)),
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 8.dp).size(84.dp),
            )
            Image(
                painter = painterResource(R.drawable.ic_still_wordmark_winter),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = StillSpacing.large)
                    .width(100.dp).height(50.dp),
            )
        }
        return
    }
    Box(modifier.clip(shape).background(Color(0xFFFCF2E5))) {
        Image(
            painter = painterResource(R.drawable.ic_widget_fall_leaves),
            contentDescription = null,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF98471F)),
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 4.dp)
                .size(92.dp),
        )
        Image(
            painter = painterResource(R.drawable.ic_still_wordmark_fall),
            contentDescription = null,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = StillSpacing.large)
                .width(100.dp).height(50.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpecialThemeInfoSheet(theme: ThemePreference, onDismiss: () -> Unit) {
    val info = specialThemeInfo(theme)
    val features = info.features
    StillBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = StillSpacing.large)
                .padding(bottom = StillSpacing.xLarge),
        ) {
            SpecialThemePreview(theme, Modifier.fillMaxWidth().height(112.dp))
            Spacer(Modifier.height(StillSpacing.large))
            Column(verticalArrangement = Arrangement.spacedBy(StillSpacing.xSmall)) {
                Text(info.name,
                    style = MaterialTheme.typography.headlineSmall)
                Text(if (SeasonalThemeAvailability.selectable(theme)) "Available ${info.dates}" else info.opening,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(StillSpacing.xLarge))
            Text("Includes", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(StillSpacing.medium))
            Column(verticalArrangement = Arrangement.spacedBy(StillSpacing.medium)) {
                features.forEach { feature ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier.padding(top = StillSpacing.small).size(6.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                        )
                        Spacer(Modifier.width(StillSpacing.medium))
                        Text(feature, style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowAllThemesCard(onClick: () -> Unit) {
    Column(Modifier.width(104.dp).heightIn(min = 178.dp).clickable(role = Role.Button, onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().height(138.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(4.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(StillSpacing.small)) {
                repeat(2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(StillSpacing.small)) {
                        repeat(2) {
                            Box(
                                Modifier.size(18.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = .7f), RoundedCornerShape(5.dp)),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(StillSpacing.small))
        Text("Show all", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleThemesSheet(
    themes: List<ThemePreference>,
    selectedTheme: ThemePreference,
    onDismiss: () -> Unit,
    onSelect: (ThemePreference) -> Unit,
) {
    val contentScrollConnection = remember {
        object : NestedScrollConnection {
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                Velocity(0f, available.y.coerceAtMost(0f))
        }
    }
    StillBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            // Absorb leftover upward flings, but let downward gestures dismiss the sheet.
            Modifier.fillMaxWidth().nestedScroll(contentScrollConnection)
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(horizontal = StillSpacing.large)
                .padding(bottom = StillSpacing.xLarge),
        ) {
            Text("Simple colors", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(StillSpacing.large))
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns = (maxWidth / (104.dp * fontScale + StillSpacing.small)).toInt().coerceIn(1, 3)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(StillSpacing.medium)) {
                    themes.chunked(columns).forEach { rowThemes ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(StillSpacing.small)) {
                            rowThemes.forEach { option ->
                                ThemeCard(
                                    option = option,
                                    selected = selectedTheme == option,
                                    enabled = true,
                                    wallpaperBackground = Color.Unspecified,
                                    wallpaperInk = Color.Unspecified,
                                    onClick = { onSelect(option) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(columns - rowThemes.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    option: ThemePreference,
    selected: Boolean,
    enabled: Boolean,
    wallpaperBackground: Color,
    wallpaperInk: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(104.dp),
) {
    val label = when (option) {
        ThemePreference.System -> "Use system"
        ThemePreference.Light -> "Light"
        ThemePreference.Dark -> "Dark"
        ThemePreference.Wallpaper -> "Wallpaper"
        ThemePreference.Black -> "Black"
        ThemePreference.White -> "White"
        ThemePreference.LightBlue -> "Light Blue"
        ThemePreference.Sage -> "Sage"
        ThemePreference.Sand -> "Sand"
        ThemePreference.Midnight -> "Midnight"
        ThemePreference.Lavender -> "Lavender"
        ThemePreference.Rose -> "Rose"
        ThemePreference.Peach -> "Peach"
        ThemePreference.Mint -> "Mint"
        ThemePreference.Amber -> "Amber"
        ThemePreference.Plum -> "Plum"
        ThemePreference.Fall -> "Fall"
        ThemePreference.Halloween -> "Halloween"
        ThemePreference.Winter -> "Winter"
        ThemePreference.Christmas -> "Christmas"
        ThemePreference.NewYear -> "New Year"
    }
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val textColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier.heightIn(min = 178.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().height(138.dp)) {
            ThemePreview(
                option = option,
                wallpaperBackground = wallpaperBackground,
                wallpaperInk = wallpaperInk,
                modifier = Modifier.fillMaxSize()
                    .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(16.dp))
                    .padding(4.dp),
            )
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(28.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(StillIcons.Check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(StillSpacing.small))
        Text(label, style = MaterialTheme.typography.labelLarge, color = textColor)
    }
}

@Composable
private fun ThemePreview(
    option: ThemePreference,
    wallpaperBackground: Color,
    wallpaperInk: Color,
    modifier: Modifier = Modifier,
) {
    val light = StillLightColors
    val dark = StillDarkColors
    val simple = simpleThemeColors(option)
    val background = when (option) {
        ThemePreference.System, ThemePreference.Light -> light.surface
        ThemePreference.Dark -> dark.surface
        ThemePreference.Wallpaper -> wallpaperBackground
        ThemePreference.Black, ThemePreference.White -> simple!!.surface
        ThemePreference.LightBlue, ThemePreference.Sage, ThemePreference.Sand,
        ThemePreference.Midnight, ThemePreference.Lavender, ThemePreference.Rose, ThemePreference.Peach,
        ThemePreference.Mint, ThemePreference.Amber, ThemePreference.Plum,
        ThemePreference.Fall, ThemePreference.Halloween, ThemePreference.Winter, ThemePreference.Christmas, ThemePreference.NewYear -> simple!!.primaryContainer
    }
    val ink = when (option) {
        ThemePreference.System, ThemePreference.Light -> light.onSurface
        ThemePreference.Dark -> dark.onSurface
        ThemePreference.Wallpaper -> wallpaperInk
        ThemePreference.Black, ThemePreference.White -> simple!!.onSurface
        ThemePreference.LightBlue, ThemePreference.Sage, ThemePreference.Sand,
        ThemePreference.Midnight, ThemePreference.Lavender, ThemePreference.Rose, ThemePreference.Peach,
        ThemePreference.Mint, ThemePreference.Amber, ThemePreference.Plum,
        ThemePreference.Fall, ThemePreference.Halloween, ThemePreference.Winter, ThemePreference.Christmas, ThemePreference.NewYear -> simple!!.onPrimaryContainer
    }
    Canvas(modifier) {
        val corner = CornerRadius(12.dp.toPx())
        drawRoundRect(background, cornerRadius = corner)
        if (option == ThemePreference.Fall) {
            val leaf = Path().apply {
                moveTo(size.width * .76f, size.height * .12f)
                cubicTo(size.width * .97f, size.height * .24f, size.width * .94f, size.height * .48f, size.width * .72f, size.height * .59f)
                cubicTo(size.width * .57f, size.height * .4f, size.width * .61f, size.height * .23f, size.width * .76f, size.height * .12f)
                close()
            }
            drawPath(leaf, Color(0xFFB76532).copy(alpha = .42f))
        }
        if (option == ThemePreference.System) {
            val triangle = Path().apply {
                moveTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            clipPath(triangle) { drawRoundRect(dark.surface, cornerRadius = corner) }
        }
        val padding = size.width * .16f
        val barHeight = 5.dp.toPx()
        val barWidth = size.width - padding * 2
        val rows = listOf(.23f to .66f, .38f to .9f, .53f to .54f, .68f to .78f)
        rows.forEach { (y, fraction) ->
            val top = size.height * y
            val bar = Size(barWidth * fraction, barHeight)
            drawRoundRect(ink.copy(alpha = .72f), Offset(padding, top), bar, CornerRadius(barHeight / 2))
            if (option == ThemePreference.System) {
                val triangle = Path().apply {
                    moveTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                clipPath(triangle) {
                    drawRoundRect(dark.onSurface.copy(alpha = .72f), Offset(padding, top), bar, CornerRadius(barHeight / 2))
                }
            }
        }
    }
}
