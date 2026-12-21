package com.am17.denoise.ui.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.am17.denoise.R
import com.am17.denoise.classifier.NotificationCategory
import com.am17.denoise.data.NotificationEntity
import com.am17.denoise.ui.components.PermissionPromptCard
import com.am17.denoise.ui.theme.DenoiseTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private object VaultPitch {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF0A0A0A)
    val SurfaceElevated = Color(0xFF171717)
    val Border = Color(0x40FFFFFF)
    val Divider = Color(0xFF1A1A1A)
    val TextPrimary = Color(0xFFFAFAFA)
    val TextMuted = Color(0xFF8A8A8A)
    val Teal = Color(0xFFFFFFFF)
    val TealBg = Color(0xFF1F1F1F)
    val Amber = Color(0xFFF59E0B)
    val AmberBg = Color(0xFF261A08)
    val Blue = Color(0xFF38BDF8)
    val BlueBg = Color(0xFF08202E)
}

private val vaultFilterCategories = listOf(
    NotificationCategory.PROTECTED_MESSAGE,
    NotificationCategory.DEAL_OFFER,
    NotificationCategory.PROMO_SPAM,
    NotificationCategory.REPETITIVE,
    NotificationCategory.PROTECTED_OTP,
    NotificationCategory.PROTECTED_FINANCE,
    NotificationCategory.PROTECTED_CALL_ALARM,
    NotificationCategory.SYSTEM_INFO,
    NotificationCategory.OTHER
)

