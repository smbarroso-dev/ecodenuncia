package br.com.ecodenuncia.ui.adm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.ecodenuncia.ui.AppViewModelProvider
import br.com.ecodenuncia.util.Compartilhar

/**
 * Painel de administração: resumo, denúncias (com fotos e status), mapa de todas as áreas,
 * controle de acessos, relatórios PDF/Excel e cadastro de administradores.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdmPainelScreen(
    onSair: () -> Unit,
    onSessaoExpirada: () -> Unit,
    vm: AdmViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val dados = vm.dados

    LaunchedEffect(vm.sessaoExpirada) { if (vm.sessaoExpirada) onSessaoExpirada() }
    LaunchedEffect(vm.mensagem) {
        vm.mensagem?.let {
            snackbar.showSnackbar(it)
            vm.mensagemExibida()
        }
    }
    LaunchedEffect(vm.relatorioGerado) {
        vm.relatorioGerado?.let {
            Compartilhar.arquivo(context, it.arquivo, it.mime, it.assunto)
            vm.relatorioCompartilhado()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text("Painel ADM", fontWeight = FontWeight.Bold)
                                Text(
                                    vm.sessao?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        actions = {
                            if (dados != null && dados.planilhaUrl.isNotBlank() && vm.sessao?.principal == true) {
                                IconButton(onClick = { Compartilhar.link(context, dados.planilhaUrl) }) {
                                    Icon(Icons.Filled.TableView, contentDescription = "Abrir a planilha da central")
                                }
                            }
                            IconButton(onClick = vm::carregar, enabled = !vm.carregando) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Atualizar")
                            }
                            IconButton(onClick = { vm.sair(onSair) }) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sair do painel")
                            }
                        },
                    )
                    ScrollableTabRow(selectedTabIndex = vm.aba, edgePadding = 8.dp) {
                        AbaAdm.entries.forEachIndexed { i, aba ->
                            Tab(selected = vm.aba == i, onClick = { vm.aba = i }, text = { Text(aba.titulo) })
                        }
                    }
                    if (vm.carregando && dados != null) LinearProgressIndicator(Modifier.padding(0.dp))
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when {
                    dados == null && vm.carregando -> Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text("Carregando dados da central…")
                    }
                    dados == null -> Column(
                        Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(vm.erro ?: "Não foi possível carregar os dados.", textAlign = TextAlign.Center)
                        Button(onClick = vm::carregar) { Text("Tentar de novo") }
                    }
                    else -> when (AbaAdm.entries[vm.aba]) {
                        AbaAdm.RESUMO -> AbaResumo(dados)
                        AbaAdm.DENUNCIAS -> AbaDenuncias(dados, vm)
                        AbaAdm.MAPA -> AbaMapaAdm(dados, vm)
                        AbaAdm.ACESSOS -> AbaAcessos(dados)
                        AbaAdm.RELATORIOS -> AbaRelatorios(dados, vm)
                        AbaAdm.ADMINISTRADORES -> AbaAdministradores(dados, vm)
                    }
                }
            }
        }

        // Detalhe de uma denúncia, por cima do painel
        val aberta = vm.denunciaAberta?.let { uid -> dados?.denuncias?.find { it.uid == uid } }
        if (aberta != null && dados != null) {
            DetalheDenuncia(aberta, dados, vm, onFechar = { vm.abrirDenuncia(null) })
        }
    }
}
