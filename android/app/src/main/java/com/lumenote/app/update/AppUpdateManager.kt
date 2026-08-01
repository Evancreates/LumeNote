package com.lumenote.app.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String?,
    val releaseNotes: String?,
)

internal fun parseUpdateManifest(body: String): AppUpdateInfo {
    try {
        val json = JSONObject(body)
        val versionCode = json.getInt("versionCode")
        val versionName = json.getString("versionName").trim()
        val apkUrl = json.getString("apkUrl").trim()
        val sha256 = json.optString("sha256", "").trim().takeIf { it.isNotEmpty() }
        val releaseNotes = json.optString("releaseNotes", "").trim().takeIf { it.isNotEmpty() }
        require(versionCode >= 1)
        require(versionName.isNotEmpty())
        require(isHttpsUrl(apkUrl))
        require(sha256 == null || sha256.matches(Regex("[0-9a-fA-F]{64}")))
        return AppUpdateInfo(versionCode, versionName, apkUrl, sha256, releaseNotes)
    } catch (error: IllegalArgumentException) {
        throw error
    } catch (error: Exception) {
        throw IllegalArgumentException("Invalid update manifest", error)
    }
}

internal fun isHttpsUrl(url: String): Boolean =
    runCatching { URI(url).scheme.equals("https", ignoreCase = true) }.getOrDefault(false)

enum class AppUpdateError {
    NOT_CONFIGURED,
    NETWORK,
    INVALID_MANIFEST,
    DOWNLOAD_FAILED,
    CHECKSUM_MISMATCH,
    PACKAGE_MISMATCH,
    FILE_MISSING,
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data object UpToDate : AppUpdateState
    data class Available(val update: AppUpdateInfo) : AppUpdateState
    data class Downloading(val update: AppUpdateInfo, val progress: Int) : AppUpdateState
    data class ReadyToInstall(val update: AppUpdateInfo, val apkPath: String) : AppUpdateState
    data class Error(val reason: AppUpdateError) : AppUpdateState
}

