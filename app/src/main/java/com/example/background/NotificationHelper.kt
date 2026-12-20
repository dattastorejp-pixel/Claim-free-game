package com.example.background

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.repository.EndingSoonAlertCandidate
import com.example.model.FreeGameOffer
import java.util.concurrent.TimeUnit

object NotificationHelper {

    const val NEW_DROPS_CHANNEL_ID = "free_game_drops"
    const val ENDING_SOON_CHANNEL_ID = "ending_soon_reminders"
    const val EXTRA_OFFER_ID = "extra_offer_id"

    private const val NEW_DROPS_NOTIFICATION_ID = 4201
    private const val ENDING_SOON_NOTIFICATION_ID = 4202
    private const val TEST_ENDING_SOON_NOTIFICATION_ID = 4203

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val dropsChannel = NotificationChannel(
                NEW_DROPS_CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }

            val endingSoonChannel = NotificationChannel(
                ENDING_SOON_CHANNEL_ID,
                context.getString(R.string.ending_soon_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.ending_soon_channel_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(dropsChannel)
            manager.createNotificationChannel(endingSoonChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyNewGames(context: Context, offers: List<FreeGameOffer>) {
        if (offers.isEmpty() || !hasNotificationPermission(context)) return
        ensureChannel(context)

        val deepLinkId = offers.firstOrNull()?.id
        val pendingIntent = buildLaunchIntent(context, requestCode = 100, offerId = deepLinkId)

        val title = if (offers.size == 1) {
            "New free game: ${offers.first().title}"
        } else {
            "${offers.size} new free games ready to claim"
        }

        val summary = offers.take(3).joinToString(" • ") { "${it.title} (${it.store.shortName})" } +
            if (offers.size > 3) " +${offers.size - 3} more" else ""

        val notification = NotificationCompat.Builder(context, NEW_DROPS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NEW_DROPS_NOTIFICATION_ID, notification)
        }
    }

    fun notifyEndingSoon(context: Context, candidates: List<EndingSoonAlertCandidate>) {
        if (candidates.isEmpty() || !hasNotificationPermission(context)) return
        ensureChannel(context)

        val nowMs = System.currentTimeMillis()
        val firstOffer = candidates.first().offer
        val pendingIntent = buildLaunchIntent(
            context = context,
            requestCode = 200,
            offerId = firstOffer.id
        )

        val title = if (candidates.size == 1) {
            val remainingText = formatCountdownShort(firstOffer.endTimestampMs, nowMs)
            "Ending in $remainingText: ${firstOffer.title}"
        } else {
            "${candidates.size} unclaimed free games ending soon"
        }

        val summary = if (candidates.size == 1) {
            "Claim free on ${firstOffer.store.displayName} before it expires."
        } else {
            candidates.take(3).joinToString(" • ") { c ->
                "${c.offer.title} (${formatCountdownShort(c.offer.endTimestampMs, nowMs)})"
            } + if (candidates.size > 3) " +${candidates.size - 3} more" else ""
        }

        val notification = NotificationCompat.Builder(context, ENDING_SOON_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(ENDING_SOON_NOTIFICATION_ID, notification)
        }
    }

    fun sendTestEndingSoonNotification(context: Context, sampleOffer: FreeGameOffer?): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val title = if (sampleOffer != null) {
            "Ending Soon Test: ${sampleOffer.title}"
        } else {
            "Ending Soon Test Alert"
        }
        val body = if (sampleOffer != null) {
            "This is how expiry reminders look. Tap to jump straight to ${sampleOffer.store.displayName} offer details."
        } else {
            "High-priority Ending Soon Reminders are active! You'll be notified before unclaimed games expire."
        }

        val pendingIntent = buildLaunchIntent(
            context = context,
            requestCode = 300,
            offerId = sampleOffer?.id
        )

        val notification = NotificationCompat.Builder(context, ENDING_SOON_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(TEST_ENDING_SOON_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    private fun buildLaunchIntent(context: Context, requestCode: Int, offerId: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!offerId.isNullOrBlank()) {
                putExtra(EXTRA_OFFER_ID, offerId)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatCountdownShort(endMs: Long?, nowMs: Long): String {
        if (endMs == null) return "soon"
        val diff = (endMs - nowMs).coerceAtLeast(60_000L)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
        return when {
            hours >= 24 -> "${hours / 24}d ${hours % 24}h"
            hours >= 1 -> "${hours}h ${minutes}m"
            else -> "${minutes.coerceAtLeast(1)}m"
        }
    }
}
