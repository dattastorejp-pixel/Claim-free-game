package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AppThemeMode
import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.OfferCategory
import com.example.ui.theme.LocalAppThemeMode

@Composable
fun FreeGameCard(
    offer: FreeGameOffer,
    listOnlyMode: Boolean,
    onCardClick: () -> Unit,
    onClaimClick: () -> Unit,
    onMarkClaimedClick: () -> Unit,
    onShareClick: () -> Unit = {},
    onRemindClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isNeon = LocalAppThemeMode.current == AppThemeMode.NEON_PASTEL
    val isUpcoming = offer.availability == OfferAvailability.UPCOMING
    val (timeText, isUrgent) = if (isUpcoming) {
        formatStartsIn(offer.startTimestampMs) to false
    } else {
        formatTimeRemaining(offer.endTimestampMs)
    }

    val cardAlpha = if (offer.isClaimed || offer.isSkipped) 0.72f else 1f
    val neonAccent = when {
        !isUpcoming && isUrgent -> MaterialTheme.colorScheme.error // Peach Neon
        offer.isClaimed -> MaterialTheme.colorScheme.tertiary       // Neon Aqua
        !isUpcoming && offer.originalPriceUsd >= 15.0 -> MaterialTheme.colorScheme.primary // Bubblegum Pink
        else -> MaterialTheme.colorScheme.secondary                 // Electric Lavender
    }
    val borderColor = when {
        isNeon -> neonAccent.copy(alpha = 0.75f)
        offer.isClaimed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        !isUpcoming && isUrgent -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        !isUpcoming && offer.originalPriceUsd >= 15.0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .neonGradientGlow(
                startColor = neonAccent,
                endColor = if (isUrgent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                cornerRadius = 20.dp,
                spread = 7.dp,
                intensity = if (offer.isClaimed || offer.isSkipped) 0.35f else 0.78f,
                enabled = isNeon
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .testTag("game_card_${offer.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (isNeon) 1.25.dp else 1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (offer.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = offer.imageUrl,
                        contentDescription = offer.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideogameAsset,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                // Bottom scrim gradient for crisp overlay legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.28f),
                                0.42f to Color.Transparent,
                                0.78f to MaterialTheme.colorScheme.surface.copy(alpha = if (isNeon) 0.65f else 0.45f),
                                1.0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            )
                        )
                )

                // Top badges row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StoreBadgeChip(store = offer.store)
                        if (offer.hasSteamRating) {
                            ReviewScorePill(percent = offer.steamRatingPercent)
                        }
                        if (offer.category != OfferCategory.GAME) {
                            StatusPill(
                                label = offer.category.label.uppercase(),
                                tint = MaterialTheme.colorScheme.secondary,
                                container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                            )
                        }
                    }

                    when {
                        offer.isClaimed -> StatusPill(
                            label = "CLAIMED",
                            tint = MaterialTheme.colorScheme.primary,
                            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                            leadingCheck = true
                        )
                        offer.isSkipped -> StatusPill(
                            label = "SKIPPED",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f)
                        )
                        isUpcoming -> StatusPill(
                            label = "UPCOMING",
                            tint = MaterialTheme.colorScheme.tertiary,
                            container = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.95f)
                        )
                        offer.category == OfferCategory.DEMO -> StatusPill(
                            label = "DEMO",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            container = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.neonGlow(
                                color = MaterialTheme.colorScheme.primary,
                                cornerRadius = 8.dp,
                                spread = 5.dp,
                                intensity = 0.95f,
                                enabled = isNeon
                            )
                        )
                        else -> StatusPill(
                            label = "-100%",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            container = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.neonGlow(
                                color = MaterialTheme.colorScheme.primary,
                                cornerRadius = 8.dp,
                                spread = 5.dp,
                                intensity = 0.95f,
                                enabled = isNeon
                            )
                        )
                    }
                }

                // Bottom price & countdown bar pinned inside crisp frosted pills
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isUrgent) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                        )
                    ) {
                        CountdownBadge(
                            label = if (offer.category == OfferCategory.DEMO) "Playable Now" else timeText,
                            urgent = offer.category != OfferCategory.DEMO && isUrgent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isUpcoming) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = if (isNeon) 0.65f else 0.35f)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            if (offer.category != OfferCategory.DEMO && offer.originalPriceText.isNotBlank() && offer.originalPriceText != "FREE") {
                                Text(
                                    text = offer.originalPriceText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                            Text(
                                text = when {
                                    offer.category == OfferCategory.DEMO -> "FREE DEMO"
                                    isUpcoming -> "SOON"
                                    else -> "FREE"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isUpcoming) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = offer.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "via ${offer.source}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier.testTag("share_offer_${offer.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share ${offer.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = offer.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (!isUpcoming) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onClaimClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .neonGradientGlow(
                                    startColor = MaterialTheme.colorScheme.primary,
                                    endColor = MaterialTheme.colorScheme.secondary,
                                    cornerRadius = 12.dp,
                                    spread = 6.dp,
                                    intensity = 0.9f,
                                    enabled = isNeon && !offer.isClaimed
                                )
                                .testTag("claim_button_${offer.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = if (offer.isClaimed) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    offer.category == OfferCategory.DEMO && !offer.isClaimed -> "Open Demo"
                                    offer.isClaimed -> "View Store"
                                    listOnlyMode -> "Review"
                                    else -> "Claim Free"
                                },
                                maxLines = 1
                            )
                        }

                        if (!offer.isClaimed) {
                            OutlinedButton(
                                onClick = onMarkClaimedClick,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("mark_claimed_${offer.id}"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Mark as claimed",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Owned",
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onRemindClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("upcoming_remind_${offer.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.tertiary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remind Me", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onCardClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("upcoming_details_${offer.id}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text("Details", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}
