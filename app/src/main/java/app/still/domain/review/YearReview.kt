package app.still.domain.review

import app.still.domain.model.StatisticsApp
import app.still.domain.model.StatisticsSummary
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.MonthDay
import java.time.Year
import java.time.temporal.ChronoUnit

/** Still Life: the yearly review. Tracked figures are measured; full-year figures are extrapolated. */
data class YearReview(
    val year: Int,
    val firstTrackedDate: LocalDate,
    val trackedDays: Int,
    val daysInYear: Int,
    val total: Duration,
    val dailyAverage: Duration,
    val topApps: List<StatisticsApp>,
    val peakHour: Int?,
    val busiestWeekday: DayOfWeek?,
    val calmestDay: LocalDate?,
    val calmestDayTotal: Duration?,
    val checkInsAverage: Double?,
    val quickCheckShare: Double?,
    val longestBreakAverage: Duration?,
    /** Minutes of screen time on each day Still saw. */
    val dailyMinutes: Map<LocalDate, Long> = emptyMap(),
    /** Average milliseconds per hour of the day, midnight first. */
    val hourly: List<Long>? = null,
) {
    /** Days of the year that passed before Still was around to see them. */
    val daysBeforeMeeting: Int get() = firstTrackedDate.dayOfYear - 1

    /** The daily average carried across every day of the year. */
    val estimatedYear: Duration get() = dailyAverage.multipliedBy(daysInYear.toLong())

    /** Share of a 16-hour waking day spent on screen, on average. */
    val wakingShare: Double get() = dailyAverage.toMinutes() / (16.0 * 60)

    val estimatedCheckIns: Long? get() = checkInsAverage?.let { (it * daysInYear).toLong() }

    val persona: Persona? get() = peakHour?.let(Persona::forHour)

    /** Whether Still missed enough of the year for the partial-year joke to land. */
    val lateArrival: Boolean get() = daysBeforeMeeting > 14
}

enum class Persona(val title: String, val line: String) {
    NightOwl("The Night Owl", "Peak glow after dark. The moon has questions."),
    EarlyRiser("The Early Riser", "You and your screen beat most sunrises."),
    LunchScroller("The Lunch-Break Scroller", "Peak hour lands squarely on lunch. Bon appétit."),
    AfternoonDrifter("The Afternoon Drifter", "The 3 p.m. slump found a friend."),
    EveningUnwinder("The Evening Unwinder", "Dinner's done, the couch is calling.");

    companion object {
        fun forHour(hour: Int): Persona = when (hour) {
            in 5..9 -> EarlyRiser
            in 10..13 -> LunchScroller
            in 14..17 -> AfternoonDrifter
            in 18..21 -> EveningUnwinder
            else -> NightOwl
        }
    }
}

object YearReviewBuilder {
    /**
     * Builds the review from a summary covering the year so far. Today's partial day counts toward
     * totals but not toward the daily average, so the estimate isn't dragged down by the morning.
     */
    fun build(year: Int, today: LocalDate, summary: StatisticsSummary): YearReview? {
        val tracked = summary.days.filter { it.date.year == year && it.screenTime != null }
        if (tracked.isEmpty()) return null
        val complete = tracked.filter { it.date != today }.ifEmpty { tracked }
        val averageMillis = complete.sumOf { it.screenTime!!.toMillis() } / complete.size
        // A zero-minute day is a phone that was off or not yet set up, not a calm one.
        val calmest = complete.filter { it.screenTime!! >= Duration.ofMinutes(1) }.minByOrNull { it.screenTime!! }
        return YearReview(
            year = year,
            firstTrackedDate = tracked.minOf { it.date },
            trackedDays = tracked.size,
            daysInYear = Year.of(year).length(),
            total = Duration.ofMillis(tracked.sumOf { it.screenTime!!.toMillis() }),
            dailyAverage = Duration.ofMillis(averageMillis),
            topApps = summary.topApps.take(5),
            peakHour = summary.mostActiveHour,
            busiestWeekday = summary.mostActiveWeekday,
            calmestDay = calmest?.date,
            calmestDayTotal = calmest?.screenTime,
            checkInsAverage = summary.checkInsAverage,
            quickCheckShare = summary.quickCheckShare,
            longestBreakAverage = summary.longestBreakAverage,
            dailyMinutes = tracked.associate { it.date to it.screenTime!!.toMinutes() },
            hourly = summary.hourlyAverageMillis?.takeIf { it.size == 24 },
        )
    }
}

sealed interface YearReviewAvailability {
    data object Hidden : YearReviewAvailability
    data class Countdown(val year: Int, val daysLeft: Int, val previewOpenable: Boolean) : YearReviewAvailability
    data class Open(val year: Int) : YearReviewAvailability
}

/** Countdown from December 1, open from December 21 through January 15. */
object YearReviewSchedule {
    val countdownStart: MonthDay = MonthDay.of(12, 1)
    val opens: MonthDay = MonthDay.of(12, 21)
    val closes: MonthDay = MonthDay.of(1, 15)

    fun availability(date: LocalDate, preview: Boolean = false): YearReviewAvailability {
        val day = MonthDay.from(date)
        return when {
            date.monthValue == 12 && day >= opens -> YearReviewAvailability.Open(date.year)
            date.monthValue == 12 && day >= countdownStart -> YearReviewAvailability.Countdown(
                date.year,
                ChronoUnit.DAYS.between(date, opens.atYear(date.year)).toInt(),
                preview,
            )
            date.monthValue == 1 && day <= closes -> YearReviewAvailability.Open(date.year - 1)
            preview -> YearReviewAvailability.Open(date.year)
            else -> YearReviewAvailability.Hidden
        }
    }
}
