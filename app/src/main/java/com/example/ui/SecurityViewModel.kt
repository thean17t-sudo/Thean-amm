package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.QuarantinedItemEntity
import com.example.data.local.ScanHistoryEntity
import com.example.model.ApkInspectionResult
import com.example.model.ConsoleLogEntry
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppAudit
import com.example.model.InstallerSource
import com.example.model.LogLevel
import com.example.model.QuarantineSourceType
import com.example.model.RiskLevel
import com.example.security.DeviceSecurityScanner
import com.example.security.QuarantineManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class AppFilter(val labelRes: String) {
    ALL("All"),
    FLAGGED("Flagged"),
    SIDELOADED("Sideloaded"),
    VERIFIED("Verified"),
}

data class SecurityUiState(
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val isScanning: Boolean = false,
    val scanProgress: Float = 0f,
    val currentScanningPackage: String = "",
    val scannedApps: List<InstalledAppAudit> = emptyList(),
    val hasCompletedScan: Boolean = false,
    val consoleLogs: List<ConsoleLogEntry> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: AppFilter = AppFilter.ALL,
    val selectedApp: InstalledAppAudit? = null,
    val showCleanSheet: Boolean = false,
    val apkInspection: ApkInspectionResult? = null,
    val isInspectingApk: Boolean = false,
    val scanHistory: List<ScanHistoryEntity> = emptyList(),
    val quarantinedItems: List<QuarantinedItemEntity> = emptyList(),
    val selectedQuarantineItem: QuarantinedItemEntity? = null,
    val pendingRestoreItem: QuarantinedItemEntity? = null,
    val statusBannerMessage: String? = null,
) {
    val highRiskApps: List<InstalledAppAudit>
        get() = scannedApps.filter { it.riskLevel == RiskLevel.HIGH_RISK }

    val cautionApps: List<InstalledAppAudit>
        get() = scannedApps.filter { it.riskLevel == RiskLevel.CAUTION }

    val safeApps: List<InstalledAppAudit>
        get() = scannedApps.filter { it.riskLevel == RiskLevel.SAFE }

    val filteredApps: List<InstalledAppAudit>
        get() {
            val base = when (activeFilter) {
                AppFilter.ALL -> scannedApps
                AppFilter.FLAGGED -> scannedApps.filter { it.riskLevel != RiskLevel.SAFE }
                AppFilter.SIDELOADED -> scannedApps.filter {
                    !it.isSystemApp && it.installerSource == InstallerSource.SIDELOADED
                }
                AppFilter.VERIFIED -> scannedApps.filter { it.riskLevel == RiskLevel.SAFE }
            }
            val query = searchQuery.trim().lowercase()
            return if (query.isEmpty()) base else {
                base.filter {
                    it.appName.lowercase().contains(query) ||
                        it.packageName.lowercase().contains(query)
                }
            }
        }
}

class SecurityViewModel(application: Application) : AndroidViewModel(application) {

