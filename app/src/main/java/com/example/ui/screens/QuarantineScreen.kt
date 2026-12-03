package com.example.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.QuarantinedItemEntity
import com.example.model.RiskLevel
import com.example.ui.SecurityUiState
import com.example.ui.components.RiskBadge
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberCardElevated
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberRedContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QuarantineScreen(
    uiState: SecurityUiState,
    onSelectItem: (QuarantinedItemEntity?) -> Unit,
    onRestoreItem: (QuarantinedItemEntity) -> Unit,
    onDeleteItem: (QuarantinedItemEntity) -> Unit,
    onScanFileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    var itemPendingDelete by remember { mutableStateOf<QuarantinedItemEntity?>(null) }

    val totalBytes = remember(uiState.quarantinedItems) {
        uiState.quarantinedItems.sumOf { it.fileSizeBytes }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.quarantine_screen_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onScanFileClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("quarantine_scan_file_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberBlue,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.btn_scan_file_or_apk),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Vault isolation guarantee banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CyberEmeraldContainer.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = CyberEmerald,
                        modifier = Modifier.size(26.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.quarantine_vault_badge),
                            style = MaterialTheme.typography.titleSmall,
                            color = CyberEmerald,
                        )
                        Text(
                            text = "Items: ${uiState.quarantinedItems.size} • Vault Size: ${Formatter.formatShortFileSize(context, totalBytes)} • Non-executable (.qvault)",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }

            if (uiState.quarantinedItems.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CyberCardBg,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, CyberBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = CyberEmerald,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = stringResource(R.string.quarantine_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.quarantine_empty_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(uiState.quarantinedItems, key = { it.id }) { item ->
                        QuarantinedItemCard(
                            item = item,
                            formattedTime = dateFormat.format(Date(item.quarantinedAtMillis)),
                            formattedSize = Formatter.formatShortFileSize(context, item.fileSizeBytes),
                            onClick = { onSelectItem(item) },
                            onRestoreClick = { onRestoreItem(item) },
                            onDeleteClick = { itemPendingDelete = item },
                        )
                    }
                }
            }
        }
    }

    uiState.selectedQuarantineItem?.let { selected ->
        QuarantineDetailSheet(
            item = selected,
            formattedTime = dateFormat.format(Date(selected.quarantinedAtMillis)),
            formattedSize = Formatter.formatShortFileSize(context, selected.fileSizeBytes),
            onRestore = { onRestoreItem(selected) },
            onDelete = { itemPendingDelete = selected },
            onDismiss = { onSelectItem(null) },
        )
    }

    itemPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            containerColor = CyberCardBg,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.quarantine_delete_confirm_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.quarantine_delete_confirm_msg, target.displayName),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItem(target)
                        itemPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_quarantine_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(stringResource(R.string.btn_delete_forever))
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text(stringResource(R.string.btn_close), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun QuarantinedItemCard(
    item: QuarantinedItemEntity,
    formattedTime: String,
    formattedSize: String,
    onClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val parsedRisk = runCatching { RiskLevel.valueOf(item.riskLevel) }.getOrDefault(RiskLevel.CAUTION)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("quarantine_card_${item.id}"),
        color = CyberCardBg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, CyberBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = CyberRedContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.FolderOff,
                            contentDescription = null,
                            tint = CyberRed,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.sourceType} • $formattedSize • $formattedTime",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                RiskBadge(riskLevel = parsedRisk)
            }

            Text(
                text = item.riskReason,
                style = MaterialTheme.typography.bodyMedium,
                color = CyberGold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = "SHA-256: ${item.sha256Hash.take(24)}...",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onRestoreClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("restore_quarantine_button_${item.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberBlue),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.btn_restore_item))
                }

                OutlinedButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("delete_quarantine_button_${item.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberRed.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberRed),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.btn_delete_forever))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuarantineDetailSheet(
    item: QuarantinedItemEntity,
    formattedTime: String,
    formattedSize: String,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parsedRisk = runCatching { RiskLevel.valueOf(item.riskLevel) }.getOrDefault(RiskLevel.CAUTION)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CyberCardBg,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                RiskBadge(riskLevel = parsedRisk)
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
                        text = "Vault Container: ${item.vaultFileName}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberEmerald,
                    )
                    item.packageName?.let {
                        Text(
                            text = "Package: $it",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                    Text(
                        text = "Size: $formattedSize • Quarantined: $formattedTime",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                    Text(
                        text = "SHA-256: ${item.sha256Hash}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                    Text(
                        text = if (item.originalSourceRemoved) {
                            "Original source file removed from storage"
                        } else {
                            "Isolated copy secured inside private app vault"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberGold,
                    )
                }
            }

            Text(
                text = item.riskReason,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onRestore,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberBlue,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(text = stringResource(R.string.btn_restore_item), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onDelete,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(text = stringResource(R.string.btn_delete_forever), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
