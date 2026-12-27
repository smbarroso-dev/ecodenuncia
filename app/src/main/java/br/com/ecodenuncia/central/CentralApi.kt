package br.com.ecodenuncia.central

import br.com.ecodenuncia.BuildConfig
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Erro devolvido pela central. [definitiva] = não adianta tentar de novo. */
class CentralException(val codigo: String, mensagem: String, val definitiva: Boolean) : Exception(mensagem)

/**
 * Comunicação com a central de dados (Google Apps Script publicado como "App da Web"
 * na conta do e-mail padrão). Cada chamada é um POST com JSON e devolve JSON.
 *
 * Deve ser chamada FORA da thread principal (use Dispatchers.IO).
 */
class CentralApi(private val url: String, private val chave: String) {

    val configurada: Boolean
        get() = url.startsWith("https://") && chave.isNotBlank()

    fun chamar(acao: String, dados: JSONObject = JSONObject(), tempoLeituraMs: Int = 120_000): JSONObject {
        if (!configurada) {
            throw CentralException(
                "nao_configurada",
                "Central de dados não configurada. Preencha CENTRAL_URL e CENTRAL_CHAVE no local.properties.",
                definitiva = true,
            )
        }
        dados.put("acao", acao)
        dados.put("chave", chave)
        dados.put("versaoApp", BuildConfig.VERSION_NAME)
        val corpo = dados.toString().toByteArray(Charsets.UTF_8)

        // O Google responde ao POST com um redirecionamento (302) para buscar o resultado.
        // Tratamos isso manualmente para funcionar igual em todas as versões do Android.
        var conexao = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            instanceFollowRedirects = false
            connectTimeout = 20_000
            readTimeout = tempoLeituraMs
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            conexao.outputStream.use { it.write(corpo) }
            var codigo = conexao.responseCode
            if (codigo in 300..399) {
                val destino = conexao.getHeaderField("Location") ?: throw IOException("Redirecionamento sem destino")
                conexao.disconnect()
                conexao = (URL(destino).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 20_000
                    readTimeout = tempoLeituraMs
                }
                codigo = conexao.responseCode
            }
            val fluxo = if (codigo in 200..299) conexao.inputStream else conexao.errorStream
            val texto = fluxo?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (codigo !in 200..299) throw IOException("A central respondeu HTTP $codigo")

            val json = try {
                JSONObject(texto)
            } catch (e: JSONException) {
                throw IOException("Resposta inesperada da central. Confira a CENTRAL_URL e se o script foi implantado como App da Web.")
            }
            if (!json.optBoolean("ok")) {
                val erro = json.optString("erro", "erro")
                val mensagem = json.optString("mensagem").ifBlank { "Erro na central ($erro)." }
                throw CentralException(erro, mensagem, definitiva = erro in ERROS_DEFINITIVOS)
            }
            return json
        } finally {
            conexao.disconnect()
        }
    }

    private companion object {
        val ERROS_DEFINITIVOS = setOf(
            "nao_configurada", "chave_invalida", "acao_desconhecida", "requisicao_invalida",
        )
    }
}
