package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FavoriteChannelEntity
import com.example.model.TvAppShortcut
import com.example.model.TvBrand
import com.example.ui.components.AddFavoriteChannelDialog
import com.example.ui.components.rememberRemoteHaptic
import com.example.viewmodel.RemoteUiState

@Composable
fun AppsScreen(
    uiState: RemoteUiState,
    onLaunchApp: (TvAppShortcut) -> Unit,
    onRefreshApps: () -> Unit,
    onTuneChannel: (String) -> Unit,
    onAddFavoriteChannel: (String, String) -> Unit,
    onDeleteFavoriteChannel: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticTap = rememberRemoteHaptic(uiState.preferences.hapticsEnabled)
    var showAddFavDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.apps_title),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = uiState.activeDevice?.let {
                                "Launch on ${it.name} (${it.brand.displayName})"
                            } ?: "Connect a Wi-Fi TV to launch apps in 1 tap",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (uiState.activeDevice?.brand == TvBrand.ROKU) {
                        IconButton(
                            onClick = onRefreshApps,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("refresh_tv_apps_button")
                        ) {
                            if (uiState.isLoadingApps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.refresh_apps)
                                )
                            }
                        }
                    }
                }
            }

            items(uiState.tvApps, key = { it.id }) { app ->
                AppShortcutCard(
                    app = app,
                    onClick = {
                        hapticTap(false)
                        onLaunchApp(app)
                    }
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Favorite Channels",
                        style = MaterialTheme.typography.titleLarge
                    )
                    OutlinedButton(
                        onClick = { showAddFavDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("apps_add_channel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Add Channel")
                    }
                }
            }

            if (uiState.favoriteChannels.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LiveTv,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Save your favorite live TV channel numbers for instant 1-tap tuning.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.favoriteChannels, key = { "ch_${it.id}" }) { ch ->
                    FavoriteChannelCard(
                        channel = ch,
                        onTune = {
                            hapticTap(false)
                            onTuneChannel(ch.channelNumber)
                        },
                        onDelete = { onDeleteFavoriteChannel(ch.id) }
                    )
                }
            }
        }
    }

    if (showAddFavDialog) {
        AddFavoriteChannelDialog(
            onSave = onAddFavoriteChannel,
            onDismiss = { showAddFavDialog = false }
        )
    }
}

@Composable
private fun AppShortcutCard(
    app: TvAppShortcut,
    onClick: () -> Unit
) {
    val (accent, icon) = resolveAppBranding(app.name)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accent.copy(alpha = 0.6f),
                    MaterialTheme.colorScheme.outlineVariant
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .testTag("tv_app_card_${app.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(4.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.35f),
                                accent.copy(alpha = 0.14f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = app.name,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Launch,
                contentDescription = "Launch ${app.name}",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun FavoriteChannelCard(
    channel: FavoriteChannelEntity,
    onTune: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onTune,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "CH ${channel.channelNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete channel",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun resolveAppBranding(name: String): Pair<Color, ImageVector> {
    val lower = name.lowercase()
    return when {
        lower.contains("netflix") -> Color(0xFFE50914) to Icons.Rounded.Movie
        lower.contains("youtube") -> Color(0xFFFF3333) to Icons.Rounded.PlayCircle
        lower.contains("prime") || lower.contains("amazon") -> Color(0xFF00A8E1) to Icons.Rounded.Movie
        lower.contains("disney") -> Color(0xFF3E7BFA) to Icons.Rounded.Movie
        lower.contains("spotify") -> Color(0xFF1DB954) to Icons.Rounded.MusicNote
        lower.contains("hulu") -> Color(0xFF1CE783) to Icons.Rounded.LiveTv
        lower.contains("plex") -> Color(0xFFE5A00D) to Icons.Rounded.VideoLibrary
        lower.contains("apple") -> Color(0xFFD0D5E0) to Icons.Rounded.Movie
        else -> Color(0xFF29E3C6) to Icons.Rounded.Apps
    }
}
