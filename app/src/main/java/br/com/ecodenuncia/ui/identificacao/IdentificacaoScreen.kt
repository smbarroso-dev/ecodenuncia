package br.com.ecodenuncia.ui.identificacao

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.ecodenuncia.ui.AppViewModelProvider

/**
 * Identificação do denunciante (sem cadastro e sem senha) + aviso de privacidade (LGPD).
 * Em [modoEdicao] funciona como "Meus dados": corrigir ou apagar os dados.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdentificacaoScreen(
    modoEdicao: Boolean,
    onConcluido: () -> Unit,
    onApagado: () -> Unit,
    onVoltar: () -> Unit,
    onVerPolitica: () -> Unit,
    vm: IdentificacaoViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    var confirmarApagar by remember { mutableStateOf(false) }

    LaunchedEffect(vm.concluido) { if (vm.concluido) onConcluido() }
    LaunchedEffect(vm.apagado) { if (vm.apagado) onApagado() }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (modoEdicao) "Meus dados" else "Quem está denunciando?") },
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!modoEdicao) {
                Text(
                    "Não é preciso criar conta nem senha. Informe alguns dados de referência para sabermos quem fez a " +
                        "denúncia. Campos com * são obrigatórios.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Campo(vm.nome, { vm.nome = it; vm.limparErro() }, "Nome completo *", Icons.Filled.Person, KeyboardType.Text, KeyboardCapitalization.Words)
            Campo(vm.telefone, { vm.telefone = it; vm.limparErro() }, "Telefone / WhatsApp (opcional)", Icons.Filled.Phone, KeyboardType.Phone)
            Campo(vm.email, { vm.email = it; vm.limparErro() }, "E-mail (opcional)", Icons.Filled.Email, KeyboardType.Email)
            Campo(vm.cidade, { vm.cidade = it; vm.limparErro() }, "Cidade onde mora *", Icons.Filled.LocationCity, KeyboardType.Text, KeyboardCapitalization.Words)
            Campo(vm.bairro, { vm.bairro = it; vm.limparErro() }, "Bairro onde mora *", Icons.Filled.Home, KeyboardType.Text, KeyboardCapitalization.Words, ImeAction.Done)

            AvisoPrivacidade(onVerPolitica)

            CaixaAceite(
                marcado = vm.aceitouTermo,
                onMudar = { vm.aceitouTermo = it; vm.limparErro() },
                texto = "Li o aviso de privacidade e concordo com o uso dos meus dados para as finalidades descritas.",
            )
            CaixaAceite(
                marcado = vm.maiorOuAutorizado,
                onMudar = { vm.maiorOuAutorizado = it; vm.limparErro() },
                texto = "Tenho 18 anos ou mais, ou tenho autorização do meu responsável legal.",
            )

            vm.erro?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

            Button(
                onClick = vm::salvar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(if (modoEdicao) "Salvar alterações" else "Continuar")
            }

            if (modoEdicao && vm.jaIdentificado) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("Apagar meus dados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Revoga seu consentimento: apaga seus dados e as denúncias guardadas neste aparelho e envia à " +
                        "equipe um pedido de exclusão dos seus dados pessoais na central.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { confirmarApagar = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Text("Apagar meus dados", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }

    if (confirmarApagar) {
        AlertDialog(
            onDismissRequest = { confirmarApagar = false },
            title = { Text("Apagar seus dados?") },
            text = {
                Text(
                    "Seus dados e as denúncias deste aparelho serão apagados. Denúncias que ainda não foram enviadas " +
                        "serão perdidas. Um pedido de exclusão será enviado à equipe do EcoDenúncia."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarApagar = false
                    vm.apagarMeusDados()
                }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarApagar = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Campo(
    valor: String,
    onMudar: (String) -> Unit,
    rotulo: String,
    icone: ImageVector,
    teclado: KeyboardType,
    maiusculas: KeyboardCapitalization = KeyboardCapitalization.None,
    acao: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onMudar,
        label = { Text(rotulo) },
        leadingIcon = { Icon(icone, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = maiusculas, keyboardType = teclado, imeAction = acao),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AvisoPrivacidade(onVerPolitica: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    "Aviso de privacidade (LGPD – Lei nº 13.709/2018)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            TextosLgpd.resumo.forEach { (titulo, texto) ->
                Text(
                    text = "$titulo: $texto",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                "Responsável pelos dados: ${TextosLgpd.controlador}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
            )
            TextButton(onClick = onVerPolitica, contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text("Ler a política de privacidade completa")
            }
        }
    }
}

@Composable
private fun CaixaAceite(marcado: Boolean, onMudar: (Boolean) -> Unit, texto: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onMudar(!marcado) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = marcado, onCheckedChange = onMudar)
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}
