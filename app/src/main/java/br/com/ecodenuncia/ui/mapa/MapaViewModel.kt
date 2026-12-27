package br.com.ecodenuncia.ui.mapa

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.ecodenuncia.data.DenunciaRepository
import br.com.ecodenuncia.data.local.DenunciaComFotos
import br.com.ecodenuncia.data.model.DanoAmbiental
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MapaViewModel(repo: DenunciaRepository) : ViewModel() {

    /** null = ainda carregando; lista vazia = nenhuma área cadastrada. */
    val denuncias: StateFlow<List<DenunciaComFotos>?> = repo.observarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Filtro por tipo de dano (null = mostrar todas). */
    var filtro by mutableStateOf<DanoAmbiental?>(null)
        private set

    var selecionada by mutableStateOf<DenunciaComFotos?>(null)
        private set

    fun aplicarFiltro(dano: DanoAmbiental?) {
        filtro = dano
        selecionada = null
    }

    fun selecionar(denuncia: DenunciaComFotos?) {
        selecionada = denuncia
    }
}
