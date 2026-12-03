package com.example.security

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import com.example.data.local.QuarantinedItemEntity
import com.example.model.InstalledAppAudit
import com.example.model.QuarantineSourceType
import com.example.model.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

/**
 * Manages an isolated, application-private quarantine vault inside [Context.getFilesDir].
 *
 * Files stored in `filesDir/quarantine/` are protected by the Android Linux UID sandbox
 * (inaccessible to other apps), marked owner-only and non-executable, and renamed with
 * an opaque `.qvault` extension so they cannot be executed or resolved as APKs/scripts.
 */
class QuarantineManager(private val context: Context) {

    fun getVaultDirectory(): File {
        val dir = File(context.filesDir, VAULT_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        // Restrict directory permissions to owner only (inaccessible to other apps/users)
        dir.setReadable(false, false)
        dir.setReadable(true, true)
        dir.setWritable(false, false)
        dir.setWritable(true, true)
        dir.setExecutable(false, false)
        dir.setExecutable(true, true)
        return dir
    }

    suspend fun quarantineUri(
        uri: Uri,
        displayName: String,
        mimeType: String,
        packageName: String?,
        sourceType: QuarantineSourceType,
        riskLevel: RiskLevel,
        riskReason: String,
    ): Result<QuarantinedItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val vaultDir = getVaultDirectory()
            val vaultFileName = "${UUID.randomUUID()}.qvault"
            val vaultFile = File(vaultDir, vaultFileName)
            val digest = MessageDigest.getInstance("SHA-256")
            var byteCount = 0L

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(vaultFile).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        byteCount += read
                    }
                    output.flush()
                }
            } ?: error("មិនអាចអានឯកសារដើមដើម្បីដាក់ក្នុងតំបន់ដាច់ដោយឡែកបានទេ")

            lockDownVaultFile(vaultFile)

            // Attempt to delete the original document if supported by the document provider
            val originalDeleted = runCatching {
                if (DocumentsContract.isDocumentUri(context, uri)) {
                    DocumentsContract.deleteDocument(context.contentResolver, uri)
                } else {
                    context.contentResolver.delete(uri, null, null) > 0
                }
            }.getOrDefault(false)

            QuarantinedItemEntity(
                displayName = displayName,
                packageName = packageName,
                sourceType = sourceType.name,
                originalUri = uri.toString(),
                vaultFileName = vaultFileName,
                mimeType = mimeType,
                fileSizeBytes = byteCount,
                sha256Hash = digest.digest().toHexString(),
                riskLevel = riskLevel.name,
                riskReason = riskReason,
                originalSourceRemoved = originalDeleted,
                quarantinedAtMillis = System.currentTimeMillis(),
            )
        }
    }

    suspend fun quarantineInstalledAppApk(
        app: InstalledAppAudit,
    ): Result<QuarantinedItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(app.packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(app.packageName, 0)
            }
            val sourcePath = appInfo.publicSourceDir ?: appInfo.sourceDir
                ?: error("មិនអាចរកឃើញទីតាំង APK របស់កម្មវិធី ${app.appName} ទេ")
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || !sourceFile.canRead()) {
                error("មិនអាចចូលអាន APK របស់កម្មវិធី ${app.appName} បានទេ")
            }

            val vaultDir = getVaultDirectory()
            val vaultFileName = "${UUID.randomUUID()}.qvault"
            val vaultFile = File(vaultDir, vaultFileName)
            val digest = MessageDigest.getInstance("SHA-256")
            var byteCount = 0L

            FileInputStream(sourceFile).use { input ->
                FileOutputStream(vaultFile).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        byteCount += read
                    }
                    output.flush()
                }
            }

            lockDownVaultFile(vaultFile)

            QuarantinedItemEntity(
                displayName = "${app.appName} (${app.versionName}).apk",
                packageName = app.packageName,
                sourceType = QuarantineSourceType.INSTALLED_APP.name,
                originalUri = null,
                vaultFileName = vaultFileName,
                mimeType = "application/vnd.android.package-archive",
                fileSizeBytes = byteCount,
                sha256Hash = digest.digest().toHexString(),
                riskLevel = app.riskLevel.name,
                riskReason = app.riskReasons.firstOrNull() ?: "Flagged during security scan",
                originalSourceRemoved = false,
                quarantinedAtMillis = System.currentTimeMillis(),
            )
        }
    }

    suspend fun restoreToUri(
        item: QuarantinedItemEntity,
        destinationUri: Uri,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val vaultFile = File(getVaultDirectory(), item.vaultFileName)
            if (!vaultFile.exists()) {
                error("រកមិនឃើញឯកសារនៅក្នុងតំបន់ដាច់ដោយឡែកទេ")
            }
            context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                FileInputStream(vaultFile).use { input ->
                    input.copyTo(output)
                }
                output.flush()
            } ?: error("មិនអាចសរសេរឯកសារត្រឡប់ទៅទីតាំងដែលបានជ្រើសរើសទេ")

            // Remove isolated copy from vault after successful restore
            vaultFile.delete()
            Unit
        }
    }

    suspend fun deletePermanently(item: QuarantinedItemEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val vaultFile = File(getVaultDirectory(), item.vaultFileName)
            if (vaultFile.exists()) {
                vaultFile.setWritable(true, true)
                if (!vaultFile.delete()) {
                    error("មិនអាចលុបឯកសារ ${item.displayName} ចេញពីតំបន់ដាច់ដោយឡែកបានទេ")
                }
            }
        }
    }

    fun getVaultFile(item: QuarantinedItemEntity): File {
        return File(getVaultDirectory(), item.vaultFileName)
    }

    private fun lockDownVaultFile(file: File) {
        // Non-executable and strictly private to this app UID
        file.setExecutable(false, false)
        file.setReadable(false, false)
        file.setReadable(true, true)
        file.setWritable(false, false)
        file.setWritable(true, true)
    }

    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02x".format(it) }

    companion object {
        const val VAULT_DIR_NAME = "quarantine"
    }
}
