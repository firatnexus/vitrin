package com.firatnexus.vitrin.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.firatnexus.vitrin.MainActivity
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.VitrinApp
import com.firatnexus.vitrin.net.GhError
import com.firatnexus.vitrin.util.Versions
import java.util.concurrent.TimeUnit

class UpdateWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as VitrinApp).container
        if (!c.tokens.hasToken()) return Result.success()
        val result = c.checkForUpdates()
        if (result is com.firatnexus.vitrin.CheckResult.Failed) {
            val err = result.error
            return if (err is GhError.Offline || err is GhError.RateLimited) Result.retry() else Result.success()
        }
        val updates = c.catalog.updates()
        val seen = c.settings.notified()
        val fresh = updates.filter { "${it.key}@${it.latest.tag}" !in seen }
        val meta = c.catalog.meta.value
        val inst = c.catalog.installed.value
        fresh.forEach {
            val name = com.firatnexus.vitrin.data.displayName(it, meta[it.key], inst[it.key])
            Notifications.update(applicationContext, it.key, name, Versions.display(it.latest.tag))
        }
        c.settings.addNotified(fresh.map { "${it.key}@${it.latest.tag}" })
        return Result.success()
    }
}

object UpdateScheduler {
    private const val NAME = "vitrin-update-check"
    val choices = listOf(0, 6, 12, 24)

    fun apply(context: Context, hours: Int) {
        val wm = WorkManager.getInstance(context)
        if (hours <= 0) {
            wm.cancelUniqueWork(NAME)
            return
        }
        val req = PeriodicWorkRequestBuilder<UpdateWorker>(hours.toLong(), TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}

object Notifications {
    const val CHANNEL = "updates"
    const val EXTRA_OPEN_REPO = "vitrin.open_repo"

    fun createChannel(context: Context) {
        val ch = NotificationChannel(CHANNEL, context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
        ch.description = context.getString(R.string.notif_channel_desc)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun canPost(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun update(context: Context, key: String, name: String, version: String) {
        if (!canPost(context)) return
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_OPEN_REPO, key)
        val pi = PendingIntent.getActivity(
            context, key.hashCode(), open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_vitrin)
            .setColor(0xFFE0482B.toInt())
            .setContentTitle(context.getString(R.string.notif_update_title, name, version))
            .setContentText(context.getString(R.string.notif_update_text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(key.hashCode(), n)
        } catch (_: SecurityException) {
        }
    }
}
