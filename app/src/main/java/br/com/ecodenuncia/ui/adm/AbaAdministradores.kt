package br.com.ecodenuncia.ui.adm

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.ecodenuncia.adm.AdminCentral
import br.com.ecodenuncia.adm.PainelDados
import br.com.ecodenuncia.util.Formatadores

/**
 * Cadastro de outros administradores. Todos os dados continuam salvos na conta do e-mail
 * padrão (administrador principal); os demais só acessam o painel pelo app.
 */
@Composable
fun AbaAdministradores(dados: PainelDados, vm: AdmViewModel) {
    val souPrincipal = vm.sessao?.principal == true
    var nome by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var erro by rememberSaveable { mutableStateOf<String?>(null) }
    var remover by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CartaoSecao("Onde ficam os dados") {
            Text(
                "Todas as denúncias, fotos e planilhas ficam salvas no Google Drive do e-mail padrão (administrador " +
                    "principal, marcado com ★). Os administradores cadastrados aqui entram no painel com um código " +
                    "enviado ao próprio e-mail, mas não recebem cópia dos dados.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        CartaoSecao("Administradores") {
            dados.admins.sortedWith(compareByDescending<AdminCentral> { it.principal }.thenByDescending { it.ativo })
                .forEach { a ->
                    ListItem(
                        headlineContent = { Text(a.nome.ifBlank { a.email }) },
                        supportingContent = {
                            Text(
                                buildString {
                                    append(a.email)
                                    if (a.principal) append("\nAdministrador principal (e-mail padrão)")
                                    else if (!a.ativo) append("\nRemovido")
                                    else if (a.adicionadoPor.isNotBlank()) {
                                        append("\nAdicionado por ${a.adicionadoPor}")
                                        if (a.adicionadoEm > 0) append(" em ${Formatadores.data(a.adicionadoEm)}")
                                    }
                                },
                            )
                        },
                        leadingContent = {
                            Icon(if (a.principal) Icons.Filled.Star else Icons.Filled.AdminPanelSettings, contentDescription = null)
                        },
                        trailingContent = {
                            if (souPrincipal && !a.principal && a.ativo) {
                                IconButton(onClick = { remover = a.email }) {
                                    Icon(Icons.Filled.PersonRemove, contentDescription = "Remover ${a.email}")
                                }
                            }
                        },
                    )
                    HorizontalDivider()
                }
        }

        CartaoSecao("Adicionar administrador") {
            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it; erro = null },
                label = { Text("Nome") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; erro = null },
                label = { Text("E-mail") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                        erro = "Informe um e-mail válido."
                    } else {
                        vm.adicionarAdmin(email, nome) {
                            nome = ""
                            email = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null)
                Text("Adicionar", modifier = Modifier.padding(start = 8.dp))
            }
            Text(
                "A pessoa recebe um e-mail avisando que foi cadastrada. Para entrar, ela escolhe \"Administração (ADM)\" " +
                    "no app e informa esse e-mail." + if (!souPrincipal) " Só o administrador principal pode remover administradores." else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    remover?.let { alvo ->
        AlertDialog(
            onDismissRequest = { remover = null },
            title = { Text("Remover administrador?") },
            text = { Text("$alvo não poderá mais entrar no painel.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.removerAdmin(alvo)
                    remover = null
                }) { Text("Remover", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { remover = null }) { Text("Cancelar") } },
        )
    }
}
