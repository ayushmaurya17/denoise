package com.am17.denoise.ui.privacy

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.am17.denoise.R
import com.am17.denoise.data.AnonymizedExportResult
import com.am17.denoise.telemetry.MutedChannelEntry
import com.am17.denoise.ui.theme.DenoiseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object PrivacyPitch {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF0A0D12)
    val SurfaceElevated = Color(0xFF171717)
    val Border = Color(0xFF21262D)
    val Divider = Color(0xFF1A1A1A)
    val TextPrimary = Color(0xFFFAFAFA)
    val TextMuted = Color(0xFF8A8A8A)
    val Teal = Color(0xFFFFFFFF)
    val TealBg = Color(0xFF1F1F1F)
    val Amber = Color(0xFFF59E0B)
    val Red = Color(0xFFEF4444)
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Composable
fun PrivacyScreen(
    isListenerEnabled: Boolean,
    themeMode: ThemeMode,
    totalLoggedCount: Int,
    exportUiState: PrivacyExportUiState,
    telemetryOptIn: Boolean,
    installId: String,
    mutedChannels: List<MutedChannelEntry>,
    onToggleTelemetryOptIn: (Boolean) -> Unit,
    onOpenChannelSettings: (packageName: String, channelId: String?) -> Unit,
    onRemoveMutedChannel: (packageName: String, channelId: String?) -> Unit,
    onRequestPermission: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onPreviewExport: () -> Unit,
    onDismissExportPreview: () -> Unit,
    onClearAllLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var showTelemetryDialog by remember { mutableStateOf(false) }

    val copiedMessage = stringResource(R.string.privacy_export_copied)
    val savedMessage = stringResource(R.string.privacy_export_saved)
    val saveFailedMessage = stringResource(R.string.privacy_export_save_failed)

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val jsonContent = exportUiState.exportResult?.json ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult

        coroutineScope.launch {
            val succeeded = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(jsonContent.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            snackbarHostState.showSnackbar(
                if (succeeded) savedMessage else saveFailedMessage
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PrivacyPitch.Background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "privacy_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Data & Privacy",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrivacyPitch.TextPrimary
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isListenerEnabled) PrivacyPitch.TealBg else PrivacyPitch.SurfaceElevated)
                            .border(
                                1.dp,
                                if (isListenerEnabled) PrivacyPitch.Teal.copy(alpha = 0.4f) else PrivacyPitch.Border,
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isListenerEnabled) PrivacyPitch.Teal else PrivacyPitch.Amber)
                        )
                        Text(
                            text = if (isListenerEnabled) "Active" else "Paused",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isListenerEnabled) PrivacyPitch.Teal else PrivacyPitch.Amber
                        )
                    }
                }
            }

            // Live listener & offline status
            item(key = "listener_status") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrivacyPitch.Surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PrivacyPitch.Border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Offline Local Logger",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrivacyPitch.TextPrimary
                            )
                            Text(
                                text = "Local-first logger · $totalLoggedCount records",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.SansSerif,
                                color = PrivacyPitch.TextMuted
                            )
                        }
                        OutlinedButton(
                            onClick = onRequestPermission,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PrivacyPitch.Border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = PrivacyPitch.SurfaceElevated,
                                contentColor = PrivacyPitch.TextPrimary
                            )
                        ) {
                            Text(
                                text = if (isListenerEnabled) "Settings" else "Grant",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Opt-In Anonymous Telemetry Sync
            item(key = "telemetry_sync") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrivacyPitch.Surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PrivacyPitch.Border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Share Anonymous Telemetry",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrivacyPitch.TextPrimary
                            )
                            Text(
                                text = if (telemetryOptIn) {
                                    "Enabled · syncing daily on Wi-Fi"
                                } else {
                                    "Helps improve spam detection · off by default"
                                },
                                fontSize = 11.sp,
                                color = PrivacyPitch.TextMuted
                            )
                        }
                        if (telemetryOptIn) {
                            OutlinedButton(
                                onClick = { onToggleTelemetryOptIn(false) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, PrivacyPitch.Border),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = PrivacyPitch.SurfaceElevated,
                                    contentColor = PrivacyPitch.TextPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Disable",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Button(
                                onClick = { showTelemetryDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrivacyPitch.Teal,
                                    contentColor = PrivacyPitch.Background
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Enable",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Manage Muted / Turned-Off Channels
            item(key = "manage_muted_channels") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrivacyPitch.Surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PrivacyPitch.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Manage",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrivacyPitch.TextPrimary
                            )
                            Text(
                                text = "Muted or turned-off channels you opened from Audit or Vault.",
                                fontSize = 11.sp,
                                color = PrivacyPitch.TextMuted
                            )
                        }

                        if (mutedChannels.isEmpty()) {
                            Text(
                                text = "No muted channels recorded yet.",
                                fontSize = 12.sp,
                                color = PrivacyPitch.TextMuted
                            )
                        } else {
                            mutedChannels.forEachIndexed { index, entry ->
                                if (index > 0) {
                                    HorizontalDivider(thickness = 1.dp, color = PrivacyPitch.Divider)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = entry.packageName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PrivacyPitch.TextPrimary
                                        )
                                        Text(
                                            text = entry.channelId ?: "All app notifications",
                                            fontSize = 11.sp,
                                            color = PrivacyPitch.TextMuted
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onOpenChannelSettings(entry.packageName, entry.channelId) },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, PrivacyPitch.Border),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Unmute",
                                                fontSize = 11.sp,
                                                color = PrivacyPitch.TextPrimary
                                            )
                                        }
                                        TextButton(
                                            onClick = { onRemoveMutedChannel(entry.packageName, entry.channelId) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Remove",
                                                fontSize = 11.sp,
                                                color = PrivacyPitch.TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export & Import options (multiple actions)
            item(key = "export_import") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrivacyPitch.Surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PrivacyPitch.Border)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Data Transfer",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrivacyPitch.TextPrimary
                            )
                            Text(
                                text = "Anonymized metadata only — personal apps & text stripped.",
                                fontSize = 12.sp,
                                color = PrivacyPitch.TextMuted
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = PrivacyPitch.Divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onPreviewExport,
                                enabled = !exportUiState.isGenerating,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrivacyPitch.Teal,
                                    contentColor = PrivacyPitch.Background
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (exportUiState.isGenerating) "Building…" else "Export JSON",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Theme mode
            item(key = "theme_toggle") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrivacyPitch.Surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PrivacyPitch.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Appearance",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrivacyPitch.TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemePill("System", themeMode == ThemeMode.SYSTEM) {
                                onSelectThemeMode(ThemeMode.SYSTEM)
                            }
                            ThemePill("Light", themeMode == ThemeMode.LIGHT) {
                                onSelectThemeMode(ThemeMode.LIGHT)
                            }
                            ThemePill("Dark", themeMode == ThemeMode.DARK) {
                                onSelectThemeMode(ThemeMode.DARK)
                            }
                        }
                    }
                }
            }

            // Clear local history
            item(key = "clear_logs") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrivacyPitch.Surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PrivacyPitch.Border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Local History",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrivacyPitch.TextPrimary
                            )
                            Text(
                                text = "$totalLoggedCount logged locally",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.SansSerif,
                                color = PrivacyPitch.TextMuted
                            )
                        }
                        OutlinedButton(
                            onClick = onClearAllLogs,
                            enabled = totalLoggedCount > 0,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (totalLoggedCount > 0) PrivacyPitch.Red.copy(alpha = 0.5f) else PrivacyPitch.Border
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = PrivacyPitch.SurfaceElevated,
                                contentColor = if (totalLoggedCount > 0) PrivacyPitch.Red else PrivacyPitch.TextMuted
                            )
                        ) {
                            Text(
                                text = "Clear All",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTelemetryDialog) {
        AlertDialog(
            onDismissRequest = { showTelemetryDialog = false },
            modifier = Modifier.border(1.dp, PrivacyPitch.Border, RoundedCornerShape(16.dp)),
            containerColor = PrivacyPitch.Surface,
            titleContentColor = PrivacyPitch.TextPrimary,
            textContentColor = PrivacyPitch.TextMuted,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Help improve Denoise?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrivacyPitch.TextPrimary
                )
            },
            text = {
                Text(
                    text = "This shares anonymous hardware and notification stats (app counts, timing, and open rates) to help detect noisy apps. No personal messages, titles, OTPs, or contacts are ever shared. Would you like to share?",
                    fontSize = 13.sp,
                    color = PrivacyPitch.TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showTelemetryDialog = false
                        onToggleTelemetryOptIn(true)
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrivacyPitch.Teal,
                        contentColor = PrivacyPitch.Background
                    )
                ) {
                    Text(
                        text = "Yes, Share",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showTelemetryDialog = false }) {
                    Text(
                        text = "Not Now",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = PrivacyPitch.TextMuted
                    )
                }
            }
        )
    }

    val exportResult = exportUiState.exportResult
    if (exportUiState.showPreviewDialog && exportResult != null) {
        ExportPreviewDialog(
            exportResult = exportResult,
            onCopy = {
                clipboardManager.setText(AnnotatedString(exportResult.json))
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(copiedMessage)
                }
            },
            onSaveFile = {
                saveDocumentLauncher.launch(DEFAULT_EXPORT_FILENAME)
            },
            onDismiss = onDismissExportPreview
        )
    }
}

