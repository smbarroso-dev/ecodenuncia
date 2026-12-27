package br.com.ecodenuncia.ui.denuncia

import android.app.Application
import android.graphics.Bitmap
import android.location.Location
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.ecodenuncia.data.DenunciaRepository
import br.com.ecodenuncia.data.PerfilRepository
import br.com.ecodenuncia.data.local.Denuncia
import br.com.ecodenuncia.data.local.Foto
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.data.model.Gravidade
import br.com.ecodenuncia.util.Endereco
import br.com.ecodenuncia.util.EnderecoHelper
import br.com.ecodenuncia.util.Formatadores
import br.com.ecodenuncia.util.ImageUtils
import br.com.ecodenuncia.util.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class Etapa { CAMERA, CLASSIFICACAO }

/** Foto já salva em PNG, com a posição do GPS e o endereço no momento do clique. */
data class FotoCapturada(
    val arquivo: File,
    val latitude: Double,
    val longitude: Double,
    val precisaoMetros: Float,
    val dataHora: Long,
    val endereco: Endereco?,
)

class DenunciaViewModel(
    app: Application,
    private val perfis: PerfilRepository,
    private val repo: DenunciaRepository,
) : AndroidViewModel(app) {

    private val gps = LocationHelper(app)
    private val enderecos = EnderecoHelper(app)
    private var jobGps: Job? = null
    private var jobEndereco: Job? = null

    // ---------------- estado da câmera
    val fotos = mutableStateListOf<FotoCapturada>()
    var etapa by mutableStateOf(Etapa.CAMERA)
        private set
    var localizacao by mutableStateOf<Location?>(null)
        private set
    /** Endereço atual (rua/bairro), atualizado enquanto a câmera está aberta. */
    var enderecoAtual by mutableStateOf<Endereco?>(null)
        private set
    var processandoFoto by mutableStateOf(false)
        private set
    /** Foto recém-tirada, mostrada para o denunciante conferir antes de usar. */
    var fotoEmRevisao by mutableStateOf<FotoCapturada?>(null)
        private set

    // ---------------- estado da classificação
    var danos by mutableStateOf(setOf<DanoAmbiental>())
        private set
    var outroDano by mutableStateOf("")
    var gravidade by mutableStateOf(Gravidade.MEDIA)
    var descricao by mutableStateOf("")
    var salvando by mutableStateOf(false)
        private set
    var concluida by mutableStateOf(false)
        private set

    /** Mensagem curta para mostrar em Snackbar. */
    var mensagem by mutableStateOf<String?>(null)
        private set

    // ============================================================ GPS e endereço

    fun localizacaoAtiva() = gps.localizacaoAtiva()

    fun iniciarGps() {
        if (jobGps?.isActive == true || !gps.temPermissaoPrecisa()) return
        jobGps = viewModelScope.launch {
            gps.atualizacoes()
                .catch { mensagem = "Não foi possível obter a localização." }
                .collect { novo ->
                    localizacao = novo
                    atualizarEndereco(novo)
                }
        }
    }

    fun pararGps() {
        jobGps?.cancel()
        jobGps = null
        localizacao = null // ao voltar para a câmera, exige uma posição nova
    }

    private fun atualizarEndereco(local: Location) {
        if (jobEndereco?.isActive == true) return
        jobEndereco = viewModelScope.launch {
            enderecos.buscar(local.latitude, local.longitude)?.let { enderecoAtual = it }
        }
    }

    // ============================================================ Câmera

    /**
     * Chamado ao tocar no botão de disparo. Retorna a posição atual do GPS
     * (que será gravada na foto) ou null se ainda não for possível fotografar.
     */
    fun iniciarCaptura(): Location? {
        if (processandoFoto || fotoEmRevisao != null) return null
        if (fotos.size >= MAX_FOTOS) {
            mensagem = "Limite de $MAX_FOTOS fotos por denúncia."
            return null
        }
        val local = localizacao
        if (local == null) {
            mensagem = "Aguardando sinal do GPS… tente em alguns segundos."
            return null
        }
        processandoFoto = true
        return local
    }

    fun falhaNaCaptura(erro: Throwable) {
        viewModelScope.launch {
            processandoFoto = false
            mensagem = "Falha ao capturar a foto: ${erro.message}"
        }
    }

    /**
     * Deixa a foto em pé, escreve na parte de baixo rua, bairro, cidade, data, hora e
     * coordenadas, salva em PNG e abre a revisão para o denunciante conferir.
     */
    fun processarFoto(bitmap: Bitmap, rotacaoGraus: Int, local: Location) {
        viewModelScope.launch {
            try {
                val agora = System.currentTimeMillis()
                val endereco = enderecos.buscar(local.latitude, local.longitude, tempoMaximoMs = 4_000)
                val arquivo = withContext(Dispatchers.IO) {
                    val imagem = ImageUtils.prepararFoto(bitmap, rotacaoGraus, MAX_LADO_PX)
                    ImageUtils.carimbar(imagem, linhasDoCarimbo(endereco, local, agora))
                    val destino = File(repo.pastaFotos, "foto_${UUID.randomUUID()}.png")
                    ImageUtils.salvarPng(imagem, destino).also { imagem.recycle() }
                }
                fotoEmRevisao = FotoCapturada(
                    arquivo = arquivo,
                    latitude = local.latitude,
                    longitude = local.longitude,
                    precisaoMetros = local.accuracy,
                    dataHora = agora,
                    endereco = endereco,
                )
            } catch (e: Exception) {
                mensagem = "Erro ao salvar a foto: ${e.message}"
            } finally {
                processandoFoto = false
            }
        }
    }

    private fun linhasDoCarimbo(endereco: Endereco?, local: Location, quando: Long): List<String> = buildList<String> {
        if (endereco != null && endereco.linha1.isNotBlank()) add(endereco.linha1)
        else add("Endereço não identificado (sem internet)")
        endereco?.linha2?.takeIf { it.isNotBlank() }?.let { add(it) }
        add("${Formatadores.data(quando)} às ${Formatadores.hora(quando)}")
        add("${Formatadores.coordenadas(local.latitude, local.longitude)} (${Formatadores.precisao(local.accuracy)}) • EcoDenúncia")
    }

    fun usarFotoEmRevisao() {
        fotoEmRevisao?.let { fotos.add(it) }
        fotoEmRevisao = null
    }

    fun descartarFotoEmRevisao() {
        fotoEmRevisao?.arquivo?.delete()
        fotoEmRevisao = null
    }

    fun removerFoto(foto: FotoCapturada) {
        fotos.remove(foto)
        foto.arquivo.delete()
    }

    fun descartarTudo() {
        fotos.forEach { it.arquivo.delete() }
        fotos.clear()
        descartarFotoEmRevisao()
    }

    fun irParaClassificacao() {
        if (fotos.isEmpty()) mensagem = "Tire pelo menos uma foto." else etapa = Etapa.CLASSIFICACAO
    }

    fun voltarParaCamera() {
        etapa = Etapa.CAMERA
    }

    // ============================================================ Classificação

    fun alternarDano(dano: DanoAmbiental) {
        danos = if (dano in danos) danos - dano else danos + dano
    }

    fun enviar() {
        if (salvando) return
        if (danos.isEmpty()) {
            mensagem = "Selecione pelo menos um tipo de dano ambiental."
            return
        }
        if (DanoAmbiental.OUTRO in danos && outroDano.isBlank()) {
            mensagem = "Descreva qual é o \"Outro\" dano."
            return
        }
        salvando = true
        viewModelScope.launch {
            try {
                val perfil = perfis.carregar() ?: error("Identifique-se novamente para enviar a denúncia.")
                // A posição da denúncia no mapa é a da foto com melhor precisão de GPS
                val referencia = fotos.minBy { it.precisaoMetros }
                val endereco = referencia.endereco ?: fotos.firstNotNullOfOrNull { it.endereco } ?: Endereco()
                val denuncia = Denuncia(
                    uid = UUID.randomUUID().toString(),
                    deviceId = perfis.deviceId,
                    denuncianteNome = perfil.nome,
                    denuncianteTelefone = perfil.telefone,
                    denuncianteEmail = perfil.email,
                    denuncianteCidade = perfil.cidade,
                    denuncianteBairro = perfil.bairro,
                    dataHora = System.currentTimeMillis(),
                    latitude = referencia.latitude,
                    longitude = referencia.longitude,
                    enderecoRua = endereco.ruaComNumero,
                    enderecoBairro = endereco.bairro,
                    enderecoCidade = endereco.cidade,
                    enderecoUf = endereco.uf,
                    danos = DanoAmbiental.entries.filter { it in danos },
                    outroDano = if (DanoAmbiental.OUTRO in danos) outroDano.trim() else "",
                    gravidade = gravidade,
                    descricao = descricao.trim(),
                )
                val entidadesFotos = fotos.map {
                    Foto(
                        denunciaId = 0,
                        caminho = it.arquivo.absolutePath,
                        latitude = it.latitude,
                        longitude = it.longitude,
                        precisaoMetros = it.precisaoMetros,
                        dataHora = it.dataHora,
                        endereco = it.endereco?.completo.orEmpty(),
                    )
                }
                repo.registrar(denuncia, entidadesFotos)
                concluida = true
            } catch (e: Exception) {
                mensagem = e.message ?: "Erro ao salvar a denúncia."
            } finally {
                salvando = false
            }
        }
    }

    fun mensagemExibida() {
        mensagem = null
    }

    override fun onCleared() {
        // Saiu sem enviar: apaga as fotos temporárias
        if (!concluida) {
            fotos.forEach { it.arquivo.delete() }
            fotoEmRevisao?.arquivo?.delete()
        }
        super.onCleared()
    }

    companion object {
        /** Máximo de fotos por denúncia. */
        const val MAX_FOTOS = 5
        /** Maior lado da imagem salva, em pixels. */
        const val MAX_LADO_PX = 1600
    }
}
