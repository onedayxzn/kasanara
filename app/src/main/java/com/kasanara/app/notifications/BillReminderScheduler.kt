package com.kasanara.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kasanara.app.data.db.BillEntity
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

object BillReminderScheduler {
    const val CHANNEL_ID = "kasanara_bills_channel"
    const val EXTRA_BILL_ID = "extra_bill_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Pengingat Tagihan",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifikasi pengingat jatuh tempo tagihan Kasanara"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun notificationId(billId: String): Int {
        val h = billId.hashCode() and 0x7fffffff
        return if (h == 0) 1 else h
    }

    private fun formatIdr(amount: Double): String {
        val nf = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        nf.maximumFractionDigits = 0
        return nf.format(amount)
    }

    fun cancel(context: Context, billId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BillAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            notificationId(billId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    fun schedule(context: Context, bill: BillEntity) {
        cancel(context, bill.id)
        if (bill.isPaid || bill.isDeleted) return

        val due = runCatching { LocalDate.parse(bill.dueDate) }.getOrNull() ?: return
        val remindDate = due.minusDays(bill.remindDaysBefore.toLong())
        val parts = bill.remindTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

        var triggerMillis = remindDate
            .atTime(LocalTime.of(hour, minute))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val now = System.currentTimeMillis()
        if (triggerMillis <= now) {
            if (remindDate == LocalDate.now() && !due.isBefore(LocalDate.now())) {
                triggerMillis = now + 5_000L
            } else {
                return
            }
        }

        ensureChannel(context)
        val whenText = if (bill.remindDaysBefore == 0) {
            "Jatuh tempo hari ini"
        } else {
            "Jatuh tempo ${bill.remindDaysBefore} hari lagi (${bill.dueDate})"
        }
        val intent = Intent(context, BillAlarmReceiver::class.java).apply {
            putExtra(EXTRA_BILL_ID, bill.id)
            putExtra(EXTRA_TITLE, "Tagihan: ${bill.title}")
            putExtra(EXTRA_BODY, "$whenText — ${formatIdr(bill.amount)}")
        }
        val pending = PendingIntent.getBroadcast(
            context,
            notificationId(bill.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
    }

    fun resyncAll(context: Context, bills: List<BillEntity>) {
        bills.forEach { schedule(context, it) }
    }
}