    private val scanner = DeviceSecurityScanner(application)
    private val quarantineManager = QuarantineManager(application)
    private val db = AppDatabase.getInstance(application)
    private val historyDao = db.scanHistoryDao()
    private val quarantineDao = db.quarantinedItemDao()
    private val logIdCounter = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _uiState = MutableStateFlow(SecurityUiState())
    val uiState: StateFlow<SecurityUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            historyDao.observeHistory().collect { history ->
                _uiState.update { it.copy(scanHistory = history) }
            }
        }
        viewModelScope.launch {
            quarantineDao.observeAll().collect { items ->
                _uiState.update { it.copy(quarantinedItems = items) }
            }
        }
        refreshDeviceStatus(initial = true)
    }

    fun refreshDeviceStatus(initial: Boolean = false) {
        val telemetry = scanner.collectDeviceTelemetry()
        _uiState.update { it.copy(telemetry = telemetry) }

        if (initial) {
            appendLog(LogLevel.INFO, "THEAN SHIELD v1.0 — ប្រព័ន្ធត្រួតពិនិត្យសុវត្ថិភាព Android")
        }
        appendLog(
            LogLevel.SUCCESS,
            "[+] រកឃើញឧបករណ៍: [${telemetry.brand} ${telemetry.model}] (Android ${telemetry.androidVersion} / API ${telemetry.sdkInt})",
        )
        if (telemetry.isUsbDebuggingEnabled) {
            appendLog(
                LogLevel.WARNING,
                "[!] USB Debugging កំពុងបើក (Enabled) — គួរបិទពេលមិនប្រើប្រាស់ដើម្បីសុវត្ថិភាព",
            )
        } else {
            appendLog(
                LogLevel.SUCCESS,
                "[+] USB Debugging: បានបិទ (Secured)",
            )
        }
        if (!telemetry.isDeviceLockSecure) {
            appendLog(
                LogLevel.WARNING,
                "[!] ទូរសព្ទមិនទាន់មាន PIN/Pattern/Biometric Lock ទេ",
            )
        }
        if (telemetry.isRootBinaryDetected || telemetry.isTestKeysBuild) {
            appendLog(
                LogLevel.ERROR,
                "[-] រកឃើញសញ្ញា Root ឬ Test-Keys Build (${telemetry.buildTags})",
            )
        }
    }

    fun startSecurityScan() {
        if (_uiState.value.isScanning) return
        viewModelScope.launch {
            val telemetry = scanner.collectDeviceTelemetry()
            _uiState.update {
                it.copy(
                    telemetry = telemetry,
                    isScanning = true,
                    scanProgress = 0.02f,
                    currentScanningPackage = "Initializing...",
                )
            }
            appendLog(LogLevel.INFO, "────────────────────────────────────────")
            appendLog(LogLevel.INFO, "🔍 កំពុងចាប់ផ្តើមស្វែងរកមេរោគ និងត្រួតពិនិត្យកម្មវិធី (Scan)...")

            val apps = scanner.scanLauncherApps { current, total, pkgName ->
                val progress = if (total > 0) current.toFloat() / total.toFloat() else 1f
                _uiState.update {
                    it.copy(
                        scanProgress = progress,
                        currentScanningPackage = pkgName,
                    )
                }
                if (current == 1 || current % 8 == 0 || current == total) {
                    appendLog(LogLevel.INFO, "[*] កំពុងវិភាគ ($current/$total): $pkgName")
                }
                delay(18L)
            }

            val highRisk = apps.filter { it.riskLevel == RiskLevel.HIGH_RISK }
            val caution = apps.filter { it.riskLevel == RiskLevel.CAUTION }
            val safe = apps.filter { it.riskLevel == RiskLevel.SAFE }

            highRisk.forEach { app ->
                appendLog(
                    LogLevel.ERROR,
                    "[-] ហានិភ័យខ្ពស់: ${app.appName} (${app.packageName}) — ${app.riskReasons.firstOrNull().orEmpty()}",
                )
            }
            caution.take(6).forEach { app ->
                appendLog(
                    LogLevel.WARNING,
                    "[!] គួរប្រុងប្រយ័ត្ន: ${app.appName} (${app.packageName}) — ${app.riskReasons.firstOrNull().orEmpty()}",
                )
            }
            if (caution.size > 6) {
                appendLog(
                    LogLevel.WARNING,
                    "[!] និងកម្មវិធីគួរប្រុងប្រយ័ត្នចំនួន ${caution.size - 6} ទៀត...",
                )
            }

            val summary = if (highRisk.isEmpty()) {
                "[+] ស្កេនចប់ជោគជ័យ! សរុប ${apps.size} កម្មវិធី | ហានិភ័យខ្ពស់: 0 | ប្រុងប្រយ័ត្ន: ${caution.size} | សុវត្ថិភាព: ${safe.size}"
            } else {
                "[-] រកឃើញកម្មវិធីហានិភ័យខ្ពស់ ${highRisk.size}! សូមចុច 'លុបមេរោគចេញ (Clean)' ឬដាក់ក្នុងតំបន់ដាច់ដោយឡែក"
            }
            appendLog(if (highRisk.isEmpty()) LogLevel.SUCCESS else LogLevel.ERROR, summary)

            historyDao.insert(
                ScanHistoryEntity(
                    timestampMillis = System.currentTimeMillis(),
                    deviceLabel = "${telemetry.brand} ${telemetry.model}",
                    usbDebuggingEnabled = telemetry.isUsbDebuggingEnabled,
                    totalAppsScanned = apps.size,
                    highRiskCount = highRisk.size,
                    cautionCount = caution.size,
                    safeCount = safe.size,
                    summaryMessage = summary,
                ),
            )

            _uiState.update {
                it.copy(
                    isScanning = false,
                    scanProgress = 1f,
                    currentScanningPackage = "",
                    scannedApps = apps,
                    hasCompletedScan = true,
                )
            }
        }
    }

    fun openCleanSheet() {
        val state = _uiState.value
        appendLog(LogLevel.INFO, "⭕️ បើកមជ្ឈមណ្ឌលសម្អាត និងដោះស្រាយហានិភ័យ (Clean Malware)...")
        if (!state.hasCompletedScan) {
            appendLog(LogLevel.WARNING, "[!] មិនទាន់បានស្កេននៅឡើយទេ — កំពុងចាប់ផ្តើមស្កេនដោយស្វ័យប្រវត្តិ...")
            startSecurityScan()
        }
        _uiState.update { it.copy(showCleanSheet = true) }
    }

    fun dismissCleanSheet() {
        _uiState.update { it.copy(showCleanSheet = false) }
    }

    fun verifyCleanRemediation() {
        viewModelScope.launch {
            _uiState.update { it.copy(showCleanSheet = false) }
            appendLog(LogLevel.INFO, "[*] កំពុងផ្ទៀងផ្ទាត់ស្ថានភាពប្រព័ន្ធឡើងវិញ...")
            startSecurityScan()
        }
    }

    fun inspectApkFile(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isInspectingApk = true) }
            appendLog(LogLevel.INFO, "[*] កំពុងស្កេនឯកសារ / APK ពីឧបករណ៍...")
            val result = scanner.inspectApkUri(uri)
            if (result.errorMessage != null) {
                appendLog(LogLevel.ERROR, "[-] ${result.errorMessage}")
            } else {
                val lvl = when (result.riskLevel) {
                    RiskLevel.HIGH_RISK -> LogLevel.ERROR
                    RiskLevel.CAUTION -> LogLevel.WARNING
                    RiskLevel.SAFE -> LogLevel.SUCCESS
                }
                val prefix = if (result.isApkArchive) "[APK]" else "[FILE]"
                val idPart = if (result.packageName.isNotBlank()) " (${result.packageName})" else ""
                appendLog(
                    lvl,
                    "$prefix ${result.appLabel}$idPart — ${result.riskReasons.firstOrNull().orEmpty()}",
                )
            }
            _uiState.update {
                it.copy(
                    isInspectingApk = false,
                    apkInspection = result,
                )
            }
        }
    }

    fun quarantineInspectedFile(result: ApkInspectionResult) {
        val uri = result.sourceUri ?: return
        viewModelScope.launch {
            appendLog(LogLevel.INFO, "[*] កំពុងបញ្ជូន ${result.fileName} ទៅតំបន់ដាច់ដោយឡែក (Quarantine Vault)...")
            val outcome = quarantineManager.quarantineUri(
                uri = uri,
                displayName = result.fileName,
                mimeType = result.mimeType,
                packageName = result.packageName.ifBlank { null },
                sourceType = if (result.isApkArchive) QuarantineSourceType.APK else QuarantineSourceType.FILE,
                riskLevel = result.riskLevel,
                riskReason = result.riskReasons.firstOrNull() ?: "Quarantined by user after scan",
            )
            outcome.onSuccess { entity ->
                quarantineDao.insert(entity)
                val movedLabel = if (entity.originalSourceRemoved) {
                    "បានផ្លាស់ទីឯកសារដើម និងដាក់ដាច់ដោយឡែកជោគជ័យ"
                } else {
                    "បានដាក់ចម្លងដាច់ដោយឡែកក្នុងតំបន់ឯកជន (.qvault)"
                }
                appendLog(
                    LogLevel.SUCCESS,
                    "[+] Quarantine: ${entity.displayName} | SHA-256: ${entity.sha256Hash.take(12)}... ($movedLabel)",
                )
                _uiState.update {
                    it.copy(
                        apkInspection = null,
                        statusBannerMessage = movedLabel,
                    )
                }
            }.onFailure { err ->
                appendLog(LogLevel.ERROR, "[-] Quarantine បរាជ័យ: ${err.message}")
                _uiState.update { it.copy(statusBannerMessage = err.message) }
            }
        }
    }

    fun quarantineInstalledApp(
        app: InstalledAppAudit,
        onReadyToUninstall: (String) -> Unit,
    ) {
        viewModelScope.launch {
            appendLog(LogLevel.INFO, "[*] កំពុងដាក់ ${app.appName} (${app.packageName}) ក្នុងតំបន់ដាច់ដោយឡែក...")
            val outcome = quarantineManager.quarantineInstalledAppApk(app)
            outcome.onSuccess { entity ->
                quarantineDao.insert(entity)
                appendLog(
                    LogLevel.SUCCESS,
                    "[+] បានដាក់ APK របស់ ${app.appName} ក្នុង Quarantine Vault (${entity.sha256Hash.take(12)}...) — បើក App Info ដើម្បីលុបកម្មវិធី",
                )
                _uiState.update {
                    it.copy(
                        selectedApp = null,
                        statusBannerMessage = "បានដាក់ក្នុងតំបន់ដាច់ដោយឡែក • សូមចុច Uninstall ក្នុង App Info",
                    )
                }
                onReadyToUninstall(app.packageName)
            }.onFailure { err ->
                appendLog(LogLevel.ERROR, "[-] មិនអាចដាក់កម្មវិធីក្នុង Quarantine: ${err.message}")
                _uiState.update { it.copy(statusBannerMessage = err.message) }
            }
        }
    }

    fun requestRestoreItem(item: QuarantinedItemEntity) {
        _uiState.update { it.copy(pendingRestoreItem = item) }
    }

    fun cancelRestoreRequest() {
        _uiState.update { it.copy(pendingRestoreItem = null) }
    }

    fun completeRestoreToUri(destinationUri: Uri) {
        val item = _uiState.value.pendingRestoreItem ?: return
        viewModelScope.launch {
            val outcome = quarantineManager.restoreToUri(item, destinationUri)
            outcome.onSuccess {
                quarantineDao.delete(item)
                appendLog(
                    LogLevel.SUCCESS,
                    "[+] បានស្តារ '${item.displayName}' ចេញពីតំបន់ដាច់ដោយឡែករួចរាល់",
                )
                _uiState.update {
                    it.copy(
                        pendingRestoreItem = null,
                        selectedQuarantineItem = null,
                        statusBannerMessage = "បានស្តារ '${item.displayName}' រួចរាល់",
                    )
                }
            }.onFailure { err ->
                appendLog(LogLevel.ERROR, "[-] ការស្តារបរាជ័យ: ${err.message}")
                _uiState.update {
                    it.copy(
                        pendingRestoreItem = null,
                        statusBannerMessage = err.message,
                    )
                }
            }
        }
    }

    fun deleteQuarantinedItem(item: QuarantinedItemEntity) {
        viewModelScope.launch {
            val outcome = quarantineManager.deletePermanently(item)
            outcome.onSuccess {
                quarantineDao.delete(item)
                appendLog(
                    LogLevel.WARNING,
                    "[-] បានលុប '${item.displayName}' ចេញពីតំបន់ដាច់ដោយឡែកជាអចិន្ត្រៃយ៍",
                )
                _uiState.update {
                    it.copy(
                        selectedQuarantineItem = null,
                        statusBannerMessage = "បានលុប '${item.displayName}' ជាអចិន្ត្រៃយ៍",
                    )
                }
            }.onFailure { err ->
                appendLog(LogLevel.ERROR, "[-] ការលុបបរាជ័យ: ${err.message}")
                _uiState.update { it.copy(statusBannerMessage = err.message) }
            }
        }
    }

    fun selectQuarantineItem(item: QuarantinedItemEntity?) {
        _uiState.update { it.copy(selectedQuarantineItem = item) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun dismissApkInspection() {
        _uiState.update { it.copy(apkInspection = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateFilter(filter: AppFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun selectApp(app: InstalledAppAudit?) {
        _uiState.update { it.copy(selectedApp = app) }
    }

    fun clearConsoleLogs() {
        _uiState.update { it.copy(consoleLogs = emptyList()) }
        appendLog(LogLevel.INFO, "[*] បានសម្អាត Console Log រួចរាល់")
    }

    fun clearScanHistory() {
        viewModelScope.launch {
            historyDao.clearAll()
            appendLog(LogLevel.INFO, "[*] បានសម្អាតប្រវត្តិស្កេនរួចរាល់")
        }
    }

    fun exportConsoleText(): String {
        return _uiState.value.consoleLogs.joinToString("\n") { "[${it.timestamp}] ${it.message}" }
    }

    private fun appendLog(level: LogLevel, message: String) {
        val entry = ConsoleLogEntry(
            id = logIdCounter.getAndIncrement(),
            timestamp = timeFormat.format(Date()),
            level = level,
            message = message,
        )
        _uiState.update { state ->
            val updated = (state.consoleLogs + entry).takeLast(250)
            state.copy(consoleLogs = updated)
        }
    }
}
