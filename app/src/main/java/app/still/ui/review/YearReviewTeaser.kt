package app.still.ui.review

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.still.domain.review.YearReviewAvailability
import app.still.ui.components.StillIcons

/** Today's doorway to Still Life: the days left until it opens, then the way in. */
@Composable
fun YearReviewTeaser(
    availability: YearReviewAvailability,
    onOpen: (year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (year, openable) = when (availability) {
        YearReviewAvailability.Hidden -> return
        is YearReviewAvailability.Countdown -> availability.year to availability.previewOpenable
        is YearReviewAvailability.Open -> availability.year to true
    }
    val countdown = (availability as? YearReviewAvailability.Countdown)?.daysLeft?.let { days ->
        if (days == 1) "1 day" else "$days days"
    }
    val clickable = if (openable) {
        Modifier.clickable(role = Role.Button, onClickLabel = "Open Still Life $year") { onOpen(year) }
    } else Modifier
    val colors = MaterialTheme.colorScheme
    // A light wash from the theme's own containers, so it follows seasonal and custom themes.
    val wash = Brush.linearGradient(
        listOf(
            lerp(colors.surfaceContainerLow, colors.primaryContainer, 0.9f),
            lerp(colors.surfaceContainerLow, colors.tertiaryContainer, 0.8f),
        ),
    )
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(wash)
            .then(clickable)
            .semantics(mergeDescendants = true) {
                contentDescription = if (countdown != null) "Still Life $year opens in $countdown" else "Still Life $year"
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            Text("Still Life $year", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (countdown != null) {
                Text(countdown, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Icon(painterResource(StillIcons.ChevronRight), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
