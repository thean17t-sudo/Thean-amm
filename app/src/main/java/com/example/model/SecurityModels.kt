package com.example.model

import android.net.Uri

enum class RiskLevel {
    SAFE,
    CAUTION,
    HIGH_RISK,
}

enum class InstallerSource(val labelKh: String, val labelEn: String) {
    PLAY_STORE("Google Play Store", "Play Store"),
    OEM_STORE("ហាងកម្មវិធីផ្លូវការ (OEM)", "Official OEM Store"),
    SYSTEM_PRELOAD("កម្មវិធីប្រព័ន្ធ (System)", "System Preload"),
    SIDELOADED("ដំឡើងក្រៅ Store (Sideloaded)", "Sideloaded / Unknown"),
}

enum class LogLevel {
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
}

enum class QuarantineSourceType {
    FILE,
    APK,
    INSTALLED_APP,
}

data class ConsoleLogEntry(
    val id: Long,
    val timestamp: String,
    val level: LogLevel,
    val message: String,
)

data class DeviceTelemetry(
    val brand: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val securityPatch: String = "",
    val buildTags: String = "",
    val cpuAbi: String = "",
    val isUsbDebuggingEnabled: Boolean = false,
    val isDeveloperOptionsEnabled: Boolean = false,
    val isDeviceLockSecure: Boolean = false,
    val isTestKeysBuild: Boolean = false,
    val isRootBinaryDetected: Boolean = false,
    val totalStorageBytes: Long = 0L,
    val availableStorageBytes: Long = 0L,
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
) {
    val usedStorageRatio: Float
        get() = if (totalStorageBytes > 0L) {
            ((totalStorageBytes - availableStorageBytes).toFloat() / totalStorageBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val usedRamRatio: Float
        get() = if (totalRamBytes > 0L) {
            ((totalRamBytes - availableRamBytes).toFloat() / totalRamBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val hasSecurityAlerts: Boolean
        get() = isUsbDebuggingEnabled || !isDeviceLockSecure || isRootBinaryDetected || isTestKeysBuild
}

data class InstalledAppAudit(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val installerSource: InstallerSource,
    val installerPackage: String?,
    val isSystemApp: Boolean,
    val isDebuggable: Boolean,
    val targetSdk: Int,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val requestedPermissions: List<String>,
    val highRiskPermissions: List<String>,
    val riskLevel: RiskLevel,
    val riskReasons: List<String>,
)

data class ApkInspectionResult(
    val fileName: String,
    val sourceUri: Uri? = null,
    val mimeType: String = "application/octet-stream",
    val fileSizeBytes: Long = 0L,
    val isApkArchive: Boolean = true,
    val packageName: String,
    val appLabel: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val isDebuggable: Boolean,
    val requestedPermissions: List<String>,
    val highRiskPermissions: List<String>,
    val riskLevel: RiskLevel,
    val riskReasons: List<String>,
    val errorMessage: String? = null,
)
