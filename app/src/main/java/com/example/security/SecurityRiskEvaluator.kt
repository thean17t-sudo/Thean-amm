package com.example.security

import android.Manifest
import com.example.model.InstallerSource
import com.example.model.RiskLevel

object SecurityRiskEvaluator {

    private val HIGH_RISK_PERMISSIONS = setOf(
        Manifest.permission.BIND_ACCESSIBILITY_SERVICE,
        Manifest.permission.SYSTEM_ALERT_WINDOW,
        Manifest.permission.REQUEST_INSTALL_PACKAGES,
        Manifest.permission.SEND_SMS,
        Manifest.permission.READ_SMS,
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.PROCESS_OUTGOING_CALLS,
        Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.CAMERA,
        "android.permission.BIND_DEVICE_ADMIN",
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
        "android.permission.QUERY_ALL_PACKAGES",
    )

    private val CRITICAL_SPYWARE_PERMISSIONS = setOf(
        Manifest.permission.BIND_ACCESSIBILITY_SERVICE,
        Manifest.permission.READ_SMS,
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.SEND_SMS,
        Manifest.permission.REQUEST_INSTALL_PACKAGES,
        "android.permission.BIND_DEVICE_ADMIN",
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
    )

    data class EvaluationResult(
        val highRiskPermissions: List<String>,
        val riskLevel: RiskLevel,
        val reasons: List<String>,
    )

    fun classifyInstaller(installerPackage: String?, isSystemApp: Boolean): InstallerSource {
        return when {
            isSystemApp && installerPackage.isNullOrBlank() -> InstallerSource.SYSTEM_PRELOAD
            installerPackage == "com.android.vending" -> InstallerSource.PLAY_STORE
            installerPackage in setOf(
                "com.sec.android.app.samsungapps",
                "com.xiaomi.market",
                "com.huawei.appmarket",
                "com.oppo.market",
                "com.vivo.appstore",
                "com.amazon.venezia",
            ) -> InstallerSource.OEM_STORE
            else -> InstallerSource.SIDELOADED
        }
    }

    fun evaluateApp(
        packageName: String,
        installerSource: InstallerSource,
        isSystemApp: Boolean,
        isDebuggable: Boolean,
        targetSdk: Int,
        requestedPermissions: List<String>,
        selfPackageName: String? = null,
    ): EvaluationResult {
        val highRiskPerms = requestedPermissions.filter { it in HIGH_RISK_PERMISSIONS }.distinct()
        val criticalPerms = highRiskPerms.filter { it in CRITICAL_SPYWARE_PERMISSIONS }
        val reasons = mutableListOf<String>()
        var score = 0

        if (isDebuggable && packageName != selfPackageName) {
            score += 4
            reasons += "កម្មវិធីបើកមុខងារ Debuggable (FLAG_DEBUGGABLE enabled)"
        }

        if (!isSystemApp && installerSource == InstallerSource.SIDELOADED && packageName != selfPackageName) {
            score += 2
            reasons += "ដំឡើងពីប្រភពខាងក្រៅ Google Play (Sideloaded APK)"
        }

        if (criticalPerms.isNotEmpty() && !isSystemApp) {
            score += if (installerSource == InstallerSource.SIDELOADED) 4 else 2
            val shortNames = criticalPerms.joinToString(", ") { it.substringAfterLast('.') }
            reasons += "ស្នើសុំសិទ្ធិកម្រិតខ្ពស់: $shortNames"
        }

        if (highRiskPerms.size >= 5 && !isSystemApp) {
            score += 2
            reasons += "ស្នើសុំសិទ្ធិរសើបច្រើន (${highRiskPerms.size} sensitive permissions)"
        }

        if (targetSdk in 1..28 && !isSystemApp) {
            score += 1
            reasons += "ប្រើ Target SDK ចាស់ (API $targetSdk < 29)"
        }

        val riskLevel = when {
            score >= 5 -> RiskLevel.HIGH_RISK
            score >= 2 -> RiskLevel.CAUTION
            else -> RiskLevel.SAFE
        }

        if (reasons.isEmpty()) {
            reasons += "មិនមានសញ្ញាហានិភ័យខុសប្រក្រតីទេ (Verified baseline)"
        }

        return EvaluationResult(
            highRiskPermissions = highRiskPerms,
            riskLevel = riskLevel,
            reasons = reasons,
        )
    }

    fun evaluateApk(
        isDebuggable: Boolean,
        targetSdk: Int,
        requestedPermissions: List<String>,
    ): EvaluationResult {
        val highRiskPerms = requestedPermissions.filter { it in HIGH_RISK_PERMISSIONS }.distinct()
        val criticalPerms = highRiskPerms.filter { it in CRITICAL_SPYWARE_PERMISSIONS }
        val reasons = mutableListOf<String>()
        var score = 0

        if (isDebuggable) {
            score += 4
            reasons += "ឯកសារ APK នេះបើកមុខងារ Debuggable"
        }
        if (criticalPerms.isNotEmpty()) {
            score += 4
            val shortNames = criticalPerms.joinToString(", ") { it.substringAfterLast('.') }
            reasons += "ស្នើសុំសិទ្ធិគ្រោះថ្នាក់: $shortNames"
        }
        if (highRiskPerms.size >= 4) {
            score += 2
            reasons += "ស្នើសុំសិទ្ធិរសើប ${highRiskPerms.size} មុខងារ"
        }
        if (targetSdk in 1..28) {
            score += 1
            reasons += "Target SDK ចាស់ (API $targetSdk)"
        }

        val riskLevel = when {
            score >= 5 -> RiskLevel.HIGH_RISK
            score >= 2 -> RiskLevel.CAUTION
            else -> RiskLevel.SAFE
        }

        if (reasons.isEmpty()) {
            reasons += "មិនរកឃើញសិទ្ធិគ្រោះថ្នាក់ខុសប្រក្រតីក្នុង APK នេះទេ"
        }

        return EvaluationResult(
            highRiskPermissions = highRiskPerms,
            riskLevel = riskLevel,
            reasons = reasons,
        )
    }
}
