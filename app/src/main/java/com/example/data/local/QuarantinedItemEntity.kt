package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quarantined_items")
data class QuarantinedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val packageName: String?,
    val sourceType: String, // "FILE", "APK", "INSTALLED_APP"
    val originalUri: String?,
    val vaultFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val sha256Hash: String,
    val riskLevel: String,
    val riskReason: String,
    val originalSourceRemoved: Boolean,
    val quarantinedAtMillis: Long,
)
