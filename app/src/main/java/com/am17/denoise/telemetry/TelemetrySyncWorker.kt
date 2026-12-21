package com.am17.denoise.telemetry

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.am17.denoise.BuildConfig
import com.am17.denoise.DenoiseApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

class TelemetrySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val store = TelemetryPreferencesStore(applicationContext)
        if (!store.isOptedIn()) {
            return@withContext Result.success()
        }

        val supabaseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val supabaseKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (supabaseUrl.isEmpty() || supabaseKey.isEmpty()) {
            return@withContext Result.success()
        }

        val app = applicationContext as? DenoiseApplication
            ?: return@withContext Result.failure()
        val repository = app.container.notificationRepository
        val installId = store.getOrCreateInstallId()
        val payload = TelemetryPayloadBuilder.buildLast24hPayload(
            context = applicationContext,
            repository = repository,
            installId = installId
        )

        val endpoint = "$supabaseUrl/rest/v1/notification_stats"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("apikey", supabaseKey)
            setRequestProperty("Authorization", "Bearer $supabaseKey")
            setRequestProperty("Prefer", "return=minimal")
        }

        return@withContext try {
            connection.outputStream.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            if (code in 200..299) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (_: Exception) {
            Result.retry()
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "denoise_telemetry_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .build()

            val request = PeriodicWorkRequestBuilder<TelemetrySyncWorker>(
                repeatInterval = 24,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
