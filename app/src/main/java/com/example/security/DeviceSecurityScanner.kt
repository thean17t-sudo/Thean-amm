package com.example.security

import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.OpenableColumns
import android.provider.Settings
import com.example.model.ApkInspectionResult
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppAudit
import com.example.model.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class DeviceSecurityScanner(private val context: Context) {

    fun collectDeviceTelemetry(): DeviceTelemetry {
        val resolver = context.contentResolver
        val adbEnabled = runCatching {
            Settings.Global.getInt(resolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val devSettingsEnabled = runCatching {
            Settings.Global.getInt(resolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)

        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceSecure = runCatching { keyguardManager?.isDeviceSecure ?: false }.getOrDefault(false)

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalStorage = statFs?.let { it.blockCountLong * it.blockSizeLong } ?: 0L
        val availableStorage = statFs?.let { it.availableBlocksLong * it.blockSizeLong } ?: 0L

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { activityManager?.getMemoryInfo(memInfo) }

        val buildTags = Build.TAGS.orEmpty()
        val isTestKeys = buildTags.contains("test-keys", ignoreCase = true)
        val rootPaths = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
        )
        val hasRootBinary = rootPaths.any { runCatching { File(it).exists() }.getOrDefault(false) }

        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH
        } else {
            "N/A"
        }

        return DeviceTelemetry(
            brand = Build.BRAND.orEmpty().uppercase().ifBlank { "ANDROID" },
            manufacturer = Build.MANUFACTURER.orEmpty().uppercase(),
            model = Build.MODEL.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = securityPatch,
            buildTags = buildTags.ifBlank { "release-keys" },
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
            isUsbDebuggingEnabled = adbEnabled,
            isDeveloperOptionsEnabled = devSettingsEnabled,
            isDeviceLockSecure = isDeviceSecure,
            isTestKeysBuild = isTestKeys,
            isRootBinaryDetected = hasRootBinary,
            totalStorageBytes = totalStorage,
            availableStorageBytes = availableStorage,
            totalRamBytes = memInfo.totalMem,
            availableRamBytes = memInfo.availMem,
        )
    }

    suspend fun scanLauncherApps(
        onProgress: suspend (current: Int, total: Int, packageName: String) -> Unit,
    ): List<InstalledAppAudit> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        }

        val uniquePackages = resolveInfos
            .mapNotNull { it.activityInfo?.packageName }
            .distinct()
            .sorted()

        val total = uniquePackages.size
        val results = mutableListOf<InstalledAppAudit>()

        uniquePackages.forEachIndexed { index, pkgName ->
            onProgress(index + 1, total, pkgName)
            val pkgInfo = getPackageInfoCompat(pm, pkgName) ?: return@forEachIndexed
            val appInfo = pkgInfo.applicationInfo ?: return@forEachIndexed
            val appName = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrDefault(pkgName)
            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val isDebuggable = (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val installerPkg = getInstallerPackageCompat(pm, pkgName)
            val installerSource = SecurityRiskEvaluator.classifyInstaller(installerPkg, isSystemApp)
            val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
            val evaluation = SecurityRiskEvaluator.evaluateApp(
                packageName = pkgName,
                installerSource = installerSource,
                isSystemApp = isSystemApp,
                isDebuggable = isDebuggable,
                targetSdk = appInfo.targetSdkVersion,
                requestedPermissions = permissions,
                selfPackageName = context.packageName,
            )

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }

            results += InstalledAppAudit(
                packageName = pkgName,
                appName = appName,
                versionName = pkgInfo.versionName ?: "1.0",
                versionCode = versionCode,
                installerSource = installerSource,
                installerPackage = installerPkg,
                isSystemApp = isSystemApp,
                isDebuggable = isDebuggable,
                targetSdk = appInfo.targetSdkVersion,
                firstInstallTime = pkgInfo.firstInstallTime,
                lastUpdateTime = pkgInfo.lastUpdateTime,
                requestedPermissions = permissions,
                highRiskPermissions = evaluation.highRiskPermissions,
                riskLevel = evaluation.riskLevel,
                riskReasons = evaluation.reasons,
            )
        }

        results.sortedWith(
            compareBy<InstalledAppAudit> {
                when (it.riskLevel) {
                    RiskLevel.HIGH_RISK -> 0
                    RiskLevel.CAUTION -> 1
                    RiskLevel.SAFE -> 2
                }
            }.thenBy { it.appName.lowercase() },
        )
    }

    suspend fun inspectApkUri(uri: Uri): ApkInspectionResult = withContext(Dispatchers.IO) {
        val fileName = queryDisplayName(uri) ?: "selected_file"
        val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val tempFile = File.createTempFile("inspect_", ".tmp", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext ApkInspectionResult(
                fileName = fileName,
                sourceUri = uri,
                mimeType = mimeType,
                isApkArchive = false,
                packageName = "",
                appLabel = fileName,
                versionName = "",
                versionCode = 0L,
                minSdk = 0,
                targetSdk = 0,
                isDebuggable = false,
                requestedPermissions = emptyList(),
                highRiskPermissions = emptyList(),
                riskLevel = RiskLevel.CAUTION,
                riskReasons = emptyList(),
                errorMessage = "មិនអាចអានឯកសារនេះបានទេ (Unable to open file stream)",
            )

            val fileSize = tempFile.length()
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    tempFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(tempFile.absolutePath, PackageManager.GET_PERMISSIONS)
            }

            if (pkgInfo != null) {
                val appInfo = pkgInfo.applicationInfo?.apply {
                    sourceDir = tempFile.absolutePath
                    publicSourceDir = tempFile.absolutePath
                }
                val label = appInfo?.let {
                    runCatching { pm.getApplicationLabel(it).toString() }.getOrNull()
                } ?: pkgInfo.packageName
                val isDebuggable = appInfo?.let { (it.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0 } ?: false
                val targetSdk = appInfo?.targetSdkVersion ?: 0
                val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    appInfo?.minSdkVersion ?: 0
                } else 0
                val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
                val evaluation = SecurityRiskEvaluator.evaluateApk(
                    isDebuggable = isDebuggable,
                    targetSdk = targetSdk,
                    requestedPermissions = permissions,
                )
                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkgInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    pkgInfo.versionCode.toLong()
                }

                return@withContext ApkInspectionResult(
                    fileName = fileName,
                    sourceUri = uri,
                    mimeType = mimeType,
                    fileSizeBytes = fileSize,
                    isApkArchive = true,
                    packageName = pkgInfo.packageName,
                    appLabel = label,
                    versionName = pkgInfo.versionName ?: "1.0",
                    versionCode = versionCode,
                    minSdk = minSdk,
                    targetSdk = targetSdk,
                    isDebuggable = isDebuggable,
                    requestedPermissions = permissions,
                    highRiskPermissions = evaluation.highRiskPermissions,
                    riskLevel = evaluation.riskLevel,
                    riskReasons = evaluation.reasons,
                )
            }

            // General binary / script threat inspection when selected file is not a valid APK
            val header = ByteArray(16)
            val headerLen = tempFile.inputStream().use { it.read(header) }.coerceAtLeast(0)
            val fileEval = inspectGeneralFileThreat(fileName, header.copyOf(headerLen))

            ApkInspectionResult(
                fileName = fileName,
                sourceUri = uri,
                mimeType = mimeType,
                fileSizeBytes = fileSize,
                isApkArchive = false,
                packageName = "",
                appLabel = fileName,
                versionName = "",
                versionCode = 0L,
                minSdk = 0,
                targetSdk = 0,
                isDebuggable = false,
                requestedPermissions = emptyList(),
                highRiskPermissions = emptyList(),
                riskLevel = fileEval.first,
                riskReasons = fileEval.second,
            )
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun inspectGeneralFileThreat(
        fileName: String,
        headerBytes: ByteArray,
    ): Pair<RiskLevel, List<String>> {
        val lower = fileName.lowercase()
        val reasons = mutableListOf<String>()
        var score = 0

        val highRiskExt = listOf(".apk", ".dex", ".so", ".jar", ".exe", ".bat", ".cmd", ".vbs", ".ps1")
        val scriptExt = listOf(".sh", ".py", ".js", ".html")

        if (highRiskExt.any { lower.endsWith(it) }) {
            score += 4
            reasons += "ប្រភេទឯកសារប្រតិបត្តិការដែលមានហានិភ័យខ្ពស់ (${fileName.substringAfterLast('.', "")})"
        } else if (scriptExt.any { lower.endsWith(it) }) {
            score += 2
            reasons += "ឯកសារ Script ដែលអាចដំណើរការកូដ (${fileName.substringAfterLast('.', "")})"
        }

        val isDexMagic = headerBytes.size >= 4 &&
            headerBytes[0] == 'd'.code.toByte() &&
            headerBytes[1] == 'e'.code.toByte() &&
            headerBytes[2] == 'x'.code.toByte() &&
            headerBytes[3] == '\n'.code.toByte()
        val isElfMagic = headerBytes.size >= 4 &&
            headerBytes[0] == 0x7F.toByte() &&
            headerBytes[1] == 'E'.code.toByte() &&
            headerBytes[2] == 'L'.code.toByte() &&
            headerBytes[3] == 'F'.code.toByte()
        val isMzMagic = headerBytes.size >= 2 &&
            headerBytes[0] == 'M'.code.toByte() &&
            headerBytes[1] == 'Z'.code.toByte()
        val isShebang = headerBytes.size >= 2 &&
            headerBytes[0] == '#'.code.toByte() &&
            headerBytes[1] == '!'.code.toByte()

        if (isDexMagic) {
            score += 5
            reasons += "រកឃើញកូដ Dalvik Executable (DEX binary signature)"
        }
        if (isElfMagic) {
            score += 4
            reasons += "រកឃើញឯកសារប្រតិបត្តិការ Native ELF binary"
        }
        if (isMzMagic) {
            score += 4
            reasons += "រកឃើញឯកសារប្រតិបត្តិការ Windows PE/EXE (MZ header)"
        }
        if (isShebang) {
            score += 3
            reasons += "រកឃើញ Shell Script header (#!)"
        }

        val riskLevel = when {
            score >= 5 -> RiskLevel.HIGH_RISK
            score >= 2 -> RiskLevel.CAUTION
            else -> RiskLevel.SAFE
        }
        if (reasons.isEmpty()) {
            reasons += "មិនរកឃើញហត្ថលេខាប្រតិបត្តិការគ្រោះថ្នាក់ក្នុងឯកសារនេះទេ"
        }
        return riskLevel to reasons
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            }
        }.getOrNull()
    }

    private fun getInstallerPackageCompat(pm: PackageManager, packageName: String): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
    }
}