@Composable
private fun ThemePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) PrivacyPitch.TealBg else PrivacyPitch.SurfaceElevated)
            .border(
                1.dp,
                if (selected) PrivacyPitch.Teal.copy(alpha = 0.5f) else PrivacyPitch.Border,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) PrivacyPitch.Teal else PrivacyPitch.TextMuted
        )
    }
}

@Composable
private fun ExportPreviewDialog(
    exportResult: AnonymizedExportResult,
    onCopy: () -> Unit,
    onSaveFile: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PrivacyPitch.Surface,
        titleContentColor = PrivacyPitch.TextPrimary,
        textContentColor = PrivacyPitch.TextMuted,
        shape = RoundedCornerShape(16.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Anonymized Export Preview",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrivacyPitch.TextPrimary
                )
                Text(
                    text = "${exportResult.recordCount} records ready",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.SansSerif,
                    color = PrivacyPitch.Teal
                )
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 320.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PrivacyPitch.Background)
                    .border(1.dp, PrivacyPitch.Border, RoundedCornerShape(8.dp))
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = exportResult.json,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = PrivacyPitch.TextPrimary
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, PrivacyPitch.Border)
                ) {
                    Text("Copy", fontSize = 12.sp, fontFamily = FontFamily.SansSerif, color = PrivacyPitch.TextPrimary)
                }
                Button(
                    onClick = onSaveFile,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrivacyPitch.Teal,
                        contentColor = PrivacyPitch.Background
                    )
                ) {
                    Text("Save File", fontSize = 12.sp, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontSize = 12.sp, fontFamily = FontFamily.SansSerif, color = PrivacyPitch.TextMuted)
            }
        }
    )
}

private const val DEFAULT_EXPORT_FILENAME = "denoise_anonymized_export.json"

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PrivacyScreenPreview() {
    DenoiseTheme {
        PrivacyScreen(
            isListenerEnabled = true,
            themeMode = ThemeMode.DARK,
            totalLoggedCount = 12,
            exportUiState = PrivacyExportUiState(),
            telemetryOptIn = false,
            installId = "",
            mutedChannels = emptyList(),
            onToggleTelemetryOptIn = {},
            onOpenChannelSettings = { _, _ -> },
            onRemoveMutedChannel = { _, _ -> },
            onRequestPermission = {},
            onSelectThemeMode = {},
            onPreviewExport = {},
            onDismissExportPreview = {},
            onClearAllLogs = {}
        )
    }
}
