package com.example.drunker.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.drunker.DrunkerApp
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Corre em segundo plano (mesmo com a app fechada): pergunta ao servidor se há avisos novos
 * e mostra-os como notificações do sistema.
 */
class NotificationWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as DrunkerApp).container
        if (container.session.session.value == null) return Result.success()   // visitante

        val baseline = container.session.lastNotificationId     // -1 = primeira vez
        val news = container.notificationRepository
            .notifications(afterId = max(baseline, 0))
            .getOrElse { return Result.retry() }                  // servidor em baixo: tenta depois

        if (baseline >= 0) {                                      // na 1.ª vez só marcamos o ponto
            news.take(5).forEach { NotificationHelper.show(applicationContext, it) }
        }
        container.session.lastNotificationId = news.maxOfOrNull { it.id } ?: max(baseline, 0)
        return Result.success()
    }

    companion object {
        private val onlyWithInternet = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        /** De 15 em 15 minutos (o mínimo que o Android permite). */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES)
                .setConstraints(onlyWithInternet)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "verificar_notificacoes", ExistingPeriodicWorkPolicy.KEEP, request,
            )
        }

        /** Uma verificação já (ex.: ao abrir a app ou ao iniciar sessão). */
        fun checkNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<NotificationWorker>()
                .setConstraints(onlyWithInternet)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "verificar_notificacoes_agora", ExistingWorkPolicy.REPLACE, request,
            )
        }
    }
}
