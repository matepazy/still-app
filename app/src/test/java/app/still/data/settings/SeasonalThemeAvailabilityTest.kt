package app.still.data.settings

import app.still.BuildConfig
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonalThemeAvailabilityTest {
    private fun available(theme: ThemePreference, year: Int, month: Int, day: Int) =
        SeasonalThemeAvailability.available(theme, LocalDate.of(year, month, day))

    @Test fun halloweenWindowIncludesBothBoundaries() {
        assertFalse(available(ThemePreference.Halloween, 2026, 10, 14))
        assertTrue(available(ThemePreference.Halloween, 2026, 10, 15))
        assertTrue(available(ThemePreference.Halloween, 2026, 11, 15))
        assertFalse(available(ThemePreference.Halloween, 2026, 11, 16))
    }

    @Test fun winterWindowWrapsAcrossNewYear() {
        assertFalse(available(ThemePreference.Winter, 2026, 11, 30))
        assertTrue(available(ThemePreference.Winter, 2026, 12, 1))
        assertTrue(available(ThemePreference.Winter, 2026, 12, 31))
        assertTrue(available(ThemePreference.Winter, 2027, 1, 1))
        assertTrue(available(ThemePreference.Winter, 2027, 2, 28))
        assertFalse(available(ThemePreference.Winter, 2027, 3, 1))
        assertFalse(available(ThemePreference.Winter, 2027, 7, 15))
    }

    @Test fun winterEndsOnTheLastDayOfFebruaryInLeapYears() {
        assertTrue(available(ThemePreference.Winter, 2028, 2, 28))
        assertTrue(available(ThemePreference.Winter, 2028, 2, 29))
        assertFalse(available(ThemePreference.Winter, 2028, 3, 1))
    }

    @Test fun ungatedThemesAreAlwaysAvailable() {
        assertTrue(available(ThemePreference.Fall, 2026, 6, 1))
        assertTrue(available(ThemePreference.System, 2026, 6, 1))
    }

    @Test fun selectedEditionFallsBackOutsideItsWindowAndReturnsNextSeason() {
        val preview = BuildConfig.SEASONAL_PREVIEW
        assertEquals(if (preview) ThemePreference.Halloween else ThemePreference.System,
            SeasonalThemeAvailability.activeTheme(ThemePreference.Halloween, LocalDate.of(2026, 12, 1)))
        assertEquals(ThemePreference.Halloween,
            SeasonalThemeAvailability.activeTheme(ThemePreference.Halloween, LocalDate.of(2026, 10, 31)))
        assertEquals(if (preview) ThemePreference.Winter else ThemePreference.System,
            SeasonalThemeAvailability.activeTheme(ThemePreference.Winter, LocalDate.of(2027, 3, 1)))
        assertEquals(ThemePreference.Winter,
            SeasonalThemeAvailability.activeTheme(ThemePreference.Winter, LocalDate.of(2027, 12, 1)))
        assertEquals(ThemePreference.Fall,
            SeasonalThemeAvailability.activeTheme(ThemePreference.Fall, LocalDate.of(2026, 12, 1)))
    }
}
