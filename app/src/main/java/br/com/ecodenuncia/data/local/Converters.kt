package br.com.ecodenuncia.data.local

import androidx.room.TypeConverter
import br.com.ecodenuncia.data.model.DanoAmbiental

/** Salva a lista de danos como texto: "DESMATAMENTO,QUEIMADA". */
class Converters {
    @TypeConverter
    fun danosParaTexto(danos: List<DanoAmbiental>): String =
        danos.joinToString(",") { it.name }

    @TypeConverter
    fun textoParaDanos(texto: String): List<DanoAmbiental> =
        if (texto.isBlank()) emptyList()
        else texto.split(",").mapNotNull { nome -> DanoAmbiental.entries.find { it.name == nome } }
}
