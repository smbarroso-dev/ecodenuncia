package br.com.ecodenuncia.util

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** Endereço aproximado de um ponto (rua, número, bairro, cidade, UF). */
data class Endereco(
    val rua: String = "",
    val numero: String = "",
    val bairro: String = "",
    val cidade: String = "",
    val uf: String = "",
) {
    val ruaComNumero: String get() = listOf(rua, numero).filter { it.isNotBlank() }.joinToString(", ")

    /** Ex.: "Rua das Flores, 120 — Centro" */
    val linha1: String get() = listOf(ruaComNumero, bairro).filter { it.isNotBlank() }.joinToString(" — ")

    /** Ex.: "Fortaleza – CE" */
    val linha2: String get() = listOf(cidade, uf).filter { it.isNotBlank() }.joinToString(" – ")

    val completo: String get() = listOf(linha1, linha2).filter { it.isNotBlank() }.joinToString(", ")
}

/**
 * Descobre a rua e o bairro a partir das coordenadas do GPS (geocodificação reversa do Android).
 * Precisa de internet; sem internet, devolve null e a foto sai só com as coordenadas.
 */
class EnderecoHelper(context: Context) {

    private val appContext = context.applicationContext
    private var cache: Pair<Location, Endereco>? = null

    suspend fun buscar(latitude: Double, longitude: Double, tempoMaximoMs: Long = 5_000): Endereco? {
        cache?.let { (local, endereco) ->
            val distancia = FloatArray(1)
            Location.distanceBetween(local.latitude, local.longitude, latitude, longitude, distancia)
            if (distancia[0] < 25f) return endereco // mesmo lugar: reaproveita
        }
        if (!Geocoder.isPresent()) return null
        val endereco = withTimeoutOrNull(tempoMaximoMs) { consultar(latitude, longitude) } ?: return null
        val local = Location("cache").apply {
            this.latitude = latitude
            this.longitude = longitude
        }
        cache = local to endereco
        return endereco
    }

    private suspend fun consultar(latitude: Double, longitude: Double): Endereco? {
        val geocoder = Geocoder(appContext, Locale.forLanguageTag("pt-BR"))
        val resultado: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                    override fun onGeocode(enderecos: MutableList<Address>) {
                        if (cont.isActive) cont.resume(enderecos.firstOrNull())
                    }

                    override fun onError(mensagem: String?) {
                        if (cont.isActive) cont.resume(null)
                    }
                })
            }
        } else {
            withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                } catch (e: Exception) {
                    null
                }
            }
        }
        return resultado?.let(::converter)
    }

    private fun converter(a: Address) = Endereco(
        rua = a.thoroughfare.orEmpty(),
        numero = a.subThoroughfare.orEmpty(),
        bairro = a.subLocality.orEmpty(),
        cidade = (a.locality ?: a.subAdminArea).orEmpty(),
        uf = siglaUf(a.adminArea.orEmpty()),
    )

    private fun siglaUf(estado: String): String = UFS[estado.trim()] ?: estado.trim()

    private companion object {
        val UFS = mapOf(
            "Acre" to "AC", "Alagoas" to "AL", "Amapá" to "AP", "Amazonas" to "AM", "Bahia" to "BA",
            "Ceará" to "CE", "Distrito Federal" to "DF", "Espírito Santo" to "ES", "Goiás" to "GO",
            "Maranhão" to "MA", "Mato Grosso" to "MT", "Mato Grosso do Sul" to "MS", "Minas Gerais" to "MG",
            "Pará" to "PA", "Paraíba" to "PB", "Paraná" to "PR", "Pernambuco" to "PE", "Piauí" to "PI",
            "Rio de Janeiro" to "RJ", "Rio Grande do Norte" to "RN", "Rio Grande do Sul" to "RS",
            "Rondônia" to "RO", "Roraima" to "RR", "Santa Catarina" to "SC", "São Paulo" to "SP",
            "Sergipe" to "SE", "Tocantins" to "TO",
        )
    }
}
