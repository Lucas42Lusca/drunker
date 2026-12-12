package com.example.drunker.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Erro com uma mensagem já pronta para mostrar ao utilizador. */
class ApiError(message: String) : Exception(message)

/**
 * Corre um pedido de rede e NUNCA deixa a app rebentar:
 * devolve Result.success(valor) ou Result.failure(ApiError("mensagem simpática")).
 */
suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e                                       // o ecrã foi fechado: deixar cancelar
    } catch (e: HttpException) {
        Result.failure(ApiError(friendlyMessage(e)))
    } catch (e: IOException) {
        Result.failure(ApiError("Sem ligação ao servidor. Verifica a Internet."))
    } catch (e: Exception) {
        Result.failure(ApiError("Erro inesperado: ${e.message}"))
    }
}

/** Para rotas que devolvem Response<Unit>: transforma "código de erro" em exceção. */
fun Response<Unit>.throwIfError() {
    if (!isSuccessful) throw HttpException(this)
}

private fun friendlyMessage(e: HttpException): String {
    // O FastAPI manda erros assim: {"detail": "Esse nome de utilizador já existe"}
    val detail = runCatching {
        val body = e.response()?.errorBody()?.string() ?: return@runCatching null
        AppJson.parseToJsonElement(body).jsonObject["detail"]?.jsonPrimitive?.content
    }.getOrNull()
    return when {
        detail != null -> detail
        e.code() == 401 -> "Precisas de iniciar sessão."
        e.code() == 422 -> "Há dados inválidos no formulário."
        e.code() == 503 -> "Serviço temporariamente indisponível."
        else -> "Erro do servidor (${e.code()})."
    }
}
