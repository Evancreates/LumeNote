package com.lumenote.app.analytics

import android.content.Context
import com.lumenote.app.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Properties
import java.util.UUID
import org.json.JSONObject

internal class InstallAnalyticsReporter(
    context: Context,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val stateFile = File(
        context.applicationContext.noBackupFilesDir,
        STATE_FILE_NAME,
    )

    fun reportIfDue() {
        val now = nowMillis()
        var state = readState()
        if (state.installId == null) {
            state = state.copy(installId = UUID.randomUUID().toString())
            if (!writeState(state)) return
        }
        if (!InstallAnalyticsPolicy.shouldReport(state.lastSuccessMillis, now)) return
        val installId = state.installId ?: return

        if (sendHeartbeat(installId)) {
            writeState(state.copy(lastSuccessMillis = now))
        }
    }

    private fun sendHeartbeat(installId: String): Boolean {
        val payload = JSONObject()
            .put("installId", installId)
            .put("versionName", BuildConfig.VERSION_NAME)
            .put("versionCode", BuildConfig.VERSION_CODE)
            .toString()
            .toByteArray(Charsets.UTF_8)

        val connection = (URL(HEARTBEAT_URL).openConnection() as HttpURLConnection)
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = NETWORK_TIMEOUT_MILLIS
            connection.readTimeout = NETWORK_TIMEOUT_MILLIS
            connection.doOutput = true
            connection.useCaches = false
            connection.setFixedLengthStreamingMode(payload.size)
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty(
                "User-Agent",
                "LumeNote/${BuildConfig.VERSION_NAME} Android",
            )
            connection.outputStream.use { it.write(payload) }
            connection.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            connection.disconnect()
        }
    }

    private fun readState(): AnalyticsState {
        if (!stateFile.isFile) return AnalyticsState()
        return try {
            val properties = Properties().apply {
                stateFile.inputStream().use { load(it) }
            }
            val installId = properties.getProperty(KEY_INSTALL_ID)
                ?.takeIf(InstallAnalyticsPolicy::isValidInstallId)
            val lastSuccessMillis = properties.getProperty(KEY_LAST_SUCCESS)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L
            AnalyticsState(installId, lastSuccessMillis)
        } catch (_: Exception) {
            AnalyticsState()
        }
    }

    private fun writeState(state: AnalyticsState): Boolean = try {
        val properties = Properties().apply {
            state.installId?.let { setProperty(KEY_INSTALL_ID, it) }
            setProperty(KEY_LAST_SUCCESS, state.lastSuccessMillis.toString())
        }
        stateFile.outputStream().use { properties.store(it, null) }
        true
    } catch (_: Exception) {
        false
    }

    private data class AnalyticsState(
        val installId: String? = null,
        val lastSuccessMillis: Long = 0L,
    )

    private companion object {
        const val HEARTBEAT_URL =
            "https://lumenote-download.haiyne.cn/analytics/heartbeat"
        const val STATE_FILE_NAME = "install-analytics.properties"
        const val KEY_INSTALL_ID = "install_id"
        const val KEY_LAST_SUCCESS = "last_success_ms"
        const val NETWORK_TIMEOUT_MILLIS = 8_000
    }
}

internal object InstallAnalyticsPolicy {
    const val REPORT_INTERVAL_MILLIS = 24L * 60L * 60L * 1000L
    private val installIdPattern = Regex(
        "^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$",
        RegexOption.IGNORE_CASE,
    )

    fun shouldReport(lastSuccessMillis: Long, nowMillis: Long): Boolean =
        lastSuccessMillis <= 0L ||
            nowMillis < lastSuccessMillis ||
            nowMillis - lastSuccessMillis >= REPORT_INTERVAL_MILLIS

    fun isValidInstallId(value: String): Boolean = installIdPattern.matches(value)
}
