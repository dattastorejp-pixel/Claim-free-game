package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.ui.components.formatShortDate

object ShareCalendarUtils {

    fun shareOffer(context: Context, offer: FreeGameOffer): Boolean {
        if (!offer.claimUrl.startsWith("https://")) return false
        val priceNote = if (offer.originalPriceText != "FREE" && offer.originalPriceText.isNotBlank()) {
            " (normally ${offer.originalPriceText})"
        } else {
            ""
        }
        val timingLine = when {
            offer.availability == OfferAvailability.UPCOMING && offer.startTimestampMs != null ->
                "Drops free on ${formatShortDate(offer.startTimestampMs)}."
            offer.endTimestampMs != null ->
                "Claim before ${formatShortDate(offer.endTimestampMs)}."
            else -> "Limited-time free-to-keep drop."
        }
        val shareText = buildString {
            append("${offer.title} is FREE on ${offer.store.displayName}$priceNote!\n")
            append("$timingLine\n")
            append(offer.claimUrl)
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Free Game: ${offer.title}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        return runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share free game"))
            true
        }.getOrDefault(false)
    }

    fun addOfferReminderToCalendar(context: Context, offer: FreeGameOffer): Boolean {
        val nowMs = System.currentTimeMillis()
        val hourMs = 60L * 60L * 1000L

        val (eventTitle, beginMs, endMs, description) = when {
            offer.availability == OfferAvailability.UPCOMING -> {
                val start = offer.startTimestampMs ?: (nowMs + 24L * hourMs)
                CalendarPayload(
                    title = "Free Game Drop: ${offer.title} (${offer.store.shortName})",
                    beginMs = start,
                    endMs = start + hourMs,
                    description = "Unlocks free on ${offer.store.displayName}.\nClaim link: ${offer.claimUrl}"
                )
            }
            offer.endTimestampMs != null -> {
                val reminderStart = (offer.endTimestampMs - 2L * hourMs).coerceAtLeast(nowMs + 10L * 60L * 1000L)
                CalendarPayload(
                    title = "Last Chance: Claim ${offer.title} free!",
                    beginMs = reminderStart,
                    endMs = offer.endTimestampMs.coerceAtLeast(reminderStart + 30L * 60L * 1000L),
                    description = "Expires on ${formatShortDate(offer.endTimestampMs)} on ${offer.store.displayName}.\nClaim link: ${offer.claimUrl}"
                )
            }
            else -> {
                val start = nowMs + 2L * hourMs
                CalendarPayload(
                    title = "Claim Free Game: ${offer.title} (${offer.store.shortName})",
                    beginMs = start,
                    endMs = start + hourMs,
                    description = "Check and claim on ${offer.store.displayName}.\nLink: ${offer.claimUrl}"
                )
            }
        }

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, eventTitle)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private data class CalendarPayload(
        val title: String,
        val beginMs: Long,
        val endMs: Long,
        val description: String
    )
}
