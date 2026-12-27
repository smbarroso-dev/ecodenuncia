package br.com.ecodenuncia.data.model

/**
 * Características (tipos de dano ambiental) que o denunciante pode marcar.
 *
 * Para adicionar, remover ou renomear categorias, basta editar esta lista:
 * a tela de classificação, os filtros do mapa, o painel ADM e as planilhas
 * são gerados automaticamente a partir dela.
 *
 * Atenção: o nome da constante (ex.: DESMATAMENTO) é o que fica salvo no banco
 * e na central. Se renomear uma constante já usada, as denúncias antigas perdem essa marcação.
 */
enum class DanoAmbiental(val rotulo: String) {
    DESMATAMENTO("Desmatamento"),
    QUEIMADA("Queimada / incêndio"),
    LIXO("Descarte irregular de lixo"),
    ESGOTO("Esgoto a céu aberto"),
    POLUICAO_AGUA("Poluição da água"),
    POLUICAO_AR("Poluição do ar"),
    EROSAO("Erosão do solo"),
    ASSOREAMENTO("Assoreamento"),
    OCUPACAO_IRREGULAR("Ocupação irregular / APP"),
    FAUNA("Caça ou maus-tratos à fauna"),
    MINERACAO("Extração mineral irregular"),
    OUTRO("Outro");

    companion object {
        fun porCodigo(codigo: String): DanoAmbiental? = entries.find { it.name == codigo.trim() }
    }
}

/** Gravidade percebida. O raio define o tamanho da área vermelha no mapa. */
enum class Gravidade(val rotulo: String, val raioMetros: Double) {
    BAIXA("Baixa", 40.0),
    MEDIA("Média", 80.0),
    ALTA("Alta", 150.0);

    companion object {
        /** Aceita o código (MEDIA) ou o rótulo (Média). */
        fun porTexto(texto: String): Gravidade? =
            entries.find { it.name.equals(texto.trim(), true) || it.rotulo.equals(texto.trim(), true) }
    }
}

/** Situação do envio da denúncia deste aparelho para a central de dados. */
enum class StatusEnvio(val rotulo: String) {
    PENDENTE("Aguardando envio"),
    ENVIADA("Enviada à central"),
    FALHOU("Falha no envio"),
}

/** Situação da denúncia na análise feita pelos administradores (painel ADM). */
object StatusAnalise {
    const val NOVA = "Nova"
    val TODOS = listOf(NOVA, "Em análise", "Encaminhada", "Concluída")
}
