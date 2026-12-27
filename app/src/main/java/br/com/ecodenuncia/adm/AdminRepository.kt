package br.com.ecodenuncia.adm

import android.content.Context
import android.util.Base64
import br.com.ecodenuncia.central.CentralApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Acesso do administrador à central: login por código enviado ao e-mail,
 * leitura dos dados, fotos, mudança de status e cadastro de outros administradores.
 * Os dados ficam sempre na conta do e-mail padrão; aqui só existe uma "sessão".
 */
class AdminRepository(context: Context, private val api: CentralApi) {

    private val prefs = context.applicationContext.getSharedPreferences("sessao_adm", Context.MODE_PRIVATE)
    private val pastaCache = File(context.applicationContext.cacheDir, "fotos_adm")

    val centralConfigurada: Boolean get() = api.configurada

    val sessao: SessaoAdm?
        get() {
            val token = prefs.getString(K_TOKEN, null) ?: return null
            return SessaoAdm(
                token = token,
                email = prefs.getString(K_EMAIL, "").orEmpty(),
                nome = prefs.getString(K_NOME, "").orEmpty(),
                principal = prefs.getBoolean(K_PRINCIPAL, false),
            )
        }

    suspend fun solicitarCodigo(email: String) = io {
        api.chamar("adminSolicitarCodigo", JSONObject().put("email", email.trim().lowercase()))
        Unit
    }

    suspend fun validarCodigo(email: String, codigo: String): SessaoAdm = io {
        val r = api.chamar(
            "adminValidarCodigo",
            JSONObject().put("email", email.trim().lowercase()).put("codigo", codigo.trim()),
        )
        val sessao = SessaoAdm(
            token = r.getString("token"),
            email = r.optString("email"),
            nome = r.optString("nome"),
            principal = r.optBoolean("principal"),
        )
        prefs.edit()
            .putString(K_TOKEN, sessao.token)
            .putString(K_EMAIL, sessao.email)
            .putString(K_NOME, sessao.nome)
            .putBoolean(K_PRINCIPAL, sessao.principal)
            .apply()
        sessao
    }

    suspend fun carregarPainel(): PainelDados = io {
        PainelDados.de(api.chamar("adminDados", comToken(), tempoLeituraMs = 180_000))
    }

    /** Baixa uma foto (ou miniatura) da central, guardando uma cópia temporária no aparelho. */
    suspend fun foto(arquivoId: String): File = io {
        pastaCache.mkdirs()
        val arquivo = File(pastaCache, arquivoId.replace(Regex("[^\\w-]"), "_"))
        if (!arquivo.exists() || arquivo.length() == 0L) {
            val r = api.chamar("adminFoto", comToken().put("arquivoId", arquivoId), tempoLeituraMs = 180_000)
            arquivo.writeBytes(Base64.decode(r.getString("base64"), Base64.DEFAULT))
        }
        arquivo
    }

    suspend fun atualizarStatus(uid: String, status: String) = io {
        api.chamar("adminAtualizarStatus", comToken().put("uid", uid).put("status", status))
        Unit
    }

    suspend fun adicionarAdmin(email: String, nome: String) = io {
        api.chamar("adminAdicionar", comToken().put("email", email.trim().lowercase()).put("nome", nome.trim()))
        Unit
    }

    suspend fun removerAdmin(email: String) = io {
        api.chamar("adminRemover", comToken().put("email", email))
        Unit
    }

    suspend fun sair() {
        io { runCatching { api.chamar("adminSair", comToken()) } }
        limparSessao()
    }

    /** Apaga a sessão e as fotos guardadas temporariamente (dados pessoais) deste aparelho. */
    fun limparSessao() {
        prefs.edit().clear().apply()
        pastaCache.deleteRecursively()
    }

    private fun comToken() = JSONObject().put("token", sessao?.token.orEmpty())

    private suspend fun <T> io(bloco: () -> T): T = withContext(Dispatchers.IO) { bloco() }

    private companion object {
        const val K_TOKEN = "token"
        const val K_EMAIL = "email"
        const val K_NOME = "nome"
        const val K_PRINCIPAL = "principal"
    }
}
