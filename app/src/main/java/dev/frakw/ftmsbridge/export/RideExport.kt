package dev.frakw.ftmsbridge.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dev.frakw.ftmsbridge.data.WorkoutDao
import dev.frakw.ftmsbridge.data.WorkoutWithSamples
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Hands out finished rides as TCX files. */
class RideExport(
    context: Context,
    private val dao: WorkoutDao,
) {
    private val appContext = context.applicationContext

    /** Writes the ride to a file that only the app chosen in the share sheet can read. */
    suspend fun shareable(id: String): Uri = withContext(Dispatchers.IO) {
        val ride = load(id)
        val directory = File(appContext.cacheDir, SHARED_DIRECTORY)
        directory.deleteRecursively()
        if (!directory.mkdirs()) throw IOException("Could not create $directory")
        val file = File(directory, tcxFileName(ride.workout.startedAtMillis))
        ride.writeTo(file.outputStream())
        FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
    }

    suspend fun save(id: String, target: Uri) = withContext(Dispatchers.IO) {
        val ride = load(id)
        ride.writeTo(appContext.contentResolver.openOutputStream(target, "wt") ?: throw IOException("Could not open $target"))
    }

    private suspend fun load(id: String) = dao.workout(id) ?: throw IOException("Workout is no longer available")

    private fun WorkoutWithSamples.writeTo(stream: OutputStream) = stream.bufferedWriter().use { writeTcx(it) }

    companion object {
        const val MIME_TYPE = "application/vnd.garmin.tcx+xml"
        private const val SHARED_DIRECTORY = "rides"
    }
}

internal fun tcxFileName(startedAtMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String = DateTimeFormatter
    .ofPattern("'ride-'yyyy-MM-dd-HHmm'.tcx'", Locale.ROOT)
    .format(Instant.ofEpochMilli(startedAtMillis).atZone(zone))
