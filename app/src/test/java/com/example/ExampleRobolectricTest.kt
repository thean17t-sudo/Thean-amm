package com.example

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.model.InstallerSource
import com.example.model.QuarantineSourceType
import com.example.model.RiskLevel
import com.example.security.QuarantineManager
import com.example.security.SecurityRiskEvaluator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Thean Shield", appName)
    }

    @Test
    fun `play store app without sensitive perms evaluates safe`() {
        val source = SecurityRiskEvaluator.classifyInstaller("com.android.vending", isSystemApp = false)
        assertEquals(InstallerSource.PLAY_STORE, source)

        val result = SecurityRiskEvaluator.evaluateApp(
            packageName = "com.example.reader",
            installerSource = source,
            isSystemApp = false,
            isDebuggable = false,
            targetSdk = 35,
            requestedPermissions = listOf(Manifest.permission.INTERNET),
        )
        assertEquals(RiskLevel.SAFE, result.riskLevel)
        assertTrue(result.highRiskPermissions.isEmpty())
    }

    @Test
    fun `sideloaded debuggable app with sms and accessibility evaluates high risk`() {
        val source = SecurityRiskEvaluator.classifyInstaller(null, isSystemApp = false)
        assertEquals(InstallerSource.SIDELOADED, source)

        val result = SecurityRiskEvaluator.evaluateApp(
            packageName = "com.suspicious.dropper",
            installerSource = source,
            isSystemApp = false,
            isDebuggable = true,
            targetSdk = 27,
            requestedPermissions = listOf(
                Manifest.permission.BIND_ACCESSIBILITY_SERVICE,
                Manifest.permission.READ_SMS,
                Manifest.permission.REQUEST_INSTALL_PACKAGES,
            ),
        )
        assertEquals(RiskLevel.HIGH_RISK, result.riskLevel)
        assertEquals(3, result.highRiskPermissions.size)
    }

    @Test
    fun `quarantine manager isolates restores and deletes files inside private vault`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = QuarantineManager(context)

        val tempSource = File(context.cacheDir, "suspect_payload.sh")
        val payloadContent = "#!/system/bin/sh\necho suspicious_test_payload"
        tempSource.writeText(payloadContent)

        val result = manager.quarantineUri(
            uri = Uri.fromFile(tempSource),
            displayName = "suspect_payload.sh",
            mimeType = "text/x-sh",
            packageName = null,
            sourceType = QuarantineSourceType.FILE,
            riskLevel = RiskLevel.HIGH_RISK,
            riskReason = "Shell script detected",
        )
        assertTrue(result.isSuccess)
        val item = result.getOrThrow()

        val vaultFile = manager.getVaultFile(item)
        assertTrue(vaultFile.exists())
        assertTrue(vaultFile.parentFile?.name == QuarantineManager.VAULT_DIR_NAME)
        assertTrue(item.vaultFileName.endsWith(".qvault"))
        assertEquals(64, item.sha256Hash.length)

        // Restore to a destination file and verify byte-for-byte contents
        val restoredDest = File(context.cacheDir, "restored_payload.sh")
        val restoreResult = manager.restoreToUri(item, Uri.fromFile(restoredDest))
        assertTrue(restoreResult.isSuccess)
        assertEquals(payloadContent, restoredDest.readText())
        assertFalse(vaultFile.exists())

        // Re-quarantine and test permanent delete
        val secondItem = manager.quarantineUri(
            uri = Uri.fromFile(restoredDest),
            displayName = "restored_payload.sh",
            mimeType = "text/x-sh",
            packageName = null,
            sourceType = QuarantineSourceType.FILE,
            riskLevel = RiskLevel.CAUTION,
            riskReason = "Test delete",
        ).getOrThrow()
        val secondVaultFile = manager.getVaultFile(secondItem)
        assertTrue(secondVaultFile.exists())

        val deleteResult = manager.deletePermanently(secondItem)
        assertTrue(deleteResult.isSuccess)
        assertFalse(secondVaultFile.exists())

        tempSource.delete()
        restoredDest.delete()
    }
}
