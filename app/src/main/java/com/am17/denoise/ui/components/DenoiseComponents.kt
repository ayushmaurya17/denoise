package com.am17.denoise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.am17.denoise.R
import com.am17.denoise.data.ChannelAuditRow
import com.am17.denoise.data.HourlyNoiseRow
import com.am17.denoise.ui.theme.DenoiseTheme

/**
 * Reusable metric summary tile driven purely by semantic tokens.
 */
@Composable
fun NoiseMetricCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val spacing = DenoiseTheme.spacing
    val shapes = DenoiseTheme.shapes

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(shapes.cardRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Text(
                text = value,
                style = DenoiseTheme.type.displayStat,
                color = accentColor
            )
            Text(
                text = label,
                style = DenoiseTheme.type.labelChip,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 24-hour Peak Noise bar chart built purely with Compose layout primitives.
 */
@Composable
fun HourlyHeatmapBar(
    hourlyData: List<HourlyNoiseRow>,
    modifier: Modifier = Modifier
) {
    val spacing = DenoiseTheme.spacing
    val shapes = DenoiseTheme.shapes
    val countsByHour = hourlyData.associate { it.hourOfDay to it.count }
    val maxCount = (hourlyData.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    val peakHour = hourlyData.maxByOrNull { it.count }?.hourOfDay

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(shapes.cardRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.audit_peak_hours_title),
                    style = DenoiseTheme.type.headlineSection,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (peakHour != null) {
                    Text(
                        text = stringResource(R.string.audit_peak_hour_label, peakHour),
                        style = DenoiseTheme.type.monoMeta,
                        color = DenoiseTheme.colors.accentNoise
                    )
                }
            }

            val barMaxHeight = spacing.xl + spacing.lg
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barMaxHeight),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs / 2),
                verticalAlignment = Alignment.Bottom
            ) {
                for (hour in 0..23) {
                    val count = countsByHour[hour] ?: 0
                    val fraction = if (count == 0) 0.08f else (count.toFloat() / maxCount).coerceIn(0.16f, 1f)
                    val barColor = when {
                        count == 0 -> MaterialTheme.colorScheme.background
                        hour == peakHour -> DenoiseTheme.colors.accentNoise
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(barMaxHeight * fraction)
                            .clip(RoundedCornerShape(shapes.chipRadius))
                            .background(barColor)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("00", "06", "12", "18", "23").forEach { hourLabel ->
                    Text(
                        text = hourLabel,
                        style = DenoiseTheme.type.monoMeta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Audit row for a single app + channel showing volume, usefulness score,
 * "Suggested: Turn Off" badge, and native channel settings deep-link button.
 */
@Composable
fun ChannelAuditRowCard(
    row: ChannelAuditRow,
    onTurnOffClick: (packageName: String, channelId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DenoiseTheme.spacing
    val shapes = DenoiseTheme.shapes
    val channelLabel = row.channelName
        ?: row.channelId
        ?: stringResource(R.string.vault_channel_unknown)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(shapes.cardRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Text(
                        text = row.appName,
                        style = DenoiseTheme.type.headlineSection,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = channelLabel,
                        style = DenoiseTheme.type.monoMeta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StatusPill(
                    label = stringResource(R.string.audit_score_label, row.usefulnessScore),
                    tint = if (row.isSuggestedTurnOff) {
                        DenoiseTheme.colors.accentNoise
                    } else {
                        DenoiseTheme.colors.accentSuccess
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.audit_channel_counts, row.totalCount, row.openedCount),
                        style = DenoiseTheme.type.monoMeta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (row.isSuggestedTurnOff) {
                        StatusPill(
                            label = stringResource(R.string.audit_suggested_turn_off),
                            tint = DenoiseTheme.colors.accentNoise
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onTurnOffClick(row.packageName, row.channelId) },
                    shape = RoundedCornerShape(shapes.buttonRadius)
                ) {
                    Text(
                        text = stringResource(R.string.action_turn_off),
                        style = DenoiseTheme.type.labelChip
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = DenoiseTheme.type.labelChip
            )
        },
        shape = RoundedCornerShape(DenoiseTheme.shapes.chipRadius),
        modifier = modifier
    )
}

@Composable
fun StatusPill(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val spacing = DenoiseTheme.spacing
    val shapes = DenoiseTheme.shapes

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(shapes.chipRadius),
        color = tint.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            style = DenoiseTheme.type.labelChip,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs)
        )
    }
}

@Composable
fun PermissionPromptCard(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DenoiseTheme.spacing
    val shapes = DenoiseTheme.shapes

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(shapes.cardRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = stringResource(R.string.permission_title),
                style = DenoiseTheme.type.headlineSection,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.permission_description),
                style = DenoiseTheme.type.bodyPrimary,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.samsung_one_ui_hint),
                style = DenoiseTheme.type.labelChip,
                color = DenoiseTheme.colors.accentProtected
            )
            Spacer(modifier = Modifier.height(spacing.xs))
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(shapes.buttonRadius)
            ) {
                Text(text = stringResource(R.string.permission_grant_button))
            }
        }
    }
}
