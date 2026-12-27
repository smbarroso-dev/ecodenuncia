package br.com.ecodenuncia.ui.adm

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.ecodenuncia.adm.AdminRepository
import kotlinx.coroutines.launch

/** Login do ADM em 2 passos: e-mail -> código de 6 dígitos enviado para esse e-mail. */
class AdmLoginViewModel(private val repo: AdminRepository) : ViewModel() {

    var email by mutableStateOf("")
    var codigo by mutableStateOf("")
    var codigoEnviado by mutableStateOf(false)
        private set
    var carregando by mutableStateOf(false)
        private set
    var erro by mutableStateOf<String?>(null)
        private set
    var entrou by mutableStateOf(false)
        private set

    val centralConfigurada: Boolean get() = repo.centralConfigurada

    fun enviarCodigo() {
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            erro = "Informe um e-mail válido."
            return
        }
        executar {
            repo.solicitarCodigo(email)
            codigoEnviado = true
            codigo = ""
        }
    }

    fun entrar() {
        if (codigo.trim().length != 6) {
            erro = "O código tem 6 dígitos."
            return
        }
        executar {
            repo.validarCodigo(email, codigo)
            entrou = true
        }
    }

    fun trocarEmail() {
        codigoEnviado = false
        codigo = ""
        erro = null
    }

    fun limparErro() {
        erro = null
    }

    private fun executar(acao: suspend () -> Unit) {
        if (carregando) return
        viewModelScope.launch {
            carregando = true
            erro = null
            try {
                acao()
            } catch (e: Exception) {
                erro = e.message ?: "Não foi possível falar com a central. Verifique a internet."
            } finally {
                carregando = false
            }
        }
    }
}
