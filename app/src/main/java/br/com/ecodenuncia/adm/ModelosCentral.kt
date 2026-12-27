package br.com.ecodenuncia.adm

import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.data.model.Gravidade
import br.com.ecodenuncia.util.Formatadores
import org.json.JSONArray
import org.json.JSONObject

/** Sessão do administrador neste aparelho (token devolvido pela central). */
data class SessaoAdm(val token: String, val email: String, val nome: String, val principal: Boolean)

data class DenunciaCentral(
    val numero: Long,
    val uid: String,
    val dataHora: Long,
    val status: String,
    val nome: String,
    val telefone: String,
    val email: String,
    val cidadeDenunciante: String,
    val bairroDenunciante: String,
    val deviceId: String,
    val latitude: Double,
    val longitude: Double,
    val rua: String,
    val bairro: String,
    val cidade: String,
    val uf: String,
    val danos: List<DanoAmbiental>,
    val outroDano: String,
    val gravidade: Gravidade?,
    val descricao: String,
    val qtdFotos: Int,
    val pastaUrl: String,
) {
    /** Ex.: "Centro – Fortaleza/CE" (ou as coordenadas, se não houver endereço). */
    val local: String
        get() = listOf(bairro, listOf(cidade, uf).filter { it.isNotBlank() }.joinToString("/"))
            .filter { it.isNotBlank() }
            .joinToString(" – ")
            .ifBlank { Formatadores.coordenadas(latitude, longitude) }

    val enderecoCompleto: String
        get() = listOf(rua, bairro, listOf(cidade, uf).filter { it.isNotBlank() }.joinToString("/"))
            .filter { it.isNotBlank() }
            .joinToString(", ")

    val danosTexto: String
        get() = danos.joinToString(", ") { it.rotulo } + if (outroDano.isNotBlank()) " ($outroDano)" else ""
}

data class FotoCentral(
    val uid: String,
    val indice: Int,
    val arquivo: String,
    val arquivoId: String,
    val miniaturaId: String,
    val latitude: Double,
    val longitude: Double,
    val precisao: Double,
    val dataHora: Long,
    val endereco: String,
)

data class DenuncianteCentral(
    val deviceId: String,
    val nome: String,
    val telefone: String,
    val email: String,
    val cidade: String,
    val bairro: String,
    val consentimentoEm: Long,
    val primeiroAcesso: Long,
    val ultimoAcesso: Long,
    val denuncias: Int,
)

data class AcessoCentral(val dataHora: Long, val tipo: String, val quem: String, val cidade: String, val bairro: String)

data class AdminCentral(
    val email: String,
    val nome: String,
    val principal: Boolean,
    val ativo: Boolean,
    val adicionadoPor: String,
    val adicionadoEm: Long,
)

data class PedidoLgpd(val dataHora: Long, val nome: String, val contato: String, val pedido: String)

/** Tudo que o painel ADM mostra, carregado da central de uma vez. */
data class PainelDados(
    val denuncias: List<DenunciaCentral>,
    val fotos: List<FotoCentral>,
    val denunciantes: List<DenuncianteCentral>,
    val acessos: List<AcessoCentral>,
    val admins: List<AdminCentral>,
    val pedidosLgpd: List<PedidoLgpd>,
    val planilhaUrl: String,
) {
    private val fotosPorUid: Map<String, List<FotoCentral>> = fotos.groupBy { it.uid }.mapValues { (_, l) -> l.sortedBy { it.indice } }

    fun fotosDe(uid: String): List<FotoCentral> = fotosPorUid[uid].orEmpty()

    companion object {
        fun de(json: JSONObject) = PainelDados(
            denuncias = json.optJSONArray("denuncias").objetos().map { o ->
                DenunciaCentral(
                    numero = o.optLong("numero"),
                    uid = o.optString("uid"),
                    dataHora = o.optLong("dataHora"),
                    status = o.optString("status").ifBlank { "Nova" },
                    nome = o.optString("nome"),
                    telefone = o.optString("telefone"),
                    email = o.optString("email"),
                    cidadeDenunciante = o.optString("cidadeDenunciante"),
                    bairroDenunciante = o.optString("bairroDenunciante"),
                    deviceId = o.optString("deviceId"),
                    latitude = o.optDouble("latitude", 0.0),
                    longitude = o.optDouble("longitude", 0.0),
                    rua = o.optString("rua"),
                    bairro = o.optString("bairro"),
                    cidade = o.optString("cidade"),
                    uf = o.optString("uf"),
                    danos = o.optJSONArray("danos").textos().mapNotNull { DanoAmbiental.porCodigo(it) },
                    outroDano = o.optString("outroDano"),
                    gravidade = Gravidade.porTexto(o.optString("gravidade")),
                    descricao = o.optString("descricao"),
                    qtdFotos = o.optInt("qtdFotos"),
                    pastaUrl = o.optString("pastaUrl"),
                )
            }.sortedByDescending { it.dataHora },
            fotos = json.optJSONArray("fotos").objetos().map { o ->
                FotoCentral(
                    uid = o.optString("uid"),
                    indice = o.optInt("indice"),
                    arquivo = o.optString("arquivo"),
                    arquivoId = o.optString("arquivoId"),
                    miniaturaId = o.optString("miniaturaId"),
                    latitude = o.optDouble("latitude", 0.0),
                    longitude = o.optDouble("longitude", 0.0),
                    precisao = o.optDouble("precisao", 0.0),
                    dataHora = o.optLong("dataHora"),
                    endereco = o.optString("endereco"),
                )
            },
            denunciantes = json.optJSONArray("denunciantes").objetos().map { o ->
                DenuncianteCentral(
                    deviceId = o.optString("deviceId"),
                    nome = o.optString("nome"),
                    telefone = o.optString("telefone"),
                    email = o.optString("email"),
                    cidade = o.optString("cidade"),
                    bairro = o.optString("bairro"),
                    consentimentoEm = o.optLong("consentimentoEm"),
                    primeiroAcesso = o.optLong("primeiroAcesso"),
                    ultimoAcesso = o.optLong("ultimoAcesso"),
                    denuncias = o.optInt("denuncias"),
                )
            }.sortedByDescending { it.ultimoAcesso },
            acessos = json.optJSONArray("acessos").objetos().map { o ->
                AcessoCentral(o.optLong("dataHora"), o.optString("tipo"), o.optString("quem"), o.optString("cidade"), o.optString("bairro"))
            }.sortedByDescending { it.dataHora },
            admins = json.optJSONArray("admins").objetos().map { o ->
                AdminCentral(
                    email = o.optString("email"),
                    nome = o.optString("nome"),
                    principal = o.optBoolean("principal"),
                    ativo = o.optBoolean("ativo"),
                    adicionadoPor = o.optString("adicionadoPor"),
                    adicionadoEm = o.optLong("adicionadoEm"),
                )
            },
            pedidosLgpd = json.optJSONArray("pedidosLgpd").objetos().map { o ->
                PedidoLgpd(o.optLong("dataHora"), o.optString("nome"), o.optString("contato"), o.optString("pedido"))
            }.sortedByDescending { it.dataHora },
            planilhaUrl = json.optString("planilhaUrl"),
        )
    }
}

private fun JSONArray?.objetos(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

private fun JSONArray?.textos(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter { it.isNotBlank() }
