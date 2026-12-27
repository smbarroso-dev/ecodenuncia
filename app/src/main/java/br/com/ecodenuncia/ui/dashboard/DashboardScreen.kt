package br.com.ecodenuncia.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.ecodenuncia.ui.AppViewModelProvider
import br.com.ecodenuncia.ui.componentes.AoRetomar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onDenuncia: () -> Unit,
    onAnaliseArea: () -> Unit,
    onMeusDados: () -> Unit,
    onSair: () -> Unit,
    vm: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val total by vm.total.collectAsStateWithLifecycle()
    val naoEnviadas by vm.naoEnviadas.collectAsStateWithLifecycle()
    val primeiroNome = vm.primeiroNome

    // Atualiza o nome ao abrir a tela e ao voltar de "Meus dados"
    AoRetomar { vm.atualizarPerfil() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("EcoDenúncia", fontWeight = FontWeight.Bold)
                        if (primeiroNome.isNotBlank()) {
                            Text(
                                "Olá, $primeiroNome",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onMeusDados) {
                        Icon(Icons.Filled.ManageAccounts, contentDescription = "Meus dados")
                    }
                    IconButton(onClick = onSair) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Voltar ao início")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BotaoDashboard(
                titulo = "Denúncia",
                descricao = "Fotografe o local com GPS e classifique os danos ambientais",
                icone = Icons.Filled.PhotoCamera,
                corFundo = MaterialTheme.colorScheme.errorContainer,
                corConteudo = MaterialTheme.colorScheme.onErrorContainer,
                onClick = onDenuncia,
                modifier = Modifier.weight(1f),
            )
            BotaoDashboard(
                titulo = "Análise da área",
                descricao = "Veja no mapa, em vermelho, as áreas já cadastradas",
                icone = Icons.Filled.Map,
                corFundo = MaterialTheme.colorScheme.primaryContainer,
                corConteudo = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onAnaliseArea,
                modifier = Modifier.weight(1f),
            )
            Resumo(total = total, naoEnviadas = naoEnviadas, onReenviar = vm::reenviarPendentes)
        }
    }
}

@Composable
private fun BotaoDashboard(
    titulo: String,
    descricao: String,
    icone: ImageVector,
    corFundo: Color,
    corConteudo: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = corFundo, contentColor = corConteudo),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icone, contentDescription = null, modifier = Modifier.size(64.dp))
            Text(
                titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                descricao,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun Resumo(total: Int, naoEnviadas: Int, onReenviar: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (total == 1) "1 denúncia registrada" else "$total denúncias registradas",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (naoEnviadas > 0) {
                Text(
                    "$naoEnviadas aguardando envio à central",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (naoEnviadas > 0) {
            TextButton(onClick = onReenviar) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Reenviar", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}
