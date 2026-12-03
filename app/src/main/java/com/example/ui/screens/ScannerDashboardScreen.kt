package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DeviceTelemetry
import com.example.ui.SecurityUiState
import com.example.ui.components.ConsoleTerminalCard
import com.example.ui.components.SocialFooterBar
import com.example.ui.theme.CyberBg
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberCardElevated
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberGoldContainer
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberRedContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ScannerDashboardScreen(
    uiState: SecurityUiState,
    onRefreshStatus: () -> Unit,
    onStartScan: () -> Unit,
    onOpenClean: () -> Unit,
    onScanFile: () -> Unit,
    onOpenQuarantine: () -> Unit,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onSocialTap: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HeroSecurityBanner(uiState = uiState)

            DeviceStatusCard(
                telemetry = uiState.telemetry,
                onRefresh = onRefreshStatus,
                onOpenDevSettings = {
                    val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                    val fallbackIntent = Intent(Settings.ACTION_SECURITY_SETTINGS)
                    runCatching { context.startActivity(devIntent) }
                        .onFailure { runCatching { context.startActivity(fallbackIntent) } }
                },
            )

            // Dual Action Control Buttons matching the original tool's primary controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onStartScan,
                    enabled = !uiState.isScanning,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("scan_malware_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberBlue,
                        contentColor = Color.White,
                        disabledContainerColor = CyberBlue.copy(alpha = 0.55f),
                        disabledContentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isScanning) {
                            stringResource(R.string.btn_scanning_progress, (uiState.scanProgress * 100).toInt())
                        } else {
                            stringResource(R.string.btn_scan_malware)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onOpenClean,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("clean_malware_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberEmerald,
                        contentColor = Color(0xFF021F10),
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_clean_malware),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Secondary row: File/APK Threat Scanner + Isolated Quarantine Vault shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onScanFile,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_scan_file_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                ) {
                    Text(
                        text = stringResource(R.string.btn_scan_file_or_apk),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onOpenQuarantine,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_open_quarantine_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.quarantinedItems.isNotEmpty()) CyberGold.copy(alpha = 0.65f) else CyberBorder,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (uiState.quarantinedItems.isNotEmpty()) CyberGold else TextSecondary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.nav_quarantine)} (${uiState.quarantinedItems.size})",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            AnimatedVisibility(visible = uiState.isScanning || uiState.hasCompletedScan) {
                ScanMetricsBar(uiState = uiState)
            }

            ConsoleTerminalCard(
                logs = uiState.consoleLogs,
                onCopyLogs = onCopyLogs,
                onClearLogs = onClearLogs,
            )

            SocialFooterBar(onChannelTap = onSocialTap)

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HeroSecurityBanner(uiState: SecurityUiState) {
    val hasHighRisk = uiState.highRiskApps.isNotEmpty() || uiState.telemetry.isRootBinaryDetected
    val hasAttention = uiState.telemetry.hasSecurityAlerts || uiState.cautionApps.isNotEmpty()

    val (badgeText, accentColor, containerColor) = when {
        uiState.isScanning -> Triple(
            stringResource(R.string.hero_badge_scanning),
            CyberBlue,
            CyberCardElevated,
        )
        hasHighRisk -> Triple(
            "${uiState.highRiskApps.size} ហានិភ័យខ្ពស់!",
            CyberRed,
            CyberRedContainer,
        )
        hasAttention -> Triple(
            stringResource(R.string.hero_badge_attention),
            CyberGold,
            CyberGoldContainer,
        )
        else -> Triple(
            stringResource(R.string.hero_badge_protected),
            CyberEmerald,
            CyberEmeraldContainer,
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_rotation",
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        color = CyberCardBg,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_security_hero_1794753510449),
                contentDescription = stringResource(R.string.hero_title_ready),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.65f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                CyberBg.copy(alpha = 0.94f),
                                CyberBg.copy(alpha = 0.72f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = containerColor,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.hero_title_ready),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.hero_desc_ready),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(CyberBg.copy(alpha = 0.8f))
                        .border(2.dp, accentColor.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (hasHighRisk) Icons.Filled.Warning else Icons.Filled.Shield,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .size(34.dp)
                            .then(if (uiState.isScanning) Modifier.rotate(rotation) else Modifier),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceStatusCard(
    telemetry: DeviceTelemetry,
    onRefresh: () -> Unit,
    onOpenDevSettings: () -> Unit,
) {
    val context = LocalContext.current
    val adbColor = if (telemetry.isUsbDebuggingEnabled) CyberRed else CyberEmerald
    val lockColor = if (telemetry.isDeviceLockSecure) CyberEmerald else CyberGold

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CyberCardBg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, CyberBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CyberCardElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhoneAndroid,
                            contentDescription = null,
                            tint = CyberEmerald,
                        )
                    }
                    Column {
                        Text(
                            text = "${stringResource(R.string.device_status_label_prefix)} [${telemetry.brand} ${telemetry.model}]",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Android ${telemetry.androidVersion} (API ${telemetry.sdkInt}) • Patch ${telemetry.securityPatch}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_device_status_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.action_refresh_status),
                        tint = CyberBlue,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = CyberCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, adbColor.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Usb,
                            contentDescription = null,
                            tint = adbColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (telemetry.isUsbDebuggingEnabled) {
                                stringResource(R.string.usb_debug_on)
                            } else {
                                stringResource(R.string.usb_debug_off)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = adbColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    color = CyberCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, lockColor.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (telemetry.isDeviceLockSecure) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = null,
                            tint = lockColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (telemetry.isDeviceLockSecure) {
                                stringResource(R.string.device_lock_on)
                            } else {
                                stringResource(R.string.device_lock_off)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = lockColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (telemetry.isUsbDebuggingEnabled) {
                OutlinedButton(
                    onClick = onOpenDevSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_dev_settings_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberRed.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberRed),
                ) {
                    Text(
                        text = stringResource(R.string.action_open_dev_settings),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val usedStorage = Formatter.formatShortFileSize(
                    context,
                    (telemetry.totalStorageBytes - telemetry.availableStorageBytes).coerceAtLeast(0L),
                )
                val totalStorage = Formatter.formatShortFileSize(context, telemetry.totalStorageBytes)
                ResourceMiniBar(
                    label = "Storage: $usedStorage / $totalStorage",
                    progress = telemetry.usedStorageRatio,
                    accent = CyberBlue,
                    modifier = Modifier.weight(1f),
                )

                val usedRam = Formatter.formatShortFileSize(
                    context,
                    (telemetry.totalRamBytes - telemetry.availableRamBytes).coerceAtLeast(0L),
                )
                val totalRam = Formatter.formatShortFileSize(context, telemetry.totalRamBytes)
                ResourceMiniBar(
                    label = "RAM: $usedRam / $totalRam",
                    progress = telemetry.usedRamRatio,
                    accent = CyberEmerald,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ResourceMiniBar(
    label: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = accent,
            trackColor = CyberCardElevated,
        )
    }
}

@Composable
private fun ScanMetricsBar(uiState: SecurityUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CyberCardBg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, CyberBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (uiState.isScanning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = uiState.currentScanningPackage,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${(uiState.scanProgress * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberEmerald,
                    )
                }
                LinearProgressIndicator(
                    progress = { uiState.scanProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = CyberEmerald,
                    trackColor = CyberCardElevated,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricPill(
                        label = "សរុប (Total)",
                        value = uiState.scannedApps.size.toString(),
                        color = CyberBlue,
                        modifier = Modifier.weight(1f),
                    )
                    MetricPill(
                        label = "ហានិភ័យ (High)",
                        value = uiState.highRiskApps.size.toString(),
                        color = CyberRed,
                        modifier = Modifier.weight(1f),
                    )
                    MetricPill(
                        label = "ប្រុងប្រយ័ត្ន",
                        value = uiState.cautionApps.size.toString(),
                        color = CyberGold,
                        modifier = Modifier.weight(1f),
                    )
                    MetricPill(
                        label = "សុវត្ថិភាព",
                        value = uiState.safeApps.size.toString(),
                        color = CyberEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = CyberCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
