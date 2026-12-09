package com.example.pantry.worker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pantry.PantryApplication
import com.example.pantry.data.daysUntilExpiry
import com.example.pantry.data.expiryLabel

// Runs every 12 hours: reminds the user about low-stock items and items that expire soon.
class LowStockWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val granted = ContextCompat.checkSelfPermission(
            applicationContext, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return Result.success()

        val app = applicationContext as PantryApplication

        val lowStock = app.repository.getShoppingList()
        if (lowStock.isNotEmpty()) {
            val names = lowStock.joinToString(", ") { it.name }
            notify(LOW_STOCK_ID, "${lowStock.size} items to rebuy", names)
        }

        val expiring = app.repository.getExpiringSoon(days = 3)
        if (expiring.isNotEmpty()) {
            val lines = expiring.joinToString("\n") { item ->
                val days = daysUntilExpiry(item.expiresAt ?: 0L)
                "${item.name}: ${expiryLabel(days).lowercase()}"
            }
            notify(EXPIRING_ID, "${expiring.size} items expiring soon", lines)
        }

        return Result.success()
    }

    private fun notify(id: Int, title: String, text: String) {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()

        // Permission is checked at the start of doWork()
        try {
            NotificationManagerCompat.from(applicationContext).notify(id, notification)
        } catch (e: SecurityException) {
            // Permission was revoked while the worker was running
        }
    }

    companion object {
        const val CHANNEL_ID = "low_stock"
        private const val LOW_STOCK_ID = 1
        private const val EXPIRING_ID = 2
    }
}