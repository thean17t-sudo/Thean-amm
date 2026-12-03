package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val deviceLabel: String,
    val usbDebuggingEnabled: Boolean,
    val totalAppsScanned: Int,
    val highRiskCount: Int,
    val cautionCount: Int,
    val safeCount: Int,
    val summaryMessage: String,
)
