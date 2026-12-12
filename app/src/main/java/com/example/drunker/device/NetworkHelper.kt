package com.example.drunker.device

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object NetworkHelper {

    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager =
            context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false

        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false

        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun getFriendlyErrorMessage(throwable: Throwable): String {
        return when (throwable) {
            is UnknownHostException -> "Sem ligação ao servidor. A mostrar dados locais se disponíveis."
            is SocketTimeoutException -> "O servidor demorou a responder. Tenta novamente."
            is IOException -> "Falha de ligação à rede. Verifica a tua internet."
            is HttpException -> when (throwable.code()) {
                401 -> "Sessão expirada. Inicia sessão novamente."
                403 -> "Não tens permissão para realizar esta ação."
                404 -> "Recurso não encontrado."
                502, 503, 504 -> "Serviço temporariamente indisponível."
                else -> "Erro do servidor (${throwable.code()})."
            }
            else -> throwable.message?.takeIf { it.isNotBlank() } ?: "Ocorreu um erro inesperado."
        }
    }
}