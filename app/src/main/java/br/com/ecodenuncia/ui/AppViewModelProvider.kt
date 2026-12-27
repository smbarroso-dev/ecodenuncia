package br.com.ecodenuncia.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.com.ecodenuncia.EcoDenunciaApp
import br.com.ecodenuncia.ui.adm.AdmLoginViewModel
import br.com.ecodenuncia.ui.adm.AdmViewModel
import br.com.ecodenuncia.ui.dashboard.DashboardViewModel
import br.com.ecodenuncia.ui.denuncia.DenunciaViewModel
import br.com.ecodenuncia.ui.identificacao.IdentificacaoViewModel
import br.com.ecodenuncia.ui.mapa.MapaViewModel

/** Fábrica que cria todos os ViewModels do app com suas dependências. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            IdentificacaoViewModel(app().container.perfilRepository, app().container.denunciaRepository)
        }
        initializer {
            DashboardViewModel(app().container.perfilRepository, app().container.denunciaRepository)
        }
        initializer {
            DenunciaViewModel(app(), app().container.perfilRepository, app().container.denunciaRepository)
        }
        initializer { MapaViewModel(app().container.denunciaRepository) }
        initializer { AdmLoginViewModel(app().container.adminRepository) }
        initializer { AdmViewModel(app(), app().container.adminRepository) }
    }
}

private fun CreationExtras.app(): EcoDenunciaApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EcoDenunciaApp
