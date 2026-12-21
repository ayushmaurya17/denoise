package com.am17.denoise

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.am17.denoise.service.NotificationPermissionHelper
import com.am17.denoise.telemetry.TelemetryPreferencesStore
import com.am17.denoise.ui.audit.AuditScreen
import com.am17.denoise.ui.audit.AuditViewModel
import com.am17.denoise.ui.privacy.PrivacyScreen
import com.am17.denoise.ui.privacy.PrivacyViewModel
import com.am17.denoise.ui.privacy.ThemeMode
import com.am17.denoise.ui.theme.DenoiseTheme
import com.am17.denoise.ui.vault.VaultScreen
import com.am17.denoise.ui.vault.VaultViewModel

private enum class DenoiseTab(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int
) {
    AUDIT(R.string.nav_audit, R.drawable.ic_nav_audit),
    VAULT(R.string.nav_vault, R.drawable.ic_nav_vault),
    PRIVACY(R.string.nav_privacy, R.drawable.ic_nav_privacy)
}

class MainActivity : ComponentActivity() {

    private val auditViewModel: AuditViewModel by viewModels {
        val container = (application as DenoiseApplication).container
        AuditViewModel.Factory(
            container.notificationRepository,
            container.dismissedSuggestionsStore,
            container.focusProfileStore
        )
    }

    private val vaultViewModel: VaultViewModel by viewModels {
        val repository = (application as DenoiseApplication).container.notificationRepository
        VaultViewModel.Factory(repository)
    }

    private val privacyViewModel: PrivacyViewModel by viewModels {
        val repository = (application as DenoiseApplication).container.notificationRepository
        val telemetryStore = TelemetryPreferencesStore(applicationContext)
        PrivacyViewModel.Factory(repository, telemetryStore)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        val enabled = NotificationPermissionHelper.isListenerEnabled(this@MainActivity)
                        auditViewModel.refreshPermissionStatus(enabled)
                        vaultViewModel.refreshPermissionStatus(enabled)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val auditState by auditViewModel.uiState.collectAsStateWithLifecycle()
            val vaultState by vaultViewModel.uiState.collectAsStateWithLifecycle()
            val privacyExportState by privacyViewModel.exportUiState.collectAsStateWithLifecycle()
            val telemetryOptIn by privacyViewModel.telemetryOptIn.collectAsStateWithLifecycle()
            val installId by privacyViewModel.installId.collectAsStateWithLifecycle()
            val mutedChannels by privacyViewModel.mutedChannels.collectAsStateWithLifecycle()

            var currentTab by rememberSaveable { mutableStateOf(DenoiseTab.AUDIT) }
            var themeMode by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM) }

            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val openListenerSettings = {
                NotificationPermissionHelper.openListenerSettings(this@MainActivity)
            }
            val openChannelSettings: (String, String?) -> Unit = { pkg, channelId ->
                privacyViewModel.recordMutedChannel(pkg, channelId)
                NotificationPermissionHelper.openChannelSettings(this@MainActivity, pkg, channelId)
            }
            val openChannelSettingsWithoutRecording: (String, String?) -> Unit = { pkg, channelId ->
                NotificationPermissionHelper.openChannelSettings(this@MainActivity, pkg, channelId)
            }

            DenoiseTheme(darkTheme = darkTheme) {
                Scaffold(
                    containerColor = Color(0xFF000000),
                    bottomBar = {
                        NavigationBar(
                            containerColor = Color(0xFF000000),
                            contentColor = Color(0xFFF0F6FC)
                        ) {
                            DenoiseTab.entries.forEach { tab ->
                                val label = stringResource(tab.labelRes)
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFFFFFFFF),
                                        selectedTextColor = Color(0xFFFFFFFF),
                                        unselectedIconColor = Color(0xFF8A8A8A),
                                        unselectedTextColor = Color(0xFF8A8A8A),
                                        indicatorColor = Color(0xFF1F1F1F)
                                    ),
                                    icon = {
                                        Icon(
                                            painter = painterResource(tab.iconRes),
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = DenoiseTheme.type.labelChip
                                        )
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())) {
                        when (currentTab) {
                            DenoiseTab.AUDIT -> AuditScreen(
                                uiState = auditState,
                                onSelectWindow = auditViewModel::selectWindow,
                                onSelectFocusProfile = auditViewModel::setFocusProfile,
                                onRequestPermission = openListenerSettings,
                                onTurnOffChannel = openChannelSettings,
                                onDismissSuggestion = auditViewModel::dismissSuggestion
                            )

                            DenoiseTab.VAULT -> VaultScreen(
                                uiState = vaultState,
                                onRequestPermission = openListenerSettings,
                                onSearchQueryChange = vaultViewModel::updateSearchQuery,
                                onSelectCategory = vaultViewModel::selectCategory,
                                onTurnOffChannel = openChannelSettings
                            )

                            DenoiseTab.PRIVACY -> PrivacyScreen(
                                isListenerEnabled = vaultState.isListenerEnabled,
                                themeMode = themeMode,
                                totalLoggedCount = vaultState.totalLoggedCount,
                                exportUiState = privacyExportState,
                                telemetryOptIn = telemetryOptIn,
                                installId = installId,
                                mutedChannels = mutedChannels,
                                onToggleTelemetryOptIn = { enabled ->
                                    privacyViewModel.setTelemetryOptIn(this@MainActivity, enabled)
                                },
                                onOpenChannelSettings = openChannelSettingsWithoutRecording,
                                onRemoveMutedChannel = privacyViewModel::removeMutedChannel,
                                onRequestPermission = openListenerSettings,
                                onSelectThemeMode = { themeMode = it },
                                onPreviewExport = privacyViewModel::generateExportPreview,
                                onDismissExportPreview = privacyViewModel::dismissExportPreview,
                                onClearAllLogs = privacyViewModel::clearAllLogs
                            )
                        }
                    }
                }
            }
        }
    }
}
