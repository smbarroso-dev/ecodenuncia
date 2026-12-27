package br.com.ecodenuncia.central

import br.com.ecodenuncia.data.local.DenunciaComFotos
import br.com.ecodenuncia.data.local.fotosOrdenadas
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.util.Celula
import br.com.ecodenuncia.util.Formatadores
import br.com.ecodenuncia.util.XlsxWriter
import java.io.File
import kotlin.math.roundToInt

/**
 * Planilha Excel de UMA denúncia (vai para o Drive e em anexo no e-mail):
 * uma linha por imagem, com uma coluna "Sim/Não" para cada tipo de dano.
 */
object PlanilhaDenuncia {

    fun nomeFoto(indice: Int) = "foto_${indice + 1}.png"

    fun gerar(destino: File, completa: DenunciaComFotos) {
        val d = completa.denuncia
        val cabecalho = listOf(
            "Código da denúncia", "Data/hora da denúncia", "Denunciante", "Telefone", "E-mail",
            "Cidade do denunciante", "Bairro do denunciante", "Arquivo da imagem", "Data/hora da foto",
            "Endereço da foto", "Latitude", "Longitude", "Precisão GPS (m)",
        ) + DanoAmbiental.entries.map { it.rotulo } +
            listOf("Outro dano (qual)", "Gravidade", "Descrição", "Ver no mapa")

        val linhas = completa.fotosOrdenadas().mapIndexed { i, foto ->
            listOf(
                Celula.Texto(d.uid),
                Celula.DataHora(d.dataHora),
                Celula.Texto(d.denuncianteNome),
                Celula.Texto(d.denuncianteTelefone),
                Celula.Texto(d.denuncianteEmail),
                Celula.Texto(d.denuncianteCidade),
                Celula.Texto(d.denuncianteBairro),
                Celula.Texto(nomeFoto(i)),
                Celula.DataHora(foto.dataHora),
                Celula.Texto(foto.endereco),
                Celula.Numero(foto.latitude, seisCasasDecimais = true),
                Celula.Numero(foto.longitude, seisCasasDecimais = true),
                Celula.Numero((foto.precisaoMetros * 10).roundToInt() / 10.0),
            ) + DanoAmbiental.entries.map { dano -> Celula.Texto(if (dano in d.danos) "Sim" else "Não") } +
                listOf(
                    Celula.Texto(d.outroDano),
                    Celula.Texto(d.gravidade.rotulo),
                    Celula.Texto(d.descricao),
                    Celula.Link(Formatadores.linkMapa(foto.latitude, foto.longitude), "Abrir no mapa"),
                )
        }
        XlsxWriter.escrever(destino, "Denúncia", cabecalho, linhas)
    }
}
