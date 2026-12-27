package br.com.ecodenuncia.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Primeira tela ao abrir o app: a pessoa escolhe se vai fazer uma DENÚNCIA
 * ou entrar na ADMINISTRAÇÃO (painel ADM).
 */
@Composable
fun EntradaScreen(
    onDenuncia: () -> Unit,
    onAdm: () -> Unit,
    onPrivacidade: () -> Unit,
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Icon(Icons.Filled.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp))
            Text("EcoDenúncia", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Como você quer entrar?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OpcaoEntrada(
                titulo = "Denúncia",
                descricao = "Registre um dano ambiental com fotos e localização. Não precisa criar conta.",
                icone = Icons.Filled.Campaign,
                corFundo = MaterialTheme.colorScheme.errorContainer,
                corConteudo = MaterialTheme.colorScheme.onErrorContainer,
                onClick = onDenuncia,
                modifier = Modifier.weight(1f),
            )
            OpcaoEntrada(
                titulo = "Administração (ADM)",
                descricao = "Painel com denúncias, fotos, áreas, acessos e relatórios. Só para e-mails autorizados.",
                icone = Icons.Filled.AdminPanelSettings,
                corFundo = MaterialTheme.colorScheme.primaryContainer,
                corConteudo = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onAdm,
                modifier = Modifier.weight(1f),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                TextButton(onClick = onPrivacidade) {
                    Text("Seus dados são protegidos pela LGPD · Ver política de privacidade", textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun OpcaoEntrada(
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
            Icon(icone, contentDescription = null, modifier = Modifier.size(56.dp))
            Text(titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            Text(descricao, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
