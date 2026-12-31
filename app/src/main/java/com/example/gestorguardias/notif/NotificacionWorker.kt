package com.example.gestorguardias.notif

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.gestorguardias.R
import com.example.gestorguardias.data.GuardiasDatabase
import java.time.LocalDate

class NotificacionWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = GuardiasDatabase.getInstance(applicationContext)
        val dao = db.dao()

        val hoy = LocalDate.now()
        val manana = hoy.plusDays(1)

        // Si la semana que contiene HOY es distinta de la que contiene MAÑANA,
        // mañana hay cambio de guardia.
        val semanaHoy = dao.semanaActual(hoy.toString())
        val semanaManana = dao.semanaActual(manana.toString())

        if (semanaManana != null && semanaHoy?.id != semanaManana.id) {
            // Mañana empieza una semana nueva: avisar con los datos de esa semana
            val titulo = "Cambio de guardia mañana"
            val mensaje = "🌙 ${semanaManana.guardiaNocturna} (nocturna)\n☀️ ${semanaManana.guardiaMatutina} (matutina)"
            notificar(titulo, mensaje)
        }

        return Result.success()
    }

    private fun notificar(titulo: String, mensaje: String) {
        val ctx = applicationContext
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val canalId = "cambio_guardia"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                canalId,
                "Cambios de guardia",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos de cambio de semana de guardia"
            }
            manager.createNotificationChannel(canal)
        }

        val notif = NotificationCompat.Builder(ctx, canalId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        manager.notify(1, notif)
    }
}