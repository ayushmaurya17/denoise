package com.am17.denoise.ui.audit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.am17.denoise.R
import com.am17.denoise.data.AuditWindow
import com.am17.denoise.data.AutoRuleSuggestion
import com.am17.denoise.data.ChannelAuditRow
import com.am17.denoise.data.FocusProfile
import com.am17.denoise.data.HourlyNoiseRow
import com.am17.denoise.data.NoiseSummaryRow
import com.am17.denoise.ui.components.PermissionPromptCard
import com.am17.denoise.ui.theme.DenoiseTheme

/**
 * GitHub Pitch Dark OLED telemetry palette for the Audit screen.
 */
private object PitchPalette {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF0A0A0A)
    val SurfaceElevated = Color(0xFF171717)
    val Border = Color(0x40FFFFFF)
    val Divider = Color(0xFF1A1A1A)
    val TextPrimary = Color(0xFFFAFAFA)
    val TextMuted = Color(0xFF8A8A8A)
    val MonoAccent = Color(0xFFFFFFFF)
    val MonoAccentBg = Color(0xFF1F1F1F)

    // Keep graph colors intact as requested
    val Teal = Color(0xFF14B8A6)
    val TealBg = Color(0xFF082420)
    val Purple = Color(0xFFA855F7)
    val Coral = Color(0xFFF43F5E)
    val Amber = Color(0xFFF59E0B)

    // Frequency bento badges
    val Emerald = Color(0xFF10B981)
    val EmeraldBg = Color(0xFF09211A)
    val Yellow = Color(0xFFEAB308)
    val YellowBg = Color(0xFF262006)
    val Orange = Color(0xFFF97316)
    val OrangeBg = Color(0xFF291406)
    val Red = Color(0xFFEF4444)
    val RedBg = Color(0xFF290D0D)
}

