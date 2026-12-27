package br.com.ecodenuncia.ui.adm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.ecodenuncia.adm.DenunciaCentral
import br.com.ecodenuncia.adm.PainelDados
import br.com.ecodenuncia.data.model.StatusAnalise
import br.com.ecodenuncia.ui.componentes.MiniaturaRemota
import br.com.ecodenuncia.util.Formatadores

/** Lista de denúncias com filtro por status e busca (nº, rua, bairro, cidade, nome ou dano). */
@Composable
fun AbaDenuncias(dados: PainelDados, vm: AdmViewModel) {
    val lista = vm.denunciasFiltradas()
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = vm.busca,
            onValueChange = { vm.busca = it },
            placeholder = { Text("Buscar por nº, rua, bairro, nome ou dano") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = vm.filtroStatus == null,
                    onClick = { vm.filtroStatus = null },
                    label = { Text("Todas (${dados.denuncias.size})") },
                )
            }
            items(StatusAnalise.TODOS) { status ->
                FilterChip(
                    selected = vm.filtroStatus == status,
                    onClick = { vm.filtroStatus = if (vm.filtroStatus == status) null else status },
                    label = { Text("$status (${dados.denuncias.count { it.status == status }})") },
                )
            }
        }
        if (lista.isEmpty()) {
            Text(
                "Nenhuma denúncia encontrada.",
                modifier = Modifier.padding(24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(lista, key = { it.uid }) { d ->
                ItemDenuncia(d, dados, vm) { vm.abrirDenuncia(d.uid) }
            }
        }
    }
}

@Composable
private fun ItemDenuncia(d: DenunciaCentral, dados: PainelDados, vm: AdmViewModel, onClick: () -> Unit) {
    val foto = dados.fotosDe(d.uid).firstOrNull()
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MiniaturaRemota(
                arquivoId = foto?.let { f -> f.miniaturaId.ifBlank { f.arquivoId } }.orEmpty(),
                carregar = { vm.foto(it) },
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Nº ${d.numero}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    EtiquetaStatus(d.status)
                }
                Text(Formatadores.dataHoraCurta(d.dataHora), style = MaterialTheme.typography.bodySmall)
                Text(d.danosTexto, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${d.local} · ${d.gravidade?.rotulo ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
