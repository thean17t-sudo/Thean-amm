package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ApkInspectionResult
import com.example.model.InstalledAppAudit
import com.example.model.RiskLevel
import com.example.ui.SecurityUiState
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.RiskBadge
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberCardElevated
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberRedContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDetailBottomSheet(
    app: InstalledAppAudit,
    onQuarantineApp: (InstalledAppAudit) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CyberCardBg,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIconThumbnail(packageName = app.packageName, appName = app.appName)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = app.packageName,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }
                RiskBadge(riskLevel = app.riskLevel)
            }

            Surface(
                color = CyberCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyberBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Version: ${app.versionName} (${app.versionCode}) • Target API ${app.targetSdk}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                    Text(
                        text = "Source: ${app.installerSource.labelKh} (${app.installerPackage ?: "None"})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                    if (app.isDebuggable) {
                        Text(
                            text = "FLAG_DEBUGGABLE = TRUE",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberRed,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ការវិភាគសុវត្ថិភាព (Security Assessment):",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                app.riskReasons.forEach { reason ->
                    Text(
                        text = "• $reason",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (app.riskLevel == RiskLevel.SAFE) CyberEmerald else CyberGold,
                    )
                }
            }

            if (app.requestedPermissions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "សិទ្ធិដែលបានស្នើសុំ (${app.requestedPermissions.size}):",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        app.requestedPermissions.take(24).forEach { perm ->
                            val isHighRisk = perm in app.highRiskPermissions
                            Surface(
                                color = if (isHighRisk) CyberRedContainer else CyberCardElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isHighRisk) CyberRed.copy(alpha = 0.55f) else CyberBorder,
                                ),
                            ) {
                                Text(
                                    text = perm.substringAfterLast('.'),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isHighRisk) CyberRed else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (!app.isSystemApp) {
                Button(
                    onClick = { onQuarantineApp(app) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("quarantine_app_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(imageVector = Icons.Filled.Lock, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.btn_quarantine_and_uninstall))
                }
            }

            OutlinedButton(
                onClick = { openAppInfoSettings(context, app.packageName) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("open_app_info_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberBlue),
            ) {
                Icon(imageVector = Icons.Filled.Settings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.btn_open_app_info))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanRemediationSheet(
    uiState: SecurityUiState,
    onQuarantineApp: (InstalledAppAudit) -> Unit,
    onVerifyClean: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val flaggedApps = uiState.highRiskApps + uiState.cautionApps

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CyberCardBg,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CleaningServices,
                    contentDescription = null,
                    tint = CyberEmerald,
                )
                Text(
                    text = stringResource(R.string.clean_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            }

            if (uiState.telemetry.isUsbDebuggingEnabled) {
                Surface(
                    color = CyberRedContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberRed.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.usb_debug_on),
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberRed,
                            )
                            Text(
                                text = "គួរបិទ USB Debugging ដើម្បីការពារការចូលប្រើតាម ADB",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                                runCatching { context.startActivity(devIntent) }
                            },
                            modifier = Modifier.height(48.dp),
                            border = BorderStroke(1.dp, CyberRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberRed),
                        ) {
                            Text("Settings")
                        }
                    }
                }
            }

            if (flaggedApps.isEmpty() && uiState.hasCompletedScan) {
                Surface(
                    color = CyberCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = CyberEmerald,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = stringResource(R.string.clean_sheet_all_clear),
                            style = MaterialTheme.typography.bodyLarge,
                            color = CyberEmerald,
                        )
                    }
                }
            } else {
                Text(
                    text = "កម្មវិធីដែលត្រូវពិនិត្យ ឬដាក់ដាច់ដោយឡែក (${flaggedApps.size}):",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                )
                flaggedApps.take(15).forEach { app ->
                    Surface(
                        color = CyberCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppIconThumbnail(packageName = app.packageName, appName = app.appName)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.riskReasons.firstOrNull().orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (app.riskLevel == RiskLevel.HIGH_RISK) CyberRed else CyberGold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!app.isSystemApp) {
                                OutlinedButton(
                                    onClick = { onQuarantineApp(app) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("quarantine_clean_app_${app.packageName}"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = stringResource(R.string.btn_move_to_quarantine),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { openAppInfoSettings(context, app.packageName) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("remediate_app_${app.packageName}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CyberRed.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberRed),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteForever,
                                    contentDescription = stringResource(R.string.btn_open_app_info),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = CyberBorder)

            Button(
                onClick = onVerifyClean,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("verify_clean_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberEmerald,
                    contentColor = Color(0xFF021F10),
                ),
            ) {
                Text(
                    text = stringResource(R.string.btn_verify_clean),
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ApkInspectionDialog(
    result: ApkInspectionResult,
    onQuarantineFile: (ApkInspectionResult) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberCardBg,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (result.errorMessage != null || result.riskLevel == RiskLevel.HIGH_RISK) {
                        Icons.Filled.Warning
                    } else {
                        Icons.Filled.VerifiedUser
                    },
                    contentDescription = null,
                    tint = if (result.errorMessage != null || result.riskLevel == RiskLevel.HIGH_RISK) {
                        CyberRed
                    } else {
                        CyberEmerald
                    },
                )
                Text(
                    text = stringResource(R.string.apk_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = result.fileName,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberBlue,
                )
                if (result.errorMessage != null) {
                    Text(
                        text = result.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberRed,
                    )
                } else {
                    RiskBadge(riskLevel = result.riskLevel)
                    if (result.isApkArchive) {
                        Text(
                            text = "${result.appLabel} (${result.packageName})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "v${result.versionName} (${result.versionCode}) • Target SDK ${result.targetSdk}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted,
                        )
                    }
                    result.riskReasons.forEach { reason ->
                        Text(
                            text = "• $reason",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                    }
                    if (result.highRiskPermissions.isNotEmpty()) {
                        Text(
                            text = "Sensitive permissions: ${result.highRiskPermissions.joinToString(", ") { it.substringAfterLast('.') }}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberGold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (result.errorMessage == null && result.sourceUri != null) {
                Button(
                    onClick = { onQuarantineFile(result) },
                    modifier = Modifier.testTag("apk_dialog_quarantine_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.btn_move_to_quarantine))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("apk_dialog_close_button"),
            ) {
                Text(text = stringResource(R.string.btn_close), color = CyberEmerald)
            }
        },
    )
}

fun openAppInfoSettings(context: Context, packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
