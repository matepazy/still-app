package app.still.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.still.domain.review.YearReviewAvailability
import app.still.ui.components.StillIcons
import app.still.ui.components.TonalPanel
import app.still.ui.theme.StillSpacing
import java.time.LocalDate

/** Today's doorway to Still Life: a countdown through December 20, then the way in. */
@Composable
fun YearReviewTeaser(
    availability: YearReviewAvailability,
    today: LocalDate,
    onOpen: (year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (year, openable) = when (availability) {
        YearReviewAvailability.Hidden -> return
        is YearReviewAvailability.Countdown -> availability.year to availability.previewOpenable
        is YearReviewAvailability.Open -> availability.year to true
    }
    val description = when (availability) {
        is YearReviewAvailability.Countdown ->
            if (availability.daysLeft == 1) "Your year in review opens tomorrow" else "Your year in review opens Dec 21"
        else -> "Your year in review is ready"
    }
    val clickable = if (openable) {
        Modifier.clickable(role = Role.Button, onClickLabel = "Open Still Life $year") { onOpen(year) }
    } else Modifier
    TonalPanel(
        modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .then(clickable)
            .semantics(mergeDescendants = true) {
                if (availability is YearReviewAvailability.Countdown) {
                    contentDescription = "Still Life $year. ${availability.daysLeft} days to go. $description."
                }
            },
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                MonthPips(if (today.year == year) today.monthValue else 12)
                Spacer(Modifier.height(StillSpacing.small))
                Text("Still Life $year", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when (availability) {
                is YearReviewAvailability.Countdown -> Column(
                    Modifier.padding(start = StillSpacing.medium),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text("${availability.daysLeft}", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (availability.daysLeft == 1) "day to go" else "days to go",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> Icon(
                    painterResource(StillIcons.ChevronRight),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Twelve months of the year, filled up to the current one. */
@Composable
private fun MonthPips(filled: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(12) { month ->
            Spacer(
                Modifier
                    .size(width = 14.dp, height = 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (month < filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
            )
        }
    }
}
