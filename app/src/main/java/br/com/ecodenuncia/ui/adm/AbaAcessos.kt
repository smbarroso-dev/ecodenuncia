package br.com.ecodenuncia.ui.adm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.ecodenuncia.adm.PainelDados
import br.com.ecodenuncia.util.Formatadores

/** Controle de acessos: quem são os denunciantes, registro de entradas e pedidos LGPD. */
@Composable
fun AbaAcessos(dados: PainelDados) {
    var segmento by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(segmento == 0, onClick = { segmento = 0 }, label = { Text("Denunciantes (${dados.denunciantes.size})") })
            FilterChip(segmento == 1, onClick = { segmento = 1 }, label = { Text("Registro (${dados.acessos.size})") })
            FilterChip(segmento == 2, onClick = { segmento = 2 }, label = { Text("LGPD (${dados.pedidosLgpd.size})") })
        }
        when (segmento) {
            0 -> Denunciantes(dados)
            1 -> Registro(dados)
            else -> PedidosLgpd(dados)
        }
    }
}

@Composable
private fun Denunciantes(dados: PainelDados) {
    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        item { Aviso("Dados pessoais protegidos pela LGPD. Use apenas para apurar e encaminhar denúncias.") }
        items(dados.denunciantes) { p ->
            ListItem(
                headlineContent = { Text(p.nome.ifBlank { "(sem nome)" }) },
                supportingContent = {
                    Text(
                        listOf(
                            listOf(p.bairro, p.cidade).filter { it.isNotBlank() }.joinToString(", "),
                            listOf(p.telefone, p.email).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "sem contato informado" },
                            "Último acesso: ${if (p.ultimoAcesso > 0) Formatadores.dataHoraCurta(p.ultimoAcesso) else "-"}",
                        ).filter { it.isNotBlank() }.joinToString("\n"),
                    )
                },
                leadingContent = { Icon(Icons.Filled.Person, contentDescription = null) },
                trailingContent = { Text("${p.denuncias} denúncia(s)", style = MaterialTheme.typography.labelMedium) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun Registro(dados: PainelDados) {
    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        item { Aviso("Últimos ${dados.acessos.size} acessos (denunciantes e administradores).") }
        items(dados.acessos) { a ->
            ListItem(
                headlineContent = { Text(a.quem.ifBlank { "(sem identificação)" }) },
                supportingContent = {
                    Text(
                        listOf(Formatadores.dataHora(a.dataHora), listOf(a.bairro, a.cidade).filter { it.isNotBlank() }.joinToString(", "))
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                    )
                },
                leadingContent = {
                    Icon(
                        if (a.tipo == "ADM") Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                        contentDescription = a.tipo,
                    )
                },
                trailingContent = { Text(a.tipo, style = MaterialTheme.typography.labelMedium) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun PedidosLgpd(dados: PainelDados) {
    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Aviso(
                "Pedidos de exclusão de dados feitos pelos denunciantes. Para atender, apague ou anonimize os dados " +
                    "da pessoa na planilha da central (abas Denunciantes, Denúncias e Acessos).",
            )
        }
        if (dados.pedidosLgpd.isEmpty()) {
            item { Text("Nenhum pedido até agora.", modifier = Modifier.padding(16.dp)) }
        }
        items(dados.pedidosLgpd) { p ->
            ListItem(
                headlineContent = { Text(p.nome.ifBlank { "(sem nome)" }) },
                supportingContent = { Text("${Formatadores.dataHora(p.dataHora)}\n${p.pedido}\nContato: ${p.contato.ifBlank { "não informado" }}") },
                leadingContent = { Icon(Icons.Filled.Gavel, contentDescription = null) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun Aviso(texto: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(texto, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
    }
}
