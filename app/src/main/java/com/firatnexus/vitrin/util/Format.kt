package com.firatnexus.vitrin.util

import android.content.Context
import com.firatnexus.vitrin.R
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Format {
    fun locale(context: Context): Locale = context.resources.configuration.locales[0] ?: Locale.getDefault()

    fun size(context: Context, bytes: Long): String {
        val l = locale(context)
        return when {
            bytes >= 1024L * 1024 * 1024 -> String.format(l, "%.2f GB", bytes / (1024.0 * 1024 * 1024))
            bytes >= 1024L * 1024 -> String.format(l, "%.1f MB", bytes / (1024.0 * 1024))
            bytes >= 1024 -> String.format(l, "%.0f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    fun date(context: Context, instant: Instant?): String {
        instant ?: return "—"
        return DateTimeFormatter.ofPattern("d MMM yyyy", locale(context)).withZone(ZoneId.systemDefault()).format(instant)
    }

    fun relative(context: Context, instant: Instant?): String {
        instant ?: return "—"
        val d = Duration.between(instant, Instant.now())
        val r = context.resources
        return when {
            d.toMinutes() < 1 -> r.getString(R.string.time_now)
            d.toHours() < 1 -> r.getQuantityString(R.plurals.time_minutes, d.toMinutes().toInt(), d.toMinutes().toInt())
            d.toDays() < 1 -> r.getQuantityString(R.plurals.time_hours, d.toHours().toInt(), d.toHours().toInt())
            d.toDays() < 30 -> r.getQuantityString(R.plurals.time_days, d.toDays().toInt(), d.toDays().toInt())
            else -> date(context, instant)
        }
    }

    fun dateTime(context: Context, instant: Instant): String =
        DateTimeFormatter.ofPattern("d MMM, HH:mm", locale(context)).withZone(ZoneId.systemDefault()).format(instant)

    fun clock(context: Context, epochSec: Long): String =
        DateTimeFormatter.ofPattern("HH:mm", locale(context)).withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochSecond(epochSec))
}
