package br.com.ecodenuncia.adm.relatorio

import br.com.ecodenuncia.adm.DenunciaCentral
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.util.Celula
import br.com.ecodenuncia.util.Formatadores
import br.com.ecodenuncia.util.XlsxWriter
import java.io.File

/**
 * Relatório em Excel para os órgãos competentes: uma linha por denúncia,
 * uma coluna "Sim/Não" por tipo de dano e filtros já ativados.
 * Os dados pessoais dos denunciantes só entram se o ADM marcar essa opção (LGPD: minimização).
 */
object RelatorioExcel {

    fun gerar(destino: File, denuncias: List<DenunciaCentral>, incluirDadosPessoais: Boolean) {
        val pessoais = if (incluirDadosPessoais) {
            listOf("Denunciante", "Telefone", "E-mail", "Cidade do denunciante", "Bairro do denunciante")
        } else {
            emptyList()
        }
        val cabecalho = listOf(
            "Nº", "Data/hora", "Status", "Rua", "Bairro", "Cidade", "UF", "Latitude", "Longitude",
        ) + DanoAmbiental.entries.map { it.rotulo } +
            listOf("Outro dano (qual)", "Gravidade", "Descrição", "Qtd. fotos", "Ver no mapa", "Pasta no Drive") +
            pessoais

        val linhas = denuncias.map { d ->
            listOf(
                Celula.Numero(d.numero.toDouble()),
                Celula.DataHora(d.dataHora),
                Celula.Texto(d.status),
                Celula.Texto(d.rua),
                Celula.Texto(d.bairro),
                Celula.Texto(d.cidade),
                Celula.Texto(d.uf),
                Celula.Numero(d.latitude, seisCasasDecimais = true),
                Celula.Numero(d.longitude, seisCasasDecimais = true),
            ) + DanoAmbiental.entries.map { Celula.Texto(if (it in d.danos) "Sim" else "Não") } +
                listOf(
                    Celula.Texto(d.outroDano),
                    Celula.Texto(d.gravidade?.rotulo.orEmpty()),
                    Celula.Texto(d.descricao),
                    Celula.Numero(d.qtdFotos.toDouble()),
                    Celula.Link(Formatadores.linkMapa(d.latitude, d.longitude), "Abrir no mapa"),
                    if (d.pastaUrl.isNotBlank()) Celula.Link(d.pastaUrl, "Abrir pasta") else Celula.Vazia,
                ) +
                if (incluirDadosPessoais) {
                    listOf(
                        Celula.Texto(d.nome),
                        Celula.Texto(d.telefone),
                        Celula.Texto(d.email),
                        Celula.Texto(d.cidadeDenunciante),
                        Celula.Texto(d.bairroDenunciante),
                    )
                } else {
                    emptyList()
                }
        }
        XlsxWriter.escrever(destino, "Denúncias", cabecalho, linhas)
    }
}
