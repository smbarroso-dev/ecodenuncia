package br.com.ecodenuncia.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.concurrent.TimeUnit

/** Fornece a localização do GPS em tempo real (Fused Location Provider do Google). */
class LocationHelper(context: Context) {

    private val appContext = context.applicationContext
    private val client = LocationServices.getFusedLocationProviderClient(appContext)

    fun temPermissaoPrecisa(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** true se a localização (GPS) do aparelho estiver ligada nas configurações. */
    fun localizacaoAtiva(): Boolean {
        val manager = appContext.getSystemService(LocationManager::class.java) ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    /** Emite uma nova posição a cada ~2 s enquanto alguém estiver coletando o Flow. */
    @SuppressLint("MissingPermission") // a permissão é verificada antes, na tela
    fun atualizacoes(intervaloMs: Long = 2_000L): Flow<Location> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervaloMs)
            .setMinUpdateIntervalMillis(1_000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it) }
            }
        }

        // Usa a última posição conhecida apenas se for recente (evita marcar o lugar errado)
        client.lastLocation.addOnSuccessListener { ultima ->
            if (ultima != null && ehRecente(ultima)) trySend(ultima)
        }
        client.requestLocationUpdates(request, callback, Looper.getMainLooper())

        awaitClose { client.removeLocationUpdates(callback) }
    }

    private fun ehRecente(local: Location): Boolean {
        val idadeNs = SystemClock.elapsedRealtimeNanos() - local.elapsedRealtimeNanos
        return idadeNs < TimeUnit.MINUTES.toNanos(2)
    }
}
