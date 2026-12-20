package com.example.background

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.FreeGamesApplication
import com.example.model.CheckInterval
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GameCheckJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val app = application as? FreeGamesApplication ?: return false
        serviceScope.launch {
            try {
                val settings = app.repository.settingsStore.getSettings()
                val outcome = app.repository.refreshOffers()

                if (settings.notificationsEnabled && outcome.newlyDiscovered.isNotEmpty()) {
                    val alreadyNotified = app.repository.settingsStore.getNotifiedIds()
                    val fresh = outcome.newlyDiscovered.filter { it.id !in alreadyNotified }
                    if (fresh.isNotEmpty()) {
                        NotificationHelper.notifyNewGames(applicationContext, fresh)
                        app.repository.settingsStore.addNotifiedIds(fresh.map { it.id }.toSet())
                    }
                }

                if (settings.endingSoonAlertsEnabled) {
                    val allOffers = app.repository.offersFlow.first()
                    val seenKeys = app.repository.settingsStore.getNotifiedEndingSoonKeys()
                    val expiring = app.repository.findEndingSoonCandidates(allOffers, settings, seenKeys)
                    if (expiring.isNotEmpty()) {
                        NotificationHelper.notifyEndingSoon(applicationContext, expiring)
                        app.repository.settingsStore.addNotifiedEndingSoonKeys(expiring.map { it.dedupKey }.toSet())
                    }
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        serviceScope.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val JOB_ID = 7711

        fun schedule(context: Context, interval: CheckInterval) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (interval == CheckInterval.STARTUP || interval.hours <= 0) {
                scheduler.cancel(JOB_ID)
                return
            }

            val periodMs = interval.hours * 60L * 60L * 1000L
            val component = ComponentName(context, GameCheckJobService::class.java)
            val jobInfo = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .setPeriodic(periodMs)
                .build()

            scheduler.schedule(jobInfo)
        }
    }
}
