package com.example.drunker.notifications

import android.Manifest
import android.annotation.SuppressLint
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
import com.example.drunker.MainActivity
import com.example.drunker.R
import com.example.drunker.data.remote.dto.NotificationDto
import com.example.drunker.ui.navigation.Routes

object NotificationHelper {

    const val CHANNEL_ID = "atividade"
    const val EXTRA_ROUTE = "rota"

    /** Cria o canal (uma vez, no arranque). Criar de novo um canal que já existe não faz nada. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, "Atividade", NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Seguidores, comentários, avaliações, mensagens e novos conteúdos" }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    /** No Android 13+ é preciso autorização do utilizador para mostrar notificações. */
    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    /** Para onde vai a app quando se toca no aviso (deep link). */
    fun routeFor(n: NotificationDto): String = when {
        n.type == "MESSAGE" && n.fromUserId != null -> Routes.chat(n.fromUserId, n.fromUsername ?: "")
        n.type == "FOLLOW" && n.fromUserId != null -> Routes.profile(n.fromUserId)
        n.contentId != null -> Routes.detail(n.contentId)
        else -> Routes.NOTIFICATIONS
    }

    @SuppressLint("MissingPermission")   // verificamos com canNotify() logo no início
    fun show(context: Context, n: NotificationDto) {
        if (!canNotify(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROUTE, routeFor(n))
        }
        val pendingIntent = PendingIntent.getActivity(
            context, n.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(n.title)
            .setContentText(n.body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(n.id, notification)
    }
}