@Composable
fun AuditScreen(
    uiState: AuditUiState,
    onSelectWindow: (AuditWindow) -> Unit,
    onRequestPermission: () -> Unit,
    onTurnOffChannel: (packageName: String, channelId: String?) -> Unit,
    onDismissSuggestion: (packageName: String, channelId: String?) -> Unit = { _, _ -> },
    onSelectFocusProfile: (FocusProfile) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val peakRow = uiState.hourlyNoise.maxByOrNull { it.count }
    val peakHourText = if (peakRow != null && peakRow.count > 0) {
        "${peakRow.hourOfDay.toString().padStart(2, '0')}:00"
    } else {
        "--:--"
    }
    val peakSubText = if (peakRow != null && peakRow.count > 0) {
        "${peakRow.count} alerts"
    } else {
        "no peak"
    }

    val hourlyCounts = List(24) { h ->
        uiState.hourlyNoise.firstOrNull { it.hourOfDay == h }?.count?.toFloat() ?: 0f
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PitchPalette.Background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                TelemetryHeader(
                    isLive = uiState.isListenerEnabled,
                    selectedWindow = uiState.selectedWindow,
                    onSelectWindow = onSelectWindow,
                    activeFocusProfile = uiState.activeFocusProfile,
                    onSelectFocusProfile = onSelectFocusProfile
                )
            }

            if (!uiState.isListenerEnabled) {
                item(key = "permission_prompt") {
                    PermissionPromptCard(onRequestPermission = onRequestPermission)
                }
            }

            uiState.topSuggestion?.let { suggestion ->
                item(key = "auto_rule_suggestion") {
                    AutoRuleSuggestionBanner(
                        suggestion = suggestion,
                        onMuteChannel = { onTurnOffChannel(suggestion.packageName, suggestion.channelId) },
                        onDismiss = { onDismissSuggestion(suggestion.packageName, suggestion.channelId) }
                    )
                }
            }

            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BentoKpiCard(
                            label = "TOTAL NOISE",
                            value = uiState.summary.totalCount.toString(),
                            subtitle = "tracked alerts",
                            accent = PitchPalette.Teal,
                            series = hourlyCounts,
                            modifier = Modifier.weight(1f)
                        )
                        BentoKpiCard(
                            label = "OPENED",
                            value = uiState.summary.openedCount.toString(),
                            subtitle = "tapped alerts",
                            accent = PitchPalette.Purple,
                            series = hourlyCounts.reversed(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BentoKpiCard(
                            label = "SCREEN WAKES",
                            value = uiState.summary.wokeScreenCount.toString(),
                            subtitle = "interruptive",
                            accent = PitchPalette.Coral,
                            series = hourlyCounts,
                            modifier = Modifier.weight(1f)
                        )
                        BentoKpiCard(
                            label = "PEAK HOUR",
                            value = peakHourText,
                            subtitle = peakSubText,
                            accent = PitchPalette.Amber,
                            series = hourlyCounts,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "alert_volume_chart") {
                AlertVolumeChartCard(
                    hourlyData = uiState.hourlyNoise,
                    totalCount = uiState.summary.totalCount
                )
            }

            item(key = "channels_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CHANNELS BY FREQUENCY",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = PitchPalette.TextMuted
                    )
                    Text(
                        text = "${uiState.channels.size} active",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = PitchPalette.TextMuted
                    )
                }
            }

            if (uiState.channels.isEmpty()) {
                item(key = "empty_channels") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = PitchPalette.Surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, PitchPalette.Border)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No notifications recorded for this period yet.",
                                fontSize = 13.sp,
                                color = PitchPalette.TextMuted
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.channels,
                    key = { "${it.packageName}|${it.channelId.orEmpty()}" }
                ) { row ->
                    ChannelFrequencyCard(
                        row = row,
                        onTurnOffClick = onTurnOffChannel
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryHeader(
    isLive: Boolean,
    selectedWindow: AuditWindow,
    onSelectWindow: (AuditWindow) -> Unit,
    activeFocusProfile: FocusProfile,
    onSelectFocusProfile: (FocusProfile) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_denoise_logo),
                    contentDescription = "Denoise logo",
                    modifier = Modifier
                        .size(46.dp)
                )

                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(start = 2.dp)
                ) {
                    Text(
                        text = "Denoise",
                        fontSize = 20.sp,
                        lineHeight = 22.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        color = PitchPalette.TextPrimary
                    )
                    Text(
                        text = if (isLive) "LIVE" else "OFFLINE",
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp,
                        color = PitchPalette.TextMuted
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isLive) PitchPalette.MonoAccentBg else PitchPalette.SurfaceElevated)
                    .border(
                        1.dp,
                        if (isLive) PitchPalette.MonoAccent.copy(alpha = 0.35f) else PitchPalette.Border,
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isLive) PitchPalette.MonoAccent else PitchPalette.TextMuted)
                )
                Text(
                    text = if (isLive) "Live" else "Paused",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLive) PitchPalette.MonoAccent else PitchPalette.TextMuted
                )
            }
        }

        // Day / Week toggle
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(PitchPalette.Surface)
                .border(1.dp, PitchPalette.Border, RoundedCornerShape(8.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WindowPill(
                label = "DAY",
                selected = selectedWindow == AuditWindow.DAILY,
                onClick = { onSelectWindow(AuditWindow.DAILY) }
            )
            WindowPill(
                label = "WEEK",
                selected = selectedWindow == AuditWindow.WEEKLY,
                onClick = { onSelectWindow(AuditWindow.WEEKLY) }
            )
        }

        // One-tap Focus Mode Profiles pill bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FocusProfile.entries.forEach { profile ->
                val selected = profile == activeFocusProfile
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) Color(0xFF1F2937) else Color(0xFF0A0D12))
                        .border(
                            width = 1.dp,
                            color = if (selected) PitchPalette.MonoAccent.copy(alpha = 0.55f) else Color(0xFF21262D),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectFocusProfile(profile) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.displayName,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) PitchPalette.TextPrimary else PitchPalette.TextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) PitchPalette.SurfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = if (selected) PitchPalette.TextPrimary else PitchPalette.TextMuted
        )
    }
}

