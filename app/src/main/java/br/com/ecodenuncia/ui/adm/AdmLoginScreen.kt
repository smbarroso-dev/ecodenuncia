package br.com.ecodenuncia.ui.adm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.ecodenuncia.ui.AppViewModelProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdmLoginScreen(
    onEntrou: () -> Unit,
    onVoltar: () -> Unit,
    vm: AdmLoginViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    LaunchedEffect(vm.entrou) { if (vm.entrou) onEntrou() }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text("Administração (ADM)") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp),
            )
            Text("Painel de administração", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                if (!vm.codigoEnviado) {
                    "Informe o seu e-mail de administrador. Vamos enviar um código de acesso para ele."
                } else {
                    "Se ${vm.email.trim()} for um administrador cadastrado, você receberá um código de 6 dígitos " +
                        "em instantes. Confira também a caixa de spam."
                },
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!vm.centralConfigurada) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "A central de dados ainda não foi configurada neste app (CENTRAL_URL e CENTRAL_CHAVE no " +
                            "local.properties). Veja o README do projeto.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            if (!vm.codigoEnviado) {
                OutlinedTextField(
                    value = vm.email,
                    onValueChange = { vm.email = it; vm.limparErro() },
                    label = { Text("E-mail do administrador") },
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { vm.enviarCodigo() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OutlinedTextField(
                    value = vm.codigo,
                    onValueChange = { novo -> vm.codigo = novo.filter { it.isDigit() }.take(6); vm.limparErro() },
                    label = { Text("Código de 6 dígitos") },
                    leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { vm.entrar() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            vm.erro?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }

            Button(
                onClick = { if (vm.codigoEnviado) vm.entrar() else vm.enviarCodigo() },
                enabled = !vm.carregando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (vm.carregando) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (vm.codigoEnviado) "Entrar no painel" else "Enviar código")
                }
            }

            if (vm.codigoEnviado) {
                TextButton(onClick = vm::enviarCodigo, enabled = !vm.carregando) { Text("Reenviar código") }
                TextButton(onClick = vm::trocarEmail, enabled = !vm.carregando) { Text("Usar outro e-mail") }
            }

            Text(
                "Somente e-mails cadastrados como administradores conseguem entrar. O administrador principal é o " +
                    "e-mail padrão onde ficam salvos todos os dados.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
