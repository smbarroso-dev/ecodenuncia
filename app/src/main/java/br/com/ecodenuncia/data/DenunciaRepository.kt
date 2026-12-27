package br.com.ecodenuncia.data

import android.content.Context
import androidx.work.WorkManager
import br.com.ecodenuncia.central.EnvioWorker
import br.com.ecodenuncia.data.local.Denuncia
import br.com.ecodenuncia.data.local.DenunciaComFotos
import br.com.ecodenuncia.data.local.DenunciaDao
import br.com.ecodenuncia.data.local.Foto
import br.com.ecodenuncia.data.model.StatusEnvio
import kotlinx.coroutines.flow.Flow
import java.io.File

class DenunciaRepository(
    private val context: Context,
    private val dao: DenunciaDao,
) {

    /** Pasta interna onde as imagens PNG são guardadas. */
    val pastaFotos: File
        get() = File(context.filesDir, "fotos").apply { mkdirs() }

    fun observarTodas(): Flow<List<DenunciaComFotos>> = dao.observarTodas()

    fun contarTodas(): Flow<Int> = dao.contarTodas()

    fun contarNaoEnviadas(): Flow<Int> = dao.contarNaoEnviadas()

    /**
     * Salva a denúncia no aparelho e agenda o envio para a central de dados.
     * Se não houver internet agora, o envio acontece assim que a conexão voltar.
     */
    suspend fun registrar(denuncia: Denuncia, fotos: List<Foto>): Long {
        val id = dao.inserirCompleta(denuncia, fotos)
        EnvioWorker.agendar(context, id)
        return id
    }

    /** Agenda novamente o envio de tudo que ainda não chegou à central. */
    suspend fun reenviarPendentes() {
        dao.idsNaoEnviados().forEach { id ->
            dao.atualizarStatus(id, StatusEnvio.PENDENTE)
            EnvioWorker.agendar(context, id)
        }
    }

    /** Apaga do aparelho todas as denúncias e fotos (usado na revogação do consentimento). */
    suspend fun apagarTudoDoAparelho() {
        WorkManager.getInstance(context).cancelAllWorkByTag(EnvioWorker.TAG_ENVIO)
        dao.apagarTodas()
        File(context.filesDir, "fotos").deleteRecursively()
    }
}
