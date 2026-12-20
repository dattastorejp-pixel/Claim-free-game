package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode
import com.example.model.FreeGameOffer
import com.example.ui.components.FreeGameCard
import com.example.ui.components.VaultEmptyState
import com.example.ui.components.neonGradientGlow
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.viewmodel.MainUiState

@Composable
fun UpcomingScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onOfferClick: (FreeGameOffer) -> Unit,
    onRemindClick: (FreeGameOffer) -> Unit,
    onShareClick: (FreeGameOffer) -> Unit,
    modifier: Modifier = Modifier
) {
    val isNeon = LocalAppThemeMode.current == AppThemeMode.NEON_PASTEL
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("upcoming_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "upcoming_header") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = if (isNeon) {
                        BorderStroke(
                            1.25.dp,
                            Brush.horizontalGradient(listOf(Color(0xFFA5F3FF), Color(0xFFC9A0FF), Color(0xFFFF9EEA)))
                        )
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .neonGradientGlow(
                            startColor = Color(0xFFA5F3FF),
                            endColor = Color(0xFFFF9EEA),
                            cornerRadius = 20.dp,
                            spread = 8.dp,
                            intensity = 0.8f,
                            enabled = isNeon
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Upcoming Drops",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Add reminders directly to your calendar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("upcoming_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh upcoming games",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (uiState.upcomingOffers.isEmpty()) {
                item(key = "empty_upcoming") {
                    VaultEmptyState(
                        title = "No Upcoming Reveals Yet",
                        subtitle = "Epic Games announces the next weekly free titles shortly after the current drop goes live. Check back soon or refresh.",
                        action = {
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("upcoming_empty_refresh"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Check Schedule")
                            }
                        }
                    )
                }
            } else {
                items(
                    items = uiState.upcomingOffers,
                    key = { it.id }
                ) { offer ->
                    FreeGameCard(
                        offer = offer,
                        listOnlyMode = true,
                        onCardClick = { onOfferClick(offer) },
                        onClaimClick = { onOfferClick(offer) },
                        onMarkClaimedClick = {},
                        onShareClick = { onShareClick(offer) },
                        onRemindClick = { onRemindClick(offer) }
                    )
                }
            }
        }
    }
}
