package app.still.data.settings

import app.still.BuildConfig
import java.time.LocalDate
import java.time.MonthDay

/** An inclusive yearly window. A start after its end wraps across New Year. */
data class SeasonalWindow(val start: MonthDay, val end: MonthDay) {
    fun contains(date: LocalDate): Boolean {
        val day = MonthDay.from(date)
        return if (start <= end) day >= start && day <= end else day >= start || day <= end
    }
}

/**
 * Date-gated editions. A saved edition stays saved outside its window: the active theme falls back
 * at read time, so the edition returns by itself the next season.
 */
object SeasonalThemeAvailability {
    private val windows = mapOf(
        ThemePreference.Fall to SeasonalWindow(MonthDay.of(9, 1), MonthDay.of(11, 30)),
        ThemePreference.Halloween to SeasonalWindow(MonthDay.of(10, 15), MonthDay.of(11, 15)),
        // February 29 is a valid MonthDay, so this ends on the last day of February every year.
        ThemePreference.Winter to SeasonalWindow(MonthDay.of(12, 1), MonthDay.of(2, 29)),
        ThemePreference.Christmas to SeasonalWindow(MonthDay.of(12, 18), MonthDay.of(1, 3)),
        ThemePreference.NewYear to SeasonalWindow(MonthDay.of(12, 28), MonthDay.of(1, 10)),
    )

    /** Where an edition goes when its window closes; each step is checked again in turn. */
    private val fallbacks = mapOf(
        ThemePreference.Christmas to ThemePreference.Winter,
        ThemePreference.NewYear to ThemePreference.Winter,
    )

    fun window(theme: ThemePreference): SeasonalWindow? = windows[theme]

    fun available(theme: ThemePreference, date: LocalDate = LocalDate.now()): Boolean =
        window(theme)?.contains(date) ?: true

    fun selectable(theme: ThemePreference, date: LocalDate = LocalDate.now()): Boolean =
        BuildConfig.SEASONAL_PREVIEW || available(theme, date)

    /** The year a New Year edition celebrates: the coming one in December, the current one in January. */
    fun celebratedYear(date: LocalDate = LocalDate.now()): Int =
        if (date.monthValue == 12) date.year + 1 else date.year

    fun activeTheme(theme: ThemePreference, date: LocalDate = LocalDate.now()): ThemePreference =
        if (selectable(theme, date)) theme
        else fallbacks[theme]?.let { activeTheme(it, date) } ?: ThemePreference.System
}
