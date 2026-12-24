package ua.kpi.practical_27.release

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import ua.kpi.practical_27.BuildConfig
import java.io.File
import java.security.MessageDigest

/** Відомості про встановлену збірку: версія, варіант, оптимізація, підпис і розмір пакета. */
data class BuildInfo(
    val appId: String,
    val versionName: String,
    val versionCode: Int,
    val buildType: String,
    val flavor: String,
    val edition: String,
    val minified: Boolean,
    val debuggable: Boolean,
    val postsLimit: Int,
    val pdfExport: Boolean,
    val signerSha256: String?,
    val signerSubject: String?,
    val apkBytes: Long?,
    val installer: String?,
    val sdk: Int
) {
    companion object {
        /** Значення, відомі на етапі компіляції (BuildConfig генерує Gradle для кожного варіанта). */
        fun compileTime(signer: String? = null, subject: String? = null, apk: Long? = null) = BuildInfo(
            BuildConfig.APPLICATION_ID, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, BuildConfig.BUILD_TYPE, BuildConfig.FLAVOR,
            BuildConfig.EDITION, BuildConfig.MINIFIED, BuildConfig.DEBUG, BuildConfig.POSTS_LIMIT, BuildConfig.PDF_EXPORT,
            signer, subject, apk, null, Build.VERSION.SDK_INT)

        /** Повні відомості з PackageManager: SHA-256 сертифіката підпису і розмір встановленого APK. */
        fun read(context: Context): BuildInfo {
            val pm = context.packageManager
            val (sha, subject) = runCatching {
                val sig = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo!!.apkContentsSigners.first().toByteArray()
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures!!.first().toByteArray()
                }
                val sha = MessageDigest.getInstance("SHA-256").digest(sig).joinToString(":") { "%02X".format(it) }
                val cert = java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(sig.inputStream()) as java.security.cert.X509Certificate
                sha to cert.subjectX500Principal.name
            }.getOrDefault(null to null)
            val ai = context.applicationInfo
            val installer = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) pm.getInstallSourceInfo(context.packageName).installingPackageName
                else @Suppress("DEPRECATION") pm.getInstallerPackageName(context.packageName)
            }.getOrNull()
            return compileTime(sha, subject, File(ai.sourceDir).length()).copy(
                debuggable = (ai.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0, installer = installer)
        }
    }
}
