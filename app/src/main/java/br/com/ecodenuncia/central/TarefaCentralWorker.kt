package br.com.ecodenuncia.central

import android.content.Context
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Envia à central uma mensagem pequena (registro de acesso, pedido de exclusão LGPD).
 * Fica na fila até haver internet, mesmo que o app seja fechado.
 */
class TarefaCentralWorker(
    contexto: Context,
    parametros: WorkerParameters,
) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val acao = inputData.getString(CHAVE_ACAO) ?: return Result.failure()
        val dados = JSONObject(inputData.getString(CHAVE_DADOS) ?: "{}")
        val api = (applicationContext as EcoDenunciaApp).container.centralApi
        if (!api.configurada) return Result.failure()
        return try {
            withContext(Dispatchers.IO) { api.chamar(acao, dados) }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: CentralException) {
            Log.w(TAG, "Central recusou '$acao': ${e.message}")
            if (e.definitiva || runAttemptCount >= 5) Result.failure() else Result.retry()
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao enviar '$acao' (tentativa ${runAttemptCount + 1})", e)
            if (runAttemptCount >= 5) Result.failure() else Result.retry()
        }
    }

    companion object {
        private const val TAG = "TarefaCentral"
        private const val CHAVE_ACAO = "acao"
        private const val CHAVE_DADOS = "dados"

        fun agendar(context: Context, acao: String, dados: JSONObject, nome: String) {
            val requisicao = OneTimeWorkRequestBuilder<TarefaCentralWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setInputData(workDataOf(CHAVE_ACAO to acao, CHAVE_DADOS to dados.toString()))
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("central_$nome", ExistingWorkPolicy.REPLACE, requisicao)
        }
    }
}
