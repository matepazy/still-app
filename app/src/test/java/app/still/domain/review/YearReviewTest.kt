package app.still.domain.review

import app.still.data.settings.AppCategory
import app.still.domain.model.StatisticsPeriod
import app.still.domain.model.StatisticsRange
import app.still.domain.statistics.StatisticsCalculator
import java.time.Duration
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YearReviewTest {
    private fun summary(range: StatisticsRange, tracked: Map<LocalDate, Duration>) = StatisticsCalculator.calculate(
        range,
        tracked.map { (date, time) -> StatisticsCalculator.emptyDay(date).copy(screenTime = time) },
        emptyList(),
        { AppCategory.Other },
        StatisticsPeriod.Custom,
    )

    @Test fun extrapolatesAverageOfCompleteDaysAcrossTheYear() {
        val today = LocalDate.of(2026, 12, 21)
        val range = StatisticsRange(LocalDate.of(2026, 1, 1), today)
        val review = YearReviewBuilder.build(2026, today, summary(range, mapOf(
            LocalDate.of(2026, 3, 14) to Duration.ofHours(2),
            LocalDate.of(2026, 3, 15) to Duration.ofHours(4),
            today to Duration.ofMinutes(10),
        )))!!

        assertEquals(LocalDate.of(2026, 3, 14), review.firstTrackedDate)
        assertEquals(3, review.trackedDays)
        assertEquals(72, review.daysBeforeMeeting)
        assertTrue(review.lateArrival)
        // Today's partial morning counts toward the total but not the average.
        assertEquals(Duration.ofMinutes(370), review.total)
        assertEquals(Duration.ofHours(3), review.dailyAverage)
        assertEquals(Duration.ofHours(3 * 365L), review.estimatedYear)
        assertEquals(LocalDate.of(2026, 3, 14), review.calmestDay)
    }

    @Test fun noTrackedDaysMeansNoReview() {
        val today = LocalDate.of(2026, 12, 21)
        assertNull(YearReviewBuilder.build(2026, today, summary(StatisticsRange(LocalDate.of(2026, 1, 1), today), emptyMap())))
    }

    @Test fun earlyArrivalSkipsTheLateJoke() {
        val today = LocalDate.of(2027, 12, 22)
        val review = YearReviewBuilder.build(2027, today, summary(
            StatisticsRange(LocalDate.of(2027, 1, 1), today),
            mapOf(LocalDate.of(2027, 1, 3) to Duration.ofHours(1)),
        ))!!
        assertFalse(review.lateArrival)
    }

    @Test fun personaFollowsPeakHour() {
        assertEquals(Persona.NightOwl, Persona.forHour(1))
        assertEquals(Persona.EarlyRiser, Persona.forHour(7))
        assertEquals(Persona.LunchScroller, Persona.forHour(12))
        assertEquals(Persona.AfternoonDrifter, Persona.forHour(15))
        assertEquals(Persona.EveningUnwinder, Persona.forHour(20))
        assertEquals(Persona.NightOwl, Persona.forHour(23))
    }

    @Test fun scheduleCountsDownThenOpensUntilMidJanuary() {
        fun at(year: Int, month: Int, day: Int) = YearReviewSchedule.availability(LocalDate.of(year, month, day))
        assertEquals(YearReviewAvailability.Hidden, at(2026, 11, 30))
        assertEquals(YearReviewAvailability.Countdown(2026, 20, false), at(2026, 12, 1))
        assertEquals(YearReviewAvailability.Countdown(2026, 1, false), at(2026, 12, 20))
        assertEquals(YearReviewAvailability.Open(2026), at(2026, 12, 21))
        assertEquals(YearReviewAvailability.Open(2026), at(2027, 1, 15))
        assertEquals(YearReviewAvailability.Hidden, at(2027, 1, 16))
    }

    @Test fun previewBuildsCanOpenEarly() {
        assertEquals(YearReviewAvailability.Countdown(2026, 18, true),
            YearReviewSchedule.availability(LocalDate.of(2026, 12, 3), preview = true))
        assertEquals(YearReviewAvailability.Open(2026),
            YearReviewSchedule.availability(LocalDate.of(2026, 6, 1), preview = true))
    }
}
