package br.com.ecodenuncia.adm.relatorio

import br.com.ecodenuncia.adm.DenunciaCentral
import br.com.ecodenuncia.data.model.DanoAmbiental

enum class Periodo(val rotulo: String, val dias: Int?) {
    SEMANA("Últimos 7 dias", 7),
    MES("Últimos 30 dias", 30),
    TRIMESTRE("Últimos 90 dias", 90),
    ANO("Últimos 12 meses", 365),
    TUDO("Todo o período", null),
}

/** Filtros escolhidos na aba "Relatórios" do painel ADM. */
data class FiltroRelatorio(
    val periodo: Periodo = Periodo.MES,
    val dano: DanoAmbiental? = null,
    val status: String? = null,
    val incluirDadosPessoais: Boolean = false,
    val incluirFotos: Boolean = true,
) {
    fun aplicar(lista: List<DenunciaCentral>, agora: Long = System.currentTimeMillis()): List<DenunciaCentral> {
        val inicio = periodo.dias?.let { agora - it * 86_400_000L }
        return lista.filter { d ->
            (inicio == null || d.dataHora >= inicio) &&
                (dano == null || dano in d.danos) &&
                (status == null || d.status == status)
        }.sortedBy { it.dataHora }
    }

    val descricao: String
        get() = listOf(
            "Período: ${periodo.rotulo}",
            "Tipo de dano: ${dano?.rotulo ?: "todos"}",
            "Status: ${status ?: "todos"}",
        ).joinToString(" · ")
}
