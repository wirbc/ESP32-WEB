package com.esp32controlhub.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class AppRelease(val version: String, val url: String, val sha256: String, val notes: String)

/** Downloads an APK to app-private cache, validates its hash/package/version/signing cert, then opens Android's installer. */
class AppUpdateInstaller(private val context: Context) {
    suspend fun downloadAndPrompt(release: AppRelease, onProgress: (Int) -> Unit): Boolean = withContext(Dispatchers.IO) {
        require(release.sha256.matches(Regex("[a-fA-F0-9]{64}"))) { "The release has no valid SHA-256." }
        val url = URL(release.url)
        require(url.protocol == "https" && (url.host == "github.com" || url.host.endsWith(".githubusercontent.com") || url.host.endsWith(".githubassets.com"))) { "APK download must use HTTPS on GitHub Releases." }
        val connection = (url.openConnection() as HttpsURLConnection).apply { connectTimeout = 10_000; readTimeout = 20_000; instanceFollowRedirects = true }
        val file = File(context.cacheDir, "esp32-control-hub-update.apk")
        try {
            connection.connect()
            require(connection.url.protocol == "https" && (connection.url.host == "github.com" || connection.url.host.endsWith(".githubusercontent.com") || connection.url.host.endsWith(".githubassets.com"))) { "APK download redirected to an untrusted host." }
            require(connection.responseCode == HttpsURLConnection.HTTP_OK) { "APK download failed (HTTP ${connection.responseCode})." }
            val length = connection.contentLengthLong
            require(length in 1..120_000_000) { "APK size is missing or exceeds the 120 MB limit." }
            val digest = MessageDigest.getInstance("SHA-256")
            var received = 0L
            connection.inputStream.use { input -> file.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    received += count
                    require(received <= length && received <= 120_000_000) { "APK download exceeded its declared size." }
                    digest.update(buffer, 0, count); output.write(buffer, 0, count)
                    onProgress((received * 100 / length).toInt())
                }
            } }
            require(received == length) { "APK download was incomplete." }
            val actual = digest.digest().joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) }
            require(actual.equals(release.sha256, ignoreCase = true)) { "APK SHA-256 does not match release metadata." }
            validatePackage(file)
            if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settings)
                return@withContext false
            }
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally { connection.disconnect() }
    }

    private fun validatePackage(file: File) {
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
        val candidate = context.packageManager.getPackageArchiveInfo(file.absolutePath, flags)
            ?: throw IllegalStateException("The downloaded file is not a valid APK.")
        require(candidate.packageName == context.packageName) { "APK package name does not match this app." }
        val newVersion = if (Build.VERSION.SDK_INT >= 28) candidate.longVersionCode else @Suppress("DEPRECATION") candidate.versionCode.toLong()
        val installed = context.packageManager.getPackageInfo(context.packageName, flags)
        val oldVersion = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else @Suppress("DEPRECATION") installed.versionCode.toLong()
        require(newVersion > oldVersion) { "The downloaded APK is not newer than the installed version." }
        val oldSigners = signerBytes(installed)
        val newSigners = signerBytes(candidate)
        require(oldSigners.isNotEmpty() && newSigners.any { it in oldSigners }) { "APK signing certificate does not match the installed app." }
    }

    @Suppress("DEPRECATION")
    private fun signerBytes(info: PackageInfo): List<String> = if (Build.VERSION.SDK_INT >= 28) {
        info.signingInfo?.apkContentsSigners?.map { it.toCharsString() }.orEmpty()
    } else info.signatures?.map { it.toCharsString() }.orEmpty()
}