@Composable
fun VaultScreen(
    uiState: VaultUiState,
    onRequestPermission: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (NotificationCategory?) -> Unit,
    onTurnOffChannel: (packageName: String, channelId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = VaultPitch.Background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "vault_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vault",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = VaultPitch.TextPrimary
                    )
                    Text(
                        text = "${uiState.notifications.size} / ${uiState.totalLoggedCount}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = VaultPitch.TextMuted
                    )
                }
            }

            item(key = "search_bar") {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Search app, title, or text...",
                            fontSize = 13.sp,
                            color = VaultPitch.TextMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = VaultPitch.Surface,
                        unfocusedContainerColor = VaultPitch.Surface,
                        focusedBorderColor = VaultPitch.Teal,
                        unfocusedBorderColor = VaultPitch.Border,
                        focusedTextColor = VaultPitch.TextPrimary,
                        unfocusedTextColor = VaultPitch.TextPrimary,
                        cursorColor = VaultPitch.Teal
                    ),
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            Text(
                                text = "Clear",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.SansSerif,
                                color = VaultPitch.Teal,
                                modifier = Modifier
                                    .clickable { onSearchQueryChange("") }
                                    .padding(end = 12.dp)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!uiState.isListenerEnabled) {
                item(key = "permission_prompt") {
                    PermissionPromptCard(onRequestPermission = onRequestPermission)
                }
            }

            item(key = "category_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    item(key = "chip_all") {
                        VaultFilterPill(
                            label = stringResource(R.string.filter_all),
                            selected = uiState.selectedCategory == null,
                            onClick = { onSelectCategory(null) }
                        )
                    }
                    items(
                        items = vaultFilterCategories,
                        key = { it.name }
                    ) { category ->
                        VaultFilterPill(
                            label = categoryLabel(category),
                            selected = uiState.selectedCategory == category,
                            onClick = {
                                onSelectCategory(
                                    if (uiState.selectedCategory == category) null else category
                                )
                            }
                        )
                    }
                }
            }

            if (uiState.notifications.isEmpty()) {
                item(key = "empty_state") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = VaultPitch.Surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, VaultPitch.Border)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    uiState.searchQuery.isNotBlank() -> "No notifications match your search."
                                    uiState.selectedCategory != null -> "No notifications in this category."
                                    uiState.isListenerEnabled -> "Waiting for incoming notifications."
                                    else -> "Enable Notification Access to start logging."
                                },
                                fontSize = 13.sp,
                                color = VaultPitch.TextMuted
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.notifications,
                    key = { it.id }
                ) { notification ->
                    VaultLogCard(
                        notification = notification,
                        onTurnOffChannel = onTurnOffChannel
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) VaultPitch.TealBg else VaultPitch.Surface)
            .border(
                1.dp,
                if (selected) VaultPitch.Teal.copy(alpha = 0.55f) else VaultPitch.Border,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = FontFamily.SansSerif,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) VaultPitch.Teal else VaultPitch.TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun VaultLogCard(
    notification: NotificationEntity,
    onTurnOffChannel: (packageName: String, channelId: String?) -> Unit
) {
    val timeText = remember(notification.timestamp) {
        formatTimestamp(notification.timestamp)
    }
    val parsedCategory = remember(notification.category) {
        runCatching { NotificationCategory.valueOf(notification.category) }
            .getOrDefault(NotificationCategory.OTHER)
    }
    val (pillColor, pillBg) = VaultPitch.TextPrimary to VaultPitch.SurfaceElevated

    var isExpanded by remember(notification.id) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { isExpanded = !isExpanded },
        color = VaultPitch.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, VaultPitch.Border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.appName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VaultPitch.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = timeText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        color = VaultPitch.TextMuted
                    )
                }

                if (!notification.title.isNullOrBlank()) {
                    Text(
                        text = notification.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = VaultPitch.TextPrimary
                    )
                }

                if (!notification.text.isNullOrBlank()) {
                    Text(
                        text = notification.text,
                        fontSize = 12.sp,
                        color = VaultPitch.TextMuted,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (notification.wokeScreen || notification.wasOpened || notification.wasDismissed) {
                HorizontalDivider(thickness = 1.dp, color = VaultPitch.Divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (notification.wokeScreen) {
                        MetaTag("woke")
                    }
                    if (notification.wasOpened) {
                        MetaTag("opened")
                    } else if (notification.wasDismissed) {
                        MetaTag("dismissed")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaTag(label: String) {
    Text(
        text = label,
        fontSize = 10.sp,
        fontFamily = FontFamily.SansSerif,
        color = VaultPitch.TextMuted,
        maxLines = 1
    )
}

@Composable
private fun categoryLabel(category: NotificationCategory): String {
    return when (category) {
        NotificationCategory.PROTECTED_OTP -> stringResource(R.string.category_otp)
        NotificationCategory.PROTECTED_FINANCE -> stringResource(R.string.category_finance)
        NotificationCategory.PROTECTED_CALL_ALARM -> stringResource(R.string.category_call_alarm)
        NotificationCategory.PROTECTED_MESSAGE -> stringResource(R.string.category_message)
        NotificationCategory.DEAL_OFFER -> stringResource(R.string.category_deal)
        NotificationCategory.PROMO_SPAM -> stringResource(R.string.category_promo)
        NotificationCategory.REPETITIVE -> stringResource(R.string.category_repetitive)
        NotificationCategory.SYSTEM_INFO -> stringResource(R.string.category_system)
        NotificationCategory.OTHER -> stringResource(R.string.category_other)
    }
}

private val vaultTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm")

private fun formatTimestamp(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(vaultTimeFormatter)
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun VaultScreenPreview() {
    DenoiseTheme {
        VaultScreen(
            uiState = VaultUiState(
                isListenerEnabled = true,
                totalLoggedCount = 2,
                notifications = listOf(
                    NotificationEntity(
                        id = 1L,
                        sbnKey = "0|com.example.shop|1|null|100",
                        packageName = "com.example.shop",
                        appName = "Example Shop",
                        channelId = "promos",
                        channelName = "Promotions",
                        title = "Weekend sale",
                        text = "Sample preview item only.",
                        timestamp = 1_760_000_000_000L,
                        hourOfDay = 14,
                        dayOfWeek = 5,
                        category = NotificationCategory.DEAL_OFFER.name,
                        wokeScreen = true
                    )
                )
            ),
            onRequestPermission = {},
            onSearchQueryChange = {},
            onSelectCategory = {},
            onTurnOffChannel = { _, _ -> }
        )
    }
}
