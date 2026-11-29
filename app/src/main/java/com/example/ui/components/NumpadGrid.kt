package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FavoriteChannelEntity
import com.example.model.RemoteCommand
import com.example.ui.theme.VibrantAmberTop
import com.example.ui.theme.VibrantCyanBottom
import com.example.ui.theme.VibrantCyanTop
import com.example.ui.theme.VibrantSkyTop
import com.example.ui.theme.VibrantVioletTop

@Composable
fun NumpadGrid(
    favoriteChannels: List<FavoriteChannelEntity>,
    onCommand: (RemoteCommand) -> Unit,
    onTuneFavorite: (String) -> Unit,
    onAddFavoriteClick: () -> Unit,
    hapticTap: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Favorite Channel Quick Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            item {
                AssistChip(
                    onClick = onAddFavoriteClick,
                    label = { Text("Save Ch", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Save favorite channel",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("add_favorite_channel_chip")
                )
            }
            items(favoriteChannels, key = { it.id }) { fav ->
                AssistChip(
                    onClick = {
                        hapticTap(false)
                        onTuneFavorite(fav.channelNumber)
                    },
                    label = {
                        Text(
                            text = "${fav.label} (${fav.channelNumber})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("favorite_channel_${fav.id}")
                )
            }
        }

        val rows = listOf(
            Triple(
                listOf(
                    "1" to RemoteCommand.NUM_1,
                    "2" to RemoteCommand.NUM_2,
                    "3" to RemoteCommand.NUM_3
                ),
                Color(0xFF28374E) to Color(0xFF1A2334),
                VibrantSkyTop.copy(alpha = 0.4f)
            ),
            Triple(
                listOf(
                    "4" to RemoteCommand.NUM_4,
                    "5" to RemoteCommand.NUM_5,
                    "6" to RemoteCommand.NUM_6
                ),
                Color(0xFF2D2B4C) to Color(0xFF1C1B32),
                VibrantVioletTop.copy(alpha = 0.45f)
            ),
            Triple(
                listOf(
                    "7" to RemoteCommand.NUM_7,
                    "8" to RemoteCommand.NUM_8,
                    "9" to RemoteCommand.NUM_9
                ),
                Color(0xFF342E3E) to Color(0xFF201D29),
                VibrantAmberTop.copy(alpha = 0.4f)
            )
        )

        rows.forEach { (row, colors, rim) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { (label, cmd) ->
                    NumKeyButton(
                        label = label,
                        testTag = "numpad_$label",
                        topColor = colors.first,
                        bottomColor = colors.second,
                        rimColor = rim,
                        onClick = {
                            hapticTap(false)
                            onCommand(cmd)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Bottom row: Dash / 0 / Enter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NumKeyButton(
                label = "—",
                testTag = "numpad_dash",
                topColor = Color(0xFF283042),
                bottomColor = Color(0xFF171C28),
                rimColor = Color.White.copy(alpha = 0.2f),
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.DASH)
                },
                modifier = Modifier.weight(1f)
            )
            NumKeyButton(
                label = "0",
                testTag = "numpad_0",
                topColor = Color(0xFF243B42),
                bottomColor = Color(0xFF16252B),
                rimColor = VibrantCyanTop.copy(alpha = 0.4f),
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.NUM_0)
                },
                modifier = Modifier.weight(1f)
            )
            Tactile3DKey(
                onClick = {
                    hapticTap(true)
                    onCommand(RemoteCommand.ENTER)
                },
                topColor = VibrantCyanTop,
                bottomColor = VibrantCyanBottom,
                lipColor = Color(0xFF0E7490),
                shape = RoundedCornerShape(16.dp),
                depth = 4.dp,
                testTag = "numpad_enter",
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Enter",
                        tint = Color(0xFF042029),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "GO",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF042029)
                    )
                }
            }
        }
    }
}

@Composable
private fun NumKeyButton(
    label: String,
    testTag: String,
    topColor: Color,
    bottomColor: Color,
    rimColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Tactile3DKey(
        onClick = onClick,
        topColor = topColor,
        bottomColor = bottomColor,
        lipColor = Color(0xFF0A0D14),
        rimColor = rimColor,
        shape = RoundedCornerShape(16.dp),
        depth = 4.dp,
        testTag = testTag,
        modifier = modifier.height(54.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}