@Composable
private fun AutoRuleSuggestionBanner(
    suggestion: AutoRuleSuggestion,
    onMuteChannel: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF0A0D12),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF21262D))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${suggestion.appName} sent ${suggestion.totalAlerts} alerts this week (${suggestion.openedAlerts} opened).",
                fontSize = 13.sp,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                color = PitchPalette.TextPrimary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onMuteChannel,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF21262D)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PitchPalette.MonoAccent,
                        contentColor = PitchPalette.Background
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = "Mute Channel",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF21262D)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = PitchPalette.TextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = "Dismiss",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoKpiCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    series: List<Float>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = PitchPalette.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, PitchPalette.Border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 0.8.sp,
                color = PitchPalette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 26.sp,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                color = PitchPalette.TextPrimary,
                maxLines = 1
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.SansSerif,
                    color = accent.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                MiniSparkline(
                    series = series,
                    color = accent,
                    modifier = Modifier
                        .size(width = 48.dp, height = 18.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniSparkline(
    series: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (series.size < 2) return@Canvas
        val maxVal = series.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val stepX = size.width / (series.size - 1).toFloat()
        val path = Path()
        series.forEachIndexed { i, v ->
            val x = i * stepX
            val norm = (v / maxVal).coerceIn(0f, 1f)
            val y = size.height - (norm * size.height * 0.85f) - (size.height * 0.08f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun AlertVolumeChartCard(
    hourlyData: List<HourlyNoiseRow>,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    val countByHour = hourlyData.associate { it.hourOfDay to it.count }
    val peakRow = hourlyData.maxByOrNull { it.count }
    val avgPerHour = (totalCount / 24f).toInt()
    val peakBadge = if (peakRow != null && peakRow.count > 0) {
        "${peakRow.hourOfDay.toString().padStart(2, '0')}:00 · ${peakRow.count}"
    } else {
        "00:00 · 0"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PitchPalette.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, PitchPalette.Border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Alert Volume",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PitchPalette.TextPrimary
                    )
                    Text(
                        text = "AVG $avgPerHour/HR · LOCAL LOG",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = 0.8.sp,
                        color = PitchPalette.TextMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PitchPalette.MonoAccentBg)
                        .border(1.dp, PitchPalette.MonoAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = peakBadge,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        color = PitchPalette.MonoAccent
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val maxVal = (hourlyData.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1).toFloat()
                val stepX = size.width / 23f
                val bottomY = size.height - 4.dp.toPx()
                val usableHeight = size.height - 14.dp.toPx()

                val linePath = Path()
                val fillPath = Path()
                var peakPoint: Offset? = null

                for (hour in 0..23) {
                    val count = countByHour[hour] ?: 0
                    val x = hour * stepX
                    val y = bottomY - (count / maxVal) * usableHeight

                    if (hour == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, bottomY)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (peakRow != null && peakRow.count > 0 && hour == peakRow.hourOfDay) {
                        peakPoint = Offset(x, y)
                    }
                }

                fillPath.lineTo(size.width, bottomY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            PitchPalette.MonoAccent.copy(alpha = 0.22f),
                            PitchPalette.MonoAccent.copy(alpha = 0.0f)
                        ),
                        startY = 0f,
                        endY = bottomY
                    )
                )

                drawPath(
                    path = linePath,
                    color = PitchPalette.MonoAccent,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                peakPoint?.let { pt ->
                    drawCircle(
                        color = PitchPalette.Background,
                        radius = 5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = PitchPalette.MonoAccent,
                        radius = 3.2.dp.toPx(),
                        center = pt
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("00", "06", "12", "18", "23").forEach { tick ->
                    Text(
                        text = tick,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = PitchPalette.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelFrequencyCard(
    row: ChannelAuditRow,
    onTurnOffClick: (packageName: String, channelId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val (badgeColor, badgeBg, shouldSuggestMute) = when {
        row.totalCount >= 13 -> Triple(PitchPalette.Red, PitchPalette.RedBg, true)
        row.totalCount >= 6 -> Triple(PitchPalette.Orange, PitchPalette.OrangeBg, true)
        row.totalCount >= 3 -> Triple(PitchPalette.Yellow, PitchPalette.YellowBg, false)
        else -> Triple(PitchPalette.Emerald, PitchPalette.EmeraldBg, false)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PitchPalette.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, PitchPalette.Border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = row.appName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PitchPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = row.channelName ?: row.channelId ?: "General",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = PitchPalette.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg)
                        .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${row.totalCount}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = PitchPalette.Divider)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${row.totalCount} total  ·  ${row.openedCount} opened",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = PitchPalette.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (shouldSuggestMute) {
                        Text(
                            text = "SUGGEST MUTE",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = badgeColor
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onTurnOffClick(row.packageName, row.channelId) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, PitchPalette.Border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PitchPalette.SurfaceElevated,
                        contentColor = PitchPalette.TextPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "Turn Off",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun AuditScreenPreview() {
    DenoiseTheme {
        AuditScreen(
            uiState = AuditUiState(
                selectedWindow = AuditWindow.DAILY,
                isListenerEnabled = true,
                summary = NoiseSummaryRow(
                    totalCount = 53,
                    openedCount = 3,
                    dismissedCount = 41,
                    wokeScreenCount = 8
                ),
                hourlyNoise = listOf(
                    HourlyNoiseRow(0, 1),
                    HourlyNoiseRow(6, 2),
                    HourlyNoiseRow(12, 4),
                    HourlyNoiseRow(18, 9),
                    HourlyNoiseRow(20, 18),
                    HourlyNoiseRow(23, 2)
                ),
                channels = listOf(
                    ChannelAuditRow(
                        packageName = "com.example.shop",
                        appName = "Example Shop",
                        channelId = "promos",
                        channelName = "Promotions",
                        totalCount = 14,
                        openedCount = 0,
                        dismissedCount = 12,
                        wokeScreenCount = 4
                    ),
                    ChannelAuditRow(
                        packageName = "com.example.food",
                        appName = "Example Food",
                        channelId = "deals",
                        channelName = "Offers",
                        totalCount = 7,
                        openedCount = 1,
                        dismissedCount = 5,
                        wokeScreenCount = 2
                    ),
                    ChannelAuditRow(
                        packageName = "com.example.news",
                        appName = "Example News",
                        channelId = "digest",
                        channelName = "Daily Digest",
                        totalCount = 3,
                        openedCount = 2,
                        dismissedCount = 1,
                        wokeScreenCount = 0
                    )
                )
            ),
            onSelectWindow = {},
            onRequestPermission = {},
            onTurnOffChannel = { _, _ -> }
        )
    }
}
