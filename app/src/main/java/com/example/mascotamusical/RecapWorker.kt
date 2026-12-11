package com.example.mascotamusical

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.time.DayOfWeek
import java.time.LocalDateTime

/**
 * Corre solo cada tanto. El domingo a la noche (y el último día del mes)
 * te avisa con la lista de las canciones que más escuchaste.
 */
class RecapWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val now = LocalDateTime.now()
        checkWeek(now)
        checkMonth(now)
        return Result.success()
    }

    private fun prefs() = applicationContext.getSharedPreferences("recaps", Context.MODE_PRIVATE)

    private fun checkWeek(now: LocalDateTime) {
        val today = now.toLocalDate()
        val monday = Recaps.mondayOf(today)
        val closing = today.dayOfWeek == DayOfWeek.SUNDAY && now.hour >= 18
        val target = if (closing) monday else monday.minusWeeks(1)
        if (today.isAfter(target.plusDays(6).plusDays(3))) return // ya pasó demasiado

        val key = target.toString()
        if (prefs().getString("last_week", null) == key) return
        prefs().edit().putString("last_week", key).apply()

        val kind = if (closing) Recaps.Kind.THIS_WEEK else Recaps.Kind.LAST_WEEK
        notifyTop(Recaps.weekRange(target), "Tu resumen de la semana", 100, kind)
    }

    private fun checkMonth(now: LocalDateTime) {
        val today = now.toLocalDate()
        val first = today.withDayOfMonth(1)
        val lastDay = today.withDayOfMonth(today.lengthOfMonth())
        val closing = today == lastDay && now.hour >= 18
        val target = if (closing) first else first.minusMonths(1)
        val monthEnd = target.plusMonths(1).minusDays(1)
        if (today.isAfter(monthEnd.plusDays(3))) return

        val key = target.toString()
        if (prefs().getString("last_month", null) == key) return
        prefs().edit().putString("last_month", key).apply()

        val kind = if (closing) Recaps.Kind.THIS_MONTH else Recaps.Kind.LAST_MONTH
        notifyTop(Recaps.monthRange(target), "Tu resumen del mes", 101, kind)
    }

    @SuppressLint("MissingPermission")
    private fun notifyTop(range: Recaps.Range, heading: String, id: Int, kind: Recaps.Kind) {
        val top = PlayDb.get(applicationContext).topSongs(range.from, range.to, 5)
        if (top.isEmpty()) return
        val nm = NotificationManagerCompat.from(applicationContext)
        if (!nm.areNotificationsEnabled()) return

        val channel = NotificationChannel("recaps", "Resúmenes", NotificationManager.IMPORTANCE_DEFAULT)
        applicationContext.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)

        val text = top.mapIndexed { i, s -> "${i + 1}. ${s.title} – ${s.artist} (×${s.count})" }
            .joinToString("\n")

        val intent = Intent(applicationContext, MainActivity::class.java)
            .putExtra("tab", "recap")
            .putExtra("kind", kind.name)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi = PendingIntent.getActivity(
            applicationContext, id, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notif = NotificationCompat.Builder(applicationContext, "recaps")
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("$heading 🎵")
            .setContentText("${range.title}: ${top.first().title} fue tu #1")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${range.title}\n$text"))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(id, notif)
    }
}
