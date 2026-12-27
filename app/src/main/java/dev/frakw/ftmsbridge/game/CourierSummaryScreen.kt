package dev.frakw.ftmsbridge.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.R
import kotlin.math.abs

@Composable
internal fun CourierSummaryScreen(summary: CourierSummary, onContinue: () -> Unit) {
    val ahead = abs(summary.rideMeters - summary.ghost.distanceMeters)
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(if (summary.beatGhost) R.string.courier_summary_beaten else R.string.courier_summary_done),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.courier_summary_distance, summary.rideMeters / 1_000),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(if (summary.beatGhost) R.string.courier_summary_past_ghost else R.string.courier_summary_to_ghost, ahead),
                textAlign = TextAlign.Center,
            )
            Text(pluralStringResource(R.plurals.courier_summary_letters, summary.letters, summary.letters))
            Text(
                stringResource(
                    R.string.courier_summary_next,
                    stringResource(landscapeAt(summary.nextLandscape).nameRes),
                    summary.metersToNextLandscape,
                ),
                textAlign = TextAlign.Center,
            )
            Button(onClick = onContinue) { Text(stringResource(R.string.courier_continue)) }
        }
    }
}
