package br.com.ecodenuncia.central

import android.content.Context
import android.util.Base64
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import br.com.ecodenuncia.EcoDenunciaApp
import br.com.ecodenuncia.data.local.DenunciaComFotos
import br.com.ecodenuncia.data.local.DenunciaDao
import br.com.ecodenuncia.data.local.fotosOrdenadas
import br.com.ecodenuncia.data.model.StatusEnvio
import br.com.ecodenuncia.util.ImageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Envia UMA denúncia para a central de dados (conta do e-mail padrão):
 *  1. cada foto em PNG (e uma miniatura para o painel ADM);
 *  2. os dados da denúncia + a planilha Excel.
 * A central grava tudo no Google Drive/Planilhas e manda um e-mail para o e-mail padrão.
 *
 * O WorkManager espera haver internet e tenta de novo sozinho em caso de falha.
 * Reenviar não duplica nada: a central reconhece a denúncia pelo seu UID.
 */
class EnvioWorker(
    contexto: Context,
    parametros: WorkerParameters,
) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val id = inputData.getLong(CHAVE_ID, -1L)
        if (id <= 0) return Result.failure()

        val container = (applicationContext as EcoDenunciaApp).container
        val dao = container.database.denunciaDao()
        val completa = dao.buscarCompleta(id) ?: return Result.failure()
        if (completa.denuncia.statusEnvio == StatusEnvio.ENVIADA) return Result.success()

        val api = container.centralApi
        if (!api.configurada) {
            Log.e(TAG, "Central não configurada (CENTRAL_URL / CENTRAL_CHAVE no local.properties).")
            dao.atualizarStatus(id, StatusEnvio.FALHOU)
            return Result.failure()
        }

        return try {
            val numero = withContext(Dispatchers.IO) { enviar(api, completa) }
            dao.marcarEnviada(id, numero, StatusEnvio.ENVIADA)
            Log.i(TAG, "Denúncia $id enviada à central (nº $numero).")
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: CentralException) {
            Log.e(TAG, "A central recusou a denúncia $id: ${e.message}")
            falharOuTentarDeNovo(dao, id, definitiva = e.definitiva)
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao enviar a denúncia $id (tentativa ${runAttemptCount + 1}).", e)
            falharOuTentarDeNovo(dao, id, definitiva = false)
        }
    }

    private suspend fun falharOuTentarDeNovo(dao: DenunciaDao, id: Long, definitiva: Boolean): Result =
        if (definitiva || runAttemptCount + 1 >= MAX_TENTATIVAS) {
            dao.atualizarStatus(id, StatusEnvio.FALHOU)
            Result.failure()
        } else {
            Result.retry()
        }

    private fun enviar(api: CentralApi, completa: DenunciaComFotos): Long {
        val d = completa.denuncia
        val fotos = completa.fotosOrdenadas()

        // 1) Fotos, uma por vez (requisições menores = mais chance de dar certo no 3G/4G)
        fotos.forEachIndexed { i, foto ->
            val arquivo = File(foto.caminho)
            if (!arquivo.exists()) return@forEachIndexed
            val png = Base64.encodeToString(arquivo.readBytes(), Base64.NO_WRAP)
            val miniatura = ImageUtils.miniaturaJpeg(arquivo, 480)
                ?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
                .orEmpty()
            api.chamar(
                "enviarFoto",
                JSONObject()
                    .put("uid", d.uid)
                    .put("indice", i + 1)
                    .put("nomeArquivo", PlanilhaDenuncia.nomeFoto(i))
                    .put("png", png)
                    .put("miniatura", miniatura)
                    .put("latitude", foto.latitude)
                    .put("longitude", foto.longitude)
                    .put("precisao", foto.precisaoMetros.toDouble())
                    .put("dataHora", foto.dataHora)
                    .put("endereco", foto.endereco),
                tempoLeituraMs = 180_000,
            )
        }

        // 2) Dados da denúncia + planilha Excel
        val planilha = File(applicationContext.cacheDir, "denuncia_${d.uid}.xlsx")
        try {
            PlanilhaDenuncia.gerar(planilha, completa)
            val danos = JSONArray()
            d.danos.forEach { danos.put(JSONObject().put("codigo", it.name).put("rotulo", it.rotulo)) }
            val resposta = api.chamar(
                "enviarDenuncia",
                JSONObject()
                    .put("uid", d.uid)
                    .put("deviceId", d.deviceId)
                    .put("dataHora", d.dataHora)
                    .put("latitude", d.latitude)
                    .put("longitude", d.longitude)
                    .put(
                        "denunciante",
                        JSONObject()
                            .put("nome", d.denuncianteNome)
                            .put("telefone", d.denuncianteTelefone)
                            .put("email", d.denuncianteEmail)
                            .put("cidade", d.denuncianteCidade)
                            .put("bairro", d.denuncianteBairro),
                    )
                    .put(
                        "endereco",
                        JSONObject()
                            .put("rua", d.enderecoRua)
                            .put("bairro", d.enderecoBairro)
                            .put("cidade", d.enderecoCidade)
                            .put("uf", d.enderecoUf),
                    )
                    .put("danos", danos)
                    .put("outroDano", d.outroDano)
                    .put("gravidade", d.gravidade.rotulo)
                    .put("descricao", d.descricao)
                    .put("qtdFotos", fotos.size)
                    .put("planilha", Base64.encodeToString(planilha.readBytes(), Base64.NO_WRAP)),
                tempoLeituraMs = 180_000,
            )
            return resposta.optLong("numero", 0L)
        } finally {
            planilha.delete()
        }
    }

    companion object {
        const val TAG_ENVIO = "envio_denuncia"
        private const val TAG = "EnvioWorker"
        private const val CHAVE_ID = "denuncia_id"
        private const val MAX_TENTATIVAS = 10

        fun agendar(context: Context, denunciaId: Long) {
            val requisicao = OneTimeWorkRequestBuilder<EnvioWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setInputData(workDataOf(CHAVE_ID to denunciaId))
                .addTag(TAG_ENVIO)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "envio_denuncia_$denunciaId",
                ExistingWorkPolicy.KEEP,
                requisicao,
            )
        }
    }
}
