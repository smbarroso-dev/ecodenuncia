package br.com.ecodenuncia.ui.adm

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.ecodenuncia.adm.AdminRepository
import br.com.ecodenuncia.adm.DenunciaCentral
import br.com.ecodenuncia.adm.PainelDados
import br.com.ecodenuncia.adm.SessaoAdm
import br.com.ecodenuncia.adm.relatorio.FiltroRelatorio
import br.com.ecodenuncia.adm.relatorio.RelatorioExcel
import br.com.ecodenuncia.adm.relatorio.RelatorioPdf
import br.com.ecodenuncia.central.CentralException
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Relatório pronto para compartilhar. */
data class RelatorioGerado(val arquivo: File, val mime: String, val assunto: String)

enum class AbaAdm(val titulo: String) {
    RESUMO("Resumo"),
    DENUNCIAS("Denúncias"),
    MAPA("Mapa"),
    ACESSOS("Acessos"),
    RELATORIOS("Relatórios"),
    ADMINISTRADORES("Administradores"),
}

class AdmViewModel(
    app: Application,
    private val repo: AdminRepository,
) : AndroidViewModel(app) {

    val sessao: SessaoAdm? = repo.sessao

    var dados by mutableStateOf<PainelDados?>(null)
        private set
    var carregando by mutableStateOf(false)
        private set
    var erro by mutableStateOf<String?>(null)
        private set
    var mensagem by mutableStateOf<String?>(null)
        private set
    /** A central recusou o token: volta para o login. */
    var sessaoExpirada by mutableStateOf(false)
        private set

    var aba by mutableIntStateOf(0)

    // ---- Denúncias
    var filtroStatus by mutableStateOf<String?>(null)
    var busca by mutableStateOf("")
    var denunciaAberta by mutableStateOf<String?>(null)
        private set

    // ---- Mapa
    var filtroDanoMapa by mutableStateOf<DanoAmbiental?>(null)
    var selecionadaMapa by mutableStateOf<String?>(null)

    // ---- Relatórios
    var filtroRelatorio by mutableStateOf(FiltroRelatorio())
    var progressoRelatorio by mutableStateOf<String?>(null)
        private set
    var relatorioGerado by mutableStateOf<RelatorioGerado?>(null)
        private set

    init {
        if (sessao == null) sessaoExpirada = true else carregar()
    }

    fun carregar() {
        if (carregando) return
        executar(mostrarCarregando = true) {
            dados = repo.carregarPainel()
            erro = null
        }
    }

    /** Lista da aba "Denúncias" com filtro de status e busca por texto. */
    fun denunciasFiltradas(): List<DenunciaCentral> {
        val termo = busca.trim().lowercase()
        return dados?.denuncias.orEmpty().filter { d ->
            (filtroStatus == null || d.status == filtroStatus) &&
                (termo.isEmpty() || listOf(d.numero.toString(), d.rua, d.bairro, d.cidade, d.nome, d.danosTexto)
                    .any { it.lowercase().contains(termo) })
        }
    }

    fun abrirDenuncia(uid: String?) {
        denunciaAberta = uid
    }

    suspend fun foto(arquivoId: String): File? =
        try {
            repo.foto(arquivoId)
        } catch (e: CentralException) {
            if (e.codigo == "sessao_invalida") sessaoExpirada = true
            null
        } catch (e: Exception) {
            null
        }

    fun atualizarStatus(uid: String, status: String) = executar {
        repo.atualizarStatus(uid, status)
        dados = dados?.let { atual ->
            atual.copy(denuncias = atual.denuncias.map { if (it.uid == uid) it.copy(status = status) else it })
        }
        mensagem = "Status atualizado para \"$status\"."
    }

    fun adicionarAdmin(email: String, nome: String, aoConcluir: () -> Unit) = executar {
        repo.adicionarAdmin(email, nome)
        dados = repo.carregarPainel()
        mensagem = "Administrador adicionado. Ele recebeu um e-mail com as instruções."
        aoConcluir()
    }

    fun removerAdmin(email: String) = executar {
        repo.removerAdmin(email)
        dados = repo.carregarPainel()
        mensagem = "Administrador removido."
    }

    fun sair(aoSair: () -> Unit) {
        viewModelScope.launch {
            repo.sair()
            aoSair()
        }
    }

    // ------------------------------------------------------------------ relatórios

    fun gerarRelatorio(pdf: Boolean) {
        val painel = dados ?: return
        if (progressoRelatorio != null) return
        val filtro = filtroRelatorio
        val lista = filtro.aplicar(painel.denuncias)
        if (lista.isEmpty()) {
            mensagem = "Nenhuma denúncia com esses filtros."
            return
        }
        viewModelScope.launch {
            try {
                val contexto = getApplication<Application>()
                val pasta = File(contexto.cacheDir, "relatorios").apply { mkdirs() }
                pasta.listFiles()?.forEach { it.delete() } // não acumula relatórios antigos (dados pessoais)
                val carimbo = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
                val assunto = "Relatório EcoDenúncia – ${filtro.periodo.rotulo}"
                val arquivo: File
                val mime: String
                if (pdf) {
                    val fotos = if (filtro.incluirFotos) baixarMiniaturas(painel, lista) else emptyMap()
                    progressoRelatorio = "Montando o PDF…"
                    arquivo = File(pasta, "relatorio_ecodenuncia_$carimbo.pdf")
                    withContext(Dispatchers.Default) {
                        RelatorioPdf(arquivo, sessao?.email.orEmpty(), filtro).gerar(lista, fotos)
                    }
                    fotos.values.forEach { it.recycle() }
                    mime = "application/pdf"
                } else {
                    progressoRelatorio = "Montando a planilha…"
                    arquivo = File(pasta, "relatorio_ecodenuncia_$carimbo.xlsx")
                    withContext(Dispatchers.IO) { RelatorioExcel.gerar(arquivo, lista, filtro.incluirDadosPessoais) }
                    mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                }
                relatorioGerado = RelatorioGerado(arquivo, mime, assunto)
            } catch (e: Exception) {
                mensagem = "Não foi possível gerar o relatório: ${e.message}"
            } finally {
                progressoRelatorio = null
            }
        }
    }

    /** Baixa a primeira foto (miniatura) de cada denúncia para colocar no PDF (até 40). */
    private suspend fun baixarMiniaturas(painel: PainelDados, lista: List<DenunciaCentral>): Map<String, Bitmap> {
        val resultado = mutableMapOf<String, Bitmap>()
        val alvo = lista.take(MAX_FOTOS_PDF)
        alvo.forEachIndexed { i, d ->
            progressoRelatorio = "Baixando fotos ${i + 1} de ${alvo.size}…"
            val primeira = painel.fotosDe(d.uid).firstOrNull() ?: return@forEachIndexed
            val id = primeira.miniaturaId.ifBlank { primeira.arquivoId }
            val arquivo = foto(id) ?: return@forEachIndexed
            withContext(Dispatchers.IO) { ImageUtils.carregarMiniatura(arquivo, 400) }?.let { resultado[d.uid] = it }
        }
        return resultado
    }

    fun relatorioCompartilhado() {
        relatorioGerado = null
    }

    fun mensagemExibida() {
        mensagem = null
    }

    private fun executar(mostrarCarregando: Boolean = false, acao: suspend () -> Unit) {
        viewModelScope.launch {
            if (mostrarCarregando) carregando = true
            try {
                acao()
            } catch (e: CentralException) {
                if (e.codigo == "sessao_invalida") {
                    repo.limparSessao()
                    sessaoExpirada = true
                } else if (mostrarCarregando && dados == null) {
                    erro = e.message
                } else {
                    mensagem = e.message
                }
            } catch (e: Exception) {
                val texto = "Sem conexão com a central. Verifique a internet e tente de novo."
                if (mostrarCarregando && dados == null) erro = texto else mensagem = texto
            } finally {
                if (mostrarCarregando) carregando = false
            }
        }
    }

    private companion object {
        const val MAX_FOTOS_PDF = 40
    }
}
