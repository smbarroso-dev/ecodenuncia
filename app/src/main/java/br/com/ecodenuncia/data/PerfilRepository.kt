package br.com.ecodenuncia.data

import android.content.Context
import br.com.ecodenuncia.central.TarefaCentralWorker
import org.json.JSONObject
import java.util.UUID

/**
 * Dados de referência de quem faz a denúncia (sem cadastro e sem senha).
 * Ficam guardados só neste aparelho e são enviados à central junto com as denúncias.
 */
data class PerfilDenunciante(
    val nome: String,
    val telefone: String,
    val email: String,
    val cidade: String,
    val bairro: String,
    /** Momento em que a pessoa aceitou o aviso de privacidade (LGPD). */
    val consentimentoEm: Long,
    val versaoTermo: String,
) {
    val primeiroNome: String get() = nome.trim().substringBefore(" ")
}

class PerfilRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("perfil_denunciante", Context.MODE_PRIVATE)

    /** Identificador aleatório do aparelho (não é o IMEI nem nenhum dado do celular). */
    val deviceId: String
        @Synchronized get() = prefs.getString(K_DEVICE, null)
            ?: UUID.randomUUID().toString().also { prefs.edit().putString(K_DEVICE, it).apply() }

    /** Perfil salvo, ou null se a pessoa ainda não se identificou (ou se o termo mudou de versão). */
    fun carregar(): PerfilDenunciante? {
        val nome = prefs.getString(K_NOME, null) ?: return null
        val versao = prefs.getString(K_VERSAO, "").orEmpty()
        val consentimento = prefs.getLong(K_CONSENTIMENTO, 0L)
        if (consentimento <= 0L || versao != VERSAO_TERMO) return null
        return PerfilDenunciante(
            nome = nome,
            telefone = prefs.getString(K_TELEFONE, "").orEmpty(),
            email = prefs.getString(K_EMAIL, "").orEmpty(),
            cidade = prefs.getString(K_CIDADE, "").orEmpty(),
            bairro = prefs.getString(K_BAIRRO, "").orEmpty(),
            consentimentoEm = consentimento,
            versaoTermo = versao,
        )
    }

    fun salvar(perfil: PerfilDenunciante) {
        prefs.edit()
            .putString(K_NOME, perfil.nome)
            .putString(K_TELEFONE, perfil.telefone)
            .putString(K_EMAIL, perfil.email)
            .putString(K_CIDADE, perfil.cidade)
            .putString(K_BAIRRO, perfil.bairro)
            .putLong(K_CONSENTIMENTO, perfil.consentimentoEm)
            .putString(K_VERSAO, perfil.versaoTermo)
            .apply()
    }

    /** Registra na central que esta pessoa entrou no app (controle de acessos do painel ADM). */
    fun registrarAcesso() {
        val perfil = carregar() ?: return
        TarefaCentralWorker.agendar(appContext, "registrarAcesso", jsonDoPerfil(perfil), "acesso")
    }

    /**
     * Revogação do consentimento (LGPD, art. 18): apaga os dados deste aparelho
     * e envia à central um pedido de exclusão dos dados pessoais.
     */
    fun revogarConsentimento() {
        val perfil = carregar()
        val pedido = JSONObject()
            .put("deviceId", deviceId)
            .put("nome", perfil?.nome.orEmpty())
            .put("telefone", perfil?.telefone.orEmpty())
            .put("email", perfil?.email.orEmpty())
            .put("pedido", "Revogação do consentimento e exclusão dos dados pessoais")
        TarefaCentralWorker.agendar(appContext, "solicitarExclusao", pedido, "exclusao")
        prefs.edit().clear().apply() // um novo identificador de aparelho será criado
    }

    fun jsonDoPerfil(perfil: PerfilDenunciante): JSONObject = JSONObject()
        .put("deviceId", deviceId)
        .put("nome", perfil.nome)
        .put("telefone", perfil.telefone)
        .put("email", perfil.email)
        .put("cidade", perfil.cidade)
        .put("bairro", perfil.bairro)
        .put("consentimentoEm", perfil.consentimentoEm)
        .put("versaoTermo", perfil.versaoTermo)

    companion object {
        /** Mude a versão quando alterar o texto do aviso de privacidade: todos aceitam de novo. */
        const val VERSAO_TERMO = "1.0"

        private const val K_DEVICE = "device_id"
        private const val K_NOME = "nome"
        private const val K_TELEFONE = "telefone"
        private const val K_EMAIL = "email"
        private const val K_CIDADE = "cidade"
        private const val K_BAIRRO = "bairro"
        private const val K_CONSENTIMENTO = "consentimento_em"
        private const val K_VERSAO = "versao_termo"
    }
}
