package com.tomasz.brickscanner.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "BrickID"
private const val SOURCE = "https://github.com/notoco/brickid-android/releases/download/"
private const val TIMEOUT = 15_000 // ms

// Downloads a new version straight into Android's installer, which takes
// only one signed with the same key — same mechanism as Tuneport's
// Updates.java, ported to Kotlin for BrickID.
class UpdateInstaller : BroadcastReceiver() {
    companion object {
        private val busy = AtomicBoolean()

        // null, "ask", a percent as a string, "stopped" or "failed".
        val progress = MutableStateFlow<String?>(null)

        fun install(context: Context, address: String) {
            // The debug build may take its new version from the computer.
            val tested = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            if (!address.startsWith(SOURCE) && !tested) {
                progress.value = "failed"
                return
            }
            if (!busy.compareAndSet(false, true)) return
            Thread({
                val installer = context.packageManager.packageInstaller
                var id = -1
                try {
                    installer.mySessions.forEach { old -> installer.abandonSession(old.sessionId) } // left by a cut download
                    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                    params.setAppPackageName(context.packageName)
                    if (Build.VERSION.SDK_INT >= 31) {
                        params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                    }
                    id = installer.createSession(params)
                    installer.openSession(id).use { session ->
                        download(address, session)
                        val answer = Intent(context, UpdateInstaller::class.java)
                        val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                        session.commit(PendingIntent.getBroadcast(context, id, answer, flags).intentSender)
                    }
                } catch (exc: Exception) {
                    when (exc) {
                        is IOException, is RuntimeException -> {
                            Log.w(TAG, "update", exc)
                            if (id >= 0) {
                                runCatching { installer.abandonSession(id) }.onFailure { Log.w(TAG, "update", it) }
                            }
                            progress.value = "failed"
                        }
                        else -> throw exc
                    }
                } finally {
                    busy.set(false)
                }
            }, "update").start()
        }

        private fun download(address: String, session: PackageInstaller.Session) {
            val connection = URL(address).openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT
            connection.readTimeout = TIMEOUT
            connection.setRequestProperty("User-Agent", "BrickID")
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw IOException("answer ${connection.responseCode}")
                }
                val size = connection.contentLengthLong
                connection.inputStream.use { from ->
                    session.openWrite("brickid", 0, size).use { to ->
                        val part = ByteArray(32_768)
                        var done = 0L
                        var shown = -1
                        while (true) {
                            val count = from.read(part)
                            if (count < 0) break
                            to.write(part, 0, count)
                            done += count
                            val percent = if (size > 0) (done * 100 / size).toInt() else 0
                            if (percent != shown) {
                                shown = percent
                                progress.value = percent.toString()
                            }
                        }
                        if (size > 0 && done != size) {
                            throw IOException("cut at $done of $size")
                        }
                        session.fsync(to)
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val question = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
            if (question != null) {
                progress.value = "ask"
                context.startActivity(question.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        } else if (status != PackageInstaller.STATUS_SUCCESS) {
            Log.w(TAG, "update $status ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
            progress.value = if (status == PackageInstaller.STATUS_FAILURE_ABORTED) "stopped" else "failed"
        }
    }
}
