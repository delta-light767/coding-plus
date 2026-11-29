package com.codingplus.app.apk

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

data class ApkDetails(
    val packageName: String,
    val applicationName: String,
    val versionName: String?,
    val versionCode: Long,
    val signingCertificateSha256: List<String>,
    val minSdk: Int?,
    val targetSdk: Int?
)

object ApkInspector {
    @Suppress("DEPRECATION")
    fun inspect(context: Context, apk: File): ApkDetails {
        require(apk.isFile && apk.canRead() && apk.extension.equals("apk", ignoreCase = true)) {
            "Select a readable APK file"
        }
        val flags = if (Build.VERSION.SDK_INT >= 28)
            PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES
        val info: PackageInfo = context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
            ?: error("Android could not parse this APK")
        val appInfo = info.applicationInfo ?: error("APK has no application metadata")
        appInfo.sourceDir = apk.absolutePath
        appInfo.publicSourceDir = apk.absolutePath
        val label = context.packageManager.getApplicationLabel(appInfo).toString()
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            val signing = info.signingInfo
            if (signing == null) emptyArray() else if (signing.hasMultipleSigners())
                signing.apkContentsSigners else signing.signingCertificateHistory
        } else info.signatures ?: emptyArray()
        val digests = signatures.map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                .joinToString("") { "%02X".format(it) }
        }
        val longVersion = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        return ApkDetails(
            packageName = info.packageName ?: error("Missing package name"),
            applicationName = label,
            versionName = info.versionName,
            versionCode = longVersion,
            signingCertificateSha256 = digests,
            minSdk = if (Build.VERSION.SDK_INT >= 24) appInfo.minSdkVersion else null,
            targetSdk = appInfo.targetSdkVersion
        )
    }
}
