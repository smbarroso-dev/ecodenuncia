package br.com.ecodenuncia.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.ecodenuncia.AppContainer
import br.com.ecodenuncia.ui.adm.AdmLoginScreen
import br.com.ecodenuncia.ui.adm.AdmPainelScreen
import br.com.ecodenuncia.ui.dashboard.DashboardScreen
import br.com.ecodenuncia.ui.denuncia.DenunciaScreen
import br.com.ecodenuncia.ui.identificacao.IdentificacaoScreen
import br.com.ecodenuncia.ui.identificacao.PrivacidadeScreen
import br.com.ecodenuncia.ui.inicio.EntradaScreen
import br.com.ecodenuncia.ui.mapa.MapaScreen

object Rotas {
    const val INICIO = "inicio"
    const val IDENTIFICACAO = "identificacao?edicao={edicao}"
    const val PRIVACIDADE = "privacidade"
    const val DASHBOARD = "dashboard"
    const val DENUNCIA = "denuncia"
    const val MAPA = "mapa"
    const val ADM_LOGIN = "adm_login"
    const val ADM = "adm"

    fun identificacao(edicao: Boolean) = "identificacao?edicao=$edicao"
}

/**
 * Fluxo do app:
 *  Início ─┬─ Denúncia ──> (identificação + LGPD, só na 1ª vez) ──> Dashboard ─┬─ Denúncia (câmera + classificação)
 *          │                                                                  └─ Análise da área (mapa)
 *          └─ ADM ──> (código enviado ao e-mail) ──> Painel ADM
 */
@Composable
fun AppNavHost(container: AppContainer) {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = Rotas.INICIO) {
        composable(Rotas.INICIO) {
            EntradaScreen(
                onDenuncia = {
                    if (container.perfilRepository.carregar() != null) {
                        container.perfilRepository.registrarAcesso()
                        nav.navigate(Rotas.DASHBOARD)
                    } else {
                        nav.navigate(Rotas.identificacao(edicao = false))
                    }
                },
                onAdm = {
                    nav.navigate(if (container.adminRepository.sessao != null) Rotas.ADM else Rotas.ADM_LOGIN)
                },
                onPrivacidade = { nav.navigate(Rotas.PRIVACIDADE) },
            )
        }
        composable(
            Rotas.IDENTIFICACAO,
            arguments = listOf(navArgument("edicao") {
                type = NavType.BoolType
                defaultValue = false
            }),
        ) { entrada ->
            val edicao = entrada.arguments?.getBoolean("edicao") ?: false
            IdentificacaoScreen(
                modoEdicao = edicao,
                onConcluido = {
                    if (edicao) {
                        nav.popBackStack()
                    } else {
                        nav.navigate(Rotas.DASHBOARD) {
                            popUpTo(Rotas.INICIO)
                            launchSingleTop = true
                        }
                    }
                },
                onApagado = { nav.voltarAoInicio() },
                onVoltar = { nav.popBackStack() },
                onVerPolitica = { nav.navigate(Rotas.PRIVACIDADE) },
            )
        }
        composable(Rotas.PRIVACIDADE) {
            PrivacidadeScreen(onVoltar = { nav.popBackStack() })
        }
        composable(Rotas.DASHBOARD) {
            DashboardScreen(
                onDenuncia = { nav.navigate(Rotas.DENUNCIA) },
                onAnaliseArea = { nav.navigate(Rotas.MAPA) },
                onMeusDados = { nav.navigate(Rotas.identificacao(edicao = true)) },
                onSair = { nav.voltarAoInicio() },
            )
        }
        composable(Rotas.DENUNCIA) {
            DenunciaScreen(
                onConcluir = { nav.popBackStack() },
                onVoltar = { nav.popBackStack() },
            )
        }
        composable(Rotas.MAPA) {
            MapaScreen(onVoltar = { nav.popBackStack() })
        }
        composable(Rotas.ADM_LOGIN) {
            AdmLoginScreen(
                onEntrou = {
                    nav.navigate(Rotas.ADM) {
                        popUpTo(Rotas.INICIO)
                        launchSingleTop = true
                    }
                },
                onVoltar = { nav.popBackStack() },
            )
        }
        composable(Rotas.ADM) {
            AdmPainelScreen(
                onSair = { nav.voltarAoInicio() },
                onSessaoExpirada = {
                    nav.navigate(Rotas.ADM_LOGIN) {
                        popUpTo(Rotas.INICIO)
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}

/** Volta para a tela inicial (ADM ou Denúncia), limpando as telas abertas. */
private fun NavHostController.voltarAoInicio() {
    navigate(Rotas.INICIO) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