/** Direct-update flow for non-Play distribution: manifest check, APK download, hash verification, install. */
class AppUpdateManager(
    context: Context,
    private val manifestUrl: String,
    private val currentVersionCode: Int,
) {
    private val appContext = context.applicationContext
    private val mutableState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = mutableState.asStateFlow()

    suspend fun checkForUpdate(): AppUpdateInfo? {
        if (manifestUrl.isBlank()) {
            // The production update endpoint is intentionally optional. Until one is
            // configured, this behaves like a completed check with no newer version
            // rather than exposing implementation configuration to the user.
            mutableState.value = AppUpdateState.UpToDate
            return null
        }
        mutableState.value = AppUpdateState.Checking
        return try {
            val update = withContext(Dispatchers.IO) { fetchManifest() }
            if (update.versionCode > currentVersionCode) {
                mutableState.value = AppUpdateState.Available(update)
                update
            } else {
                mutableState.value = AppUpdateState.UpToDate
                null
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: IllegalArgumentException) {
            mutableState.value = AppUpdateState.Error(AppUpdateError.INVALID_MANIFEST)
            null
        } catch (error: Exception) {
            mutableState.value = AppUpdateState.Error(AppUpdateError.NETWORK)
            null
        }
    }

    suspend fun downloadUpdate() {
        val update = when (val current = mutableState.value) {
            is AppUpdateState.Available -> current.update
            else -> return
        }
        mutableState.value = AppUpdateState.Downloading(update, 0)
        try {
            val apk = withContext(Dispatchers.IO) { downloadApk(update) }
            mutableState.value = AppUpdateState.ReadyToInstall(update, apk.absolutePath)
        } catch (error: CancellationException) {
            throw error
        } catch (error: ChecksumMismatchException) {
            mutableState.value = AppUpdateState.Error(AppUpdateError.CHECKSUM_MISMATCH)
        } catch (error: PackageMismatchException) {
            mutableState.value = AppUpdateState.Error(AppUpdateError.PACKAGE_MISMATCH)
        } catch (error: Exception) {
            mutableState.value = AppUpdateState.Error(AppUpdateError.DOWNLOAD_FAILED)
        }
    }

    /** Launches the package installer for a downloaded update. */
    fun installDownloadedUpdate() {
        val ready = mutableState.value as? AppUpdateState.ReadyToInstall ?: return
        val apk = File(ready.apkPath)
        if (!apk.isFile) {
            mutableState.value = AppUpdateState.Error(AppUpdateError.FILE_MISSING)
            return
        }
        if (!appContext.packageManager.canRequestPackageInstalls()) {
            appContext.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${appContext.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apk,
        )
        appContext.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, APK_MIME_TYPE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun fetchManifest(): AppUpdateInfo {
        val body = readHttpsText(manifestUrl)
        return parseUpdateManifest(body)
    }

    private fun readHttpsText(url: String): String {
        if (!isHttpsUrl(url)) throw IllegalArgumentException("Update URLs must use HTTPS")
        val connection = openConnection(url)
        return try {
            ensureSuccess(connection)
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadApk(update: AppUpdateInfo): File {
        val updateDirectory = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(appContext.filesDir, "updates")
        if (!updateDirectory.exists() && !updateDirectory.mkdirs()) {
            throw IOException("Cannot create update directory")
        }
        val finalFile = File(updateDirectory, "lumenote-${update.versionCode}.apk")
        val temporaryFile = File(updateDirectory, "lumenote-${update.versionCode}.apk.part")
        if (temporaryFile.exists() && !temporaryFile.delete()) {
            throw IOException("Cannot replace temporary update")
        }

        val digest = MessageDigest.getInstance("SHA-256")
        val connection = openConnection(update.apkUrl)
        try {
            ensureSuccess(connection)
            val totalBytes = connection.contentLengthLong
            var copiedBytes = 0L
            var lastProgress = -1
            connection.inputStream.use { input ->
                temporaryFile.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        copiedBytes += count
                        if (totalBytes > 0) {
                            val progress = (copiedBytes * 100L / totalBytes).toInt().coerceIn(0, 100)
                            if (progress != lastProgress) {
                                mutableState.value = AppUpdateState.Downloading(update, progress)
                                lastProgress = progress
                            }
                        }
                    }
                }
            }
            if (copiedBytes == 0L) throw IOException("Empty APK")
        } catch (error: Exception) {
            temporaryFile.delete()
            throw error
        } finally {
            connection.disconnect()
        }

        val expectedHash = update.sha256
        val actualHash = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
        if (expectedHash != null && !actualHash.equals(expectedHash, ignoreCase = true)) {
            temporaryFile.delete()
            throw ChecksumMismatchException()
        }
        validateDownloadedApk(temporaryFile, update)
        if (finalFile.exists() && !finalFile.delete()) {
            temporaryFile.delete()
            throw IOException("Cannot replace downloaded update")
        }
        if (!temporaryFile.renameTo(finalFile)) {
            temporaryFile.delete()
            throw IOException("Cannot finalize downloaded update")
        }
        return finalFile
    }

    private fun openConnection(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json, application/vnd.android.package-archive")
            setRequestProperty("User-Agent", "LumeNote-Android/$currentVersionCode")
        }

    private fun ensureSuccess(connection: HttpURLConnection) {
        if (connection.responseCode !in 200..299) {
            throw IOException("HTTP ${connection.responseCode}")
        }
        if (!isHttpsUrl(connection.url.toString())) {
            throw IOException("Insecure update redirect")
        }
    }

    private fun validateDownloadedApk(apk: File, update: AppUpdateInfo) {
        val packageManager = appContext.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val downloaded = packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
            ?: throw PackageMismatchException()
        val installed = packageManager.getPackageInfo(appContext.packageName, flags)
        val downloadedVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            downloaded.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            downloaded.versionCode.toLong()
        }
        if (
            downloaded.packageName != appContext.packageName ||
            downloadedVersionCode != update.versionCode.toLong() ||
            !hasMatchingSigner(installed, downloaded)
        ) {
            throw PackageMismatchException()
        }
    }

    private fun hasMatchingSigner(installed: PackageInfo, downloaded: PackageInfo): Boolean {
        val installedSigners = signingCertificates(installed)
        val downloadedSigners = signingCertificates(downloaded)
        return installedSigners.isNotEmpty() && downloadedSigners.any { downloadedSigner ->
            installedSigners.any { installedSigner -> downloadedSigner.contentEquals(installedSigner) }
        }
    }

    @Suppress("DEPRECATION")
    private fun signingCertificates(packageInfo: PackageInfo): List<ByteArray> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
            packageInfo.signatures?.map { it.toByteArray() }.orEmpty()
        }

    private class ChecksumMismatchException : Exception()
    private class PackageMismatchException : Exception()

    private companion object {
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
