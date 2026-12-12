package com.example.drunker.device

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** Pede UMA localização ao Fused Location Provider (GPS + Wi-Fi + rede, o melhor disponível). */
class LocationProvider(private val context: Context) {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

    /** Devolve a localização atual, ou null (sem permissão, GPS desligado, sem sinal...). */
    @SuppressLint("MissingPermission")   // verificamos a permissão na primeira linha
    suspend fun currentLocation(): Location? {
        if (!hasPermission()) return null
        return try {
            client.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,       // é um pedido único: vale a pena ser preciso
                CancellationTokenSource().token,
            ).await() ?: client.lastLocation.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
}
