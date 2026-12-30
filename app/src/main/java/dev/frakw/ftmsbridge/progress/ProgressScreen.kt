package dev.frakw.ftmsbridge.progress

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.history.DetailRow
import dev.frakw.ftmsbridge.history.HistoryTopBar
import dev.frakw.ftmsbridge.metrics.formatElapsed
import dev.frakw.ftmsbridge.units.LocalUnits
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun ProgressScreen(progress: RideProgress?, onBack: () -> Unit, onWorkout: (String) -> Unit) {
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    val dates = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    Scaffold(topBar = { HistoryTopBar(stringResource(R.string.progress), onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (progress == null) {
                item { Text(stringResource(R.string.no_workouts), Modifier.padding(vertical = 32.dp)) }
                return@LazyColumn
            }
            item { PeriodCard(stringResource(R.string.this_week), stringResource(R.string.distance_per_week), progress.weeks, "dMMM", locale) }
            item { PeriodCard(stringResource(R.string.this_month), stringResource(R.string.distance_per_month), progress.months, "MMMyyyy", locale) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Heading(stringResource(R.string.this_year))
                        Totals(progress.thisYear, locale)
                        Heading(stringResource(R.string.since_date, dates.format(progress.firstRide)))
                        Totals(progress.allTime, locale)
                    }
                }
            }
            item { Heading(stringResource(R.string.personal_bests), Modifier.padding(top = 8.dp)) }
            bests(progress).forEach { (label, best) ->
                item { BestCard(stringResource(label), best, dates, onWorkout) }
            }
            item { Text(stringResource(R.string.personal_bests_hint), Modifier.padding(bottom = 20.dp), style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private data class ShownBest(val best: PersonalBest, val show: @Composable (Double) -> Pair<String, String>)

private fun bests(progress: RideProgress): List<Pair<Int, ShownBest>> = listOfNotNull(
    progress.longestMeters?.let { R.string.best_distance to ShownBest(it) { meters -> LocalUnits.current.formatDistance(meters, currentLocale()) to rememberSpokenUnits().distance(meters) } },
    progress.longestSeconds?.let { R.string.best_duration to ShownBest(it) { seconds -> formatElapsed(seconds.toLong() * 1_000) to rememberSpokenUnits().duration(seconds.toLong()) } },
    progress.fastestKph?.let { R.string.best_speed to ShownBest(it) { kph -> LocalUnits.current.formatSpeed(kph, currentLocale()) to rememberSpokenUnits().speed(kph) } },
    progress.strongestWatts?.let { R.string.best_power to ShownBest(it) { watts -> String.format(currentLocale(), "%.0f W", watts) to rememberSpokenUnits().power(watts) } },
)

@Composable
private fun currentLocale(): Locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())

@Composable
private fun BestCard(label: String, shown: ShownBest, dates: DateTimeFormatter, onWorkout: (String) -> Unit) {
    val (text, spoken) = shown.show(shown.best.value)
    ElevatedCard(onClick = { onWorkout(shown.best.workoutId) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DetailRow(label, text, spoken)
            Text(
                dates.format(Instant.ofEpochMilli(shown.best.startedAtMillis).atZone(ZoneId.systemDefault())),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Shows the running week or month in numbers and the ones before it as bars. */
@Composable
private fun PeriodCard(title: String, barsTitle: String, periods: List<PeriodTotals>, dateSkeleton: String, locale: Locale) {
    val dates = remember(locale, dateSkeleton) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, dateSkeleton), locale) }
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading(title)
            Totals(periods.last().totals, locale)
            Text(barsTitle, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge)
            Bars(periods, dates)
        }
    }
}

@Composable
private fun Totals(totals: RideTotals, locale: Locale) {
    val spoken = rememberSpokenUnits()
    DetailRow(stringResource(R.string.rides), totals.rides.toString())
    DetailRow(stringResource(R.string.distance), LocalUnits.current.formatDistance(totals.meters, locale), spoken.distance(totals.meters))
    DetailRow(stringResource(R.string.duration), formatElapsed(totals.seconds * 1_000), spoken.duration(totals.seconds))
}

@Composable
private fun Bars(periods: List<PeriodTotals>, dates: DateTimeFormatter) {
    val spoken = rememberSpokenUnits()
    val longest = periods.maxOf { it.totals.meters }.coerceAtLeast(1.0)
    Row(Modifier.fillMaxWidth().height(88.dp), Arrangement.spacedBy(4.dp), Alignment.Bottom) {
        periods.forEachIndexed { index, period ->
            val rides = pluralStringResource(R.plurals.ride_count, period.totals.rides, period.totals.rides)
            val description = "${dates.format(period.start)}: ${spoken.distance(period.totals.meters)}, $rides"
            Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = description }, Alignment.BottomCenter) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        // An empty period keeps a thin line, so that the gap is visible.
                        .fillMaxHeight((period.totals.meters / longest).toFloat().coerceAtLeast(0.02f))
                        .background(
                            if (index == periods.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
            }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(dates.format(periods.first().start), style = MaterialTheme.typography.labelSmall)
        Text(dates.format(periods.last().start), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Heading(text: String, modifier: Modifier = Modifier) = Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
