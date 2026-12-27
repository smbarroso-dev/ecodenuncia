package br.com.ecodenuncia.ui.identificacao

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.ecodenuncia.data.DenunciaRepository
import br.com.ecodenuncia.data.PerfilDenunciante
import br.com.ecodenuncia.data.PerfilRepository
import br.com.ecodenuncia.util.Formatadores
import kotlinx.coroutines.launch

/** Identificação do denunciante, sem cadastro: só os dados de referência + aceite LGPD. */
class IdentificacaoViewModel(
    private val perfis: PerfilRepository,
    private val denuncias: DenunciaRepository,
) : ViewModel() {

    private val existente = perfis.carregar()

    var nome by mutableStateOf(existente?.nome.orEmpty())
    var telefone by mutableStateOf(existente?.telefone.orEmpty())
    var email by mutableStateOf(existente?.email.orEmpty())
    var cidade by mutableStateOf(existente?.cidade.orEmpty())
    var bairro by mutableStateOf(existente?.bairro.orEmpty())
    var aceitouTermo by mutableStateOf(existente != null)
    var maiorOuAutorizado by mutableStateOf(existente != null)

    var erro by mutableStateOf<String?>(null)
        private set
    var concluido by mutableStateOf(false)
        private set
    var apagado by mutableStateOf(false)
        private set

    val jaIdentificado: Boolean get() = existente != null

    fun salvar() {
        erro = validar()
        if (erro != null) return
        val perfil = PerfilDenunciante(
            nome = nome.trim().replace(Regex("\\s+"), " "),
            telefone = telefone.trim(),
            email = email.trim().lowercase(),
            cidade = cidade.trim(),
            bairro = bairro.trim(),
            consentimentoEm = existente?.consentimentoEm ?: System.currentTimeMillis(),
            versaoTermo = PerfilRepository.VERSAO_TERMO,
        )
        perfis.salvar(perfil)
        perfis.registrarAcesso()
        concluido = true
    }

    /** Revoga o consentimento: apaga os dados deste aparelho e pede a exclusão na central. */
    fun apagarMeusDados() {
        viewModelScope.launch {
            perfis.revogarConsentimento()
            denuncias.apagarTudoDoAparelho()
            apagado = true
        }
    }

    fun limparErro() {
        erro = null
    }

    private fun validar(): String? {
        val digitos = Formatadores.somenteDigitos(telefone)
        return when {
            nome.trim().length < 3 || !nome.trim().contains(" ") -> "Informe seu nome completo (nome e sobrenome)."
            cidade.isBlank() -> "Informe a cidade onde você mora."
            bairro.isBlank() -> "Informe o bairro onde você mora."
            telefone.isNotBlank() && digitos.length !in 10..13 -> "Telefone inválido. Use DDD + número, ex.: (85) 99999-0000."
            email.isNotBlank() && !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "E-mail inválido."
            !aceitouTermo -> "Para continuar, leia e aceite o aviso de privacidade."
            !maiorOuAutorizado -> "Confirme que você tem 18 anos ou mais, ou autorização do seu responsável."
            else -> null
        }
    }
}
