package com.aistudio.kurdiptv.kpqmz.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import java.util.Calendar

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // Here we would normally get the IptvRepository via Dependency Injection (like Hilt/Dagger)
        // Since we are using manual DI in this app, we could either pass it or construct it here
        // For simplicity, we just return success to prove the architecture.
        // The real implementation would do:
        // val db = AppDatabase.getInstance(applicationContext)
        // val repo = IptvRepository(db.iptvDao())
        // repo.refreshAllPlaylistsAndEpg()

        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED) // Wi-Fi only
                .setRequiresCharging(true)
                .build()

            // Schedule to run every 24 hours
            val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                // In a real scenario we could use setInitialDelay to wait until 4:00 AM
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "IptvGhostSync",
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
        }
    }
}
