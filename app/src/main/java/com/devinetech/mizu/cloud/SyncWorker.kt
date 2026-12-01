package com.devinetech.mizu.cloud

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.needsSync
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Makes sure changes are uploaded once there's internet, even if the app is closed. */
object SyncScheduler {

    internal const val WORK = "cloud_sync"

    /** Waits this long after a change, so several changes are saved together. */
    const val DELAY_MS = 10_000L

    /** Does nothing unless something is waiting, so it never runs for guests. */
    fun schedule(context: Context, data: AppData) {
        if (!data.needsSync) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK,
            // One that's already waiting uploads everything there is when it runs.
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInitialDelay(DELAY_MS, TimeUnit.MILLISECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }
}

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = MizuRepository(applicationContext)
        if (!repo.data.first().needsSync) return Result.success()
        return when (SyncEngine(repo, Clouds.create(applicationContext)).sync()) {
            // Something may have changed while it was finishing.
            null -> if (repo.data.first().needsSync) Result.retry() else Result.success()
            // Trying again can't fix these. The app tells the user what to do.
            CloudError.SIGNED_OUT, CloudError.NO_ACCOUNT, CloudError.DISABLED,
            CloudError.UPDATE_NEEDED, CloudError.NOT_CONFIGURED -> Result.failure()
            else -> Result.retry()
        }
    }
}
