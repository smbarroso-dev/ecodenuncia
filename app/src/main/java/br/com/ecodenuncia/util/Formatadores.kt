package br.com.ecodenuncia.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatadores {

    private val ptBR: Locale = Locale.forLanguageTag("pt-BR")

    fun data(millis: Long): String = SimpleDateFormat("dd/MM/yyyy", ptBR).format(Date(millis))

    fun hora(millis: Long): String = SimpleDateFormat("HH:mm:ss", ptBR).format(Date(millis))

    fun dataHora(millis: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", ptBR).format(Date(millis))

    fun dataHoraCurta(millis: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", ptBR).format(Date(millis))

    /** Coordenadas sempre com ponto decimal, ex.: "-3.731862, -38.526669". */
    fun coordenadas(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.6f, %.6f", latitude, longitude)

    fun precisao(metros: Float): String = "±${metros.roundToInt()} m"

    fun linkMapa(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f", latitude, longitude)

    fun somenteDigitos(texto: String): String = texto.filter { it.isDigit() }
}
