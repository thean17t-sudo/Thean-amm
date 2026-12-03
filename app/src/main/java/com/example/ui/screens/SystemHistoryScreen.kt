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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ScanHistoryEntity
import com.example.model.DeviceTelemetry
import com.example.ui.SecurityUiState
import com.example.ui.components.SocialFooterBar
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberCardElevated
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SystemHistoryScreen(
    uiState: SecurityUiState,
    onClearHistory: () -> Unit,
    onSocialTap: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HardwareAuditCard(telemetry = uiState.telemetry)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = CyberBlue,
                        )
                        Text(
                            text = stringResource(R.string.scan_history_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    if (uiState.scanHistory.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearHistory,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("clear_history_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CyberBorder),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = TextSecondary,
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.btn_clear_history),
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            if (uiState.scanHistory.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = CyberCardBg,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CyberBorder),
                    ) {
                        Text(
                            text = stringResource(R.string.empty_history_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            } else {
                items(uiState.scanHistory, key = { it.id }) { entry ->
                    HistoryItemCard(
                        entry = entry,
                        formattedTime = dateFormat.format(Date(entry.timestampMillis)),
                    )
                }
            }

            item {
                SocialFooterBar(onChannelTap = onSocialTap)
            }
        }
    }
}

@Composable
private fun HardwareAuditCard(telemetry: DeviceTelemetry) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CyberCardBg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, CyberBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Memory,
                    contentDescription = null,
                    tint = CyberEmerald,
                )
                Text(
                    text = stringResource(R.string.system_audit_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }

            AuditRow(label = "Brand / Model", value = "${telemetry.brand} ${telemetry.model}", ok = true)
            AuditRow(
                label = "Android / Patch",
                value = "Android ${telemetry.androidVersion} (${telemetry.securityPatch})",
                ok = true,
            )
            AuditRow(label = "CPU ABI / Tags", value = "${telemetry.cpuAbi} • ${telemetry.buildTags}", ok = !telemetry.isTestKeysBuild)
            AuditRow(
                label = "USB Debugging (ADB)",
                value = if (telemetry.isUsbDebuggingEnabled) "Enabled (Warning)" else "Disabled (Safe)",
                ok = !telemetry.isUsbDebuggingEnabled,
            )
            AuditRow(
                label = "Screen Lock Security",
                value = if (telemetry.isDeviceLockSecure) "Protected" else "Not Set",
                ok = telemetry.isDeviceLockSecure,
            )
            AuditRow(
                label = "Root / su Binary Check",
                value = if (telemetry.isRootBinaryDetected) "Detected" else "Clean",
                ok = !telemetry.isRootBinaryDetected,
            )
        }
    }
}

@Composable
private fun AuditRow(
    label: String,
    value: String,
    ok: Boolean,
) {
    Surface(
        color = CyberCardElevated,
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.weight(0.46f),
            )
            Row(
                modifier = Modifier.weight(0.54f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = value,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (ok) TextPrimary else CyberGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.size(6.dp))
                Icon(
                    imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (ok) CyberEmerald else CyberGold,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    entry: ScanHistoryEntity,
    formattedTime: String,
) {
    val accent: Color = when {
        entry.highRiskCount > 0 -> CyberRed
        entry.cautionCount > 0 -> CyberGold
        else -> CyberEmerald
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CyberCardBg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entry.deviceLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = formattedTime,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            Text(
                text = "Scanned: ${entry.totalAppsScanned} • High Risk: ${entry.highRiskCount} • Caution: ${entry.cautionCount} • Safe: ${entry.safeCount}",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
            Text(
                text = entry.summaryMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
