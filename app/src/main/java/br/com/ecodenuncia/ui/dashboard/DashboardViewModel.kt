package br.com.ecodenuncia.ui.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.ecodenuncia.data.DenunciaRepository
import br.com.ecodenuncia.data.PerfilRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val perfis: PerfilRepository,
    private val denuncias: DenunciaRepository,
) : ViewModel() {

    var primeiroNome by mutableStateOf("")
        private set

    val total: StateFlow<Int> = denuncias.contarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val naoEnviadas: StateFlow<Int> = denuncias.contarNaoEnviadas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Chamado ao abrir a tela (e ao voltar de "Meus dados"). */
    fun atualizarPerfil() {
        primeiroNome = perfis.carregar()?.primeiroNome.orEmpty()
    }

    fun reenviarPendentes() {
        viewModelScope.launch { denuncias.reenviarPendentes() }
    }
}
