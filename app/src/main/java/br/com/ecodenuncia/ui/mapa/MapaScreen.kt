package br.com.ecodenuncia.ui.mapa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.ecodenuncia.data.local.DenunciaComFotos
import br.com.ecodenuncia.data.local.fotosOrdenadas
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.ui.AppViewModelProvider
import br.com.ecodenuncia.ui.componentes.AreaMapa
import br.com.ecodenuncia.ui.componentes.CreditoOsm
import br.com.ecodenuncia.ui.componentes.MapaOsm
import br.com.ecodenuncia.ui.componentes.MiniaturaFoto
import br.com.ecodenuncia.ui.theme.VermelhoArea
import br.com.ecodenuncia.util.Formatadores
import kotlinx.coroutines.launch
import java.io.File

/**
 * Tela "Análise da área" do denunciante: mapa OpenStreetMap com uma marcação
 * VERMELHA (pino + círculo) para cada área cadastrada neste aparelho.
 * O tamanho do círculo indica a gravidade.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaScreen(
    onVoltar: () -> Unit,
    vm: MapaViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val escopo = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val todas by vm.denuncias.collectAsStateWithLifecycle()
    val filtro = vm.filtro
    val filtradas = remember(todas, filtro) {
        todas.orEmpty().filter { filtro == null || filtro in it.denuncia.danos }
    }
    val danosPresentes = remember(todas) {
        DanoAmbiental.entries.filter { dano -> todas.orEmpty().any { dano in it.denuncia.danos } }
    }
    val areas = remember(filtradas) {
        filtradas.map {
            val d = it.denuncia
            AreaMapa(d.id.toString(), d.latitude, d.longitude, d.gravidade.raioMetros, "Denúncia ${d.id}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Análise da área", fontWeight = FontWeight.Bold)
                        Text(
                            if (filtradas.size == 1) "1 área marcada" else "${filtradas.size} áreas marcadas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            MapaOsm(
                areas = areas,
                onSelecionar = { chave -> vm.selecionar(filtradas.find { it.denuncia.id.toString() == chave }) },
                modifier = Modifier.fillMaxSize(),
                espacoTopoBotoes = if (danosPresentes.isNotEmpty()) 64.dp else 12.dp,
                onSemSinal = { escopo.launch { snackbar.showSnackbar("Aguardando sinal do GPS…") } },
            )

            if (danosPresentes.isNotEmpty()) {
                FiltrosDano(danosPresentes, filtro, vm::aplicarFiltro)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (todas != null && todas.orEmpty().isEmpty()) {
                    Aviso("Nenhuma área cadastrada ainda. Faça uma denúncia para marcar a primeira área.")
                }
                val selecionada = vm.selecionada
                if (selecionada != null) {
                    CartaoDenuncia(selecionada, onFechar = { vm.selecionar(null) })
                } else if (filtradas.isNotEmpty()) {
                    Legenda()
                }
                CreditoOsm(Modifier.align(Alignment.End))
            }
        }
    }
}

/** Linha de filtros por tipo de dano (usada também no painel ADM). */
@Composable
fun FiltrosDano(danos: List<DanoAmbiental>, selecionado: DanoAmbiental?, onSelecionar: (DanoAmbiental?) -> Unit) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { FiltroChip("Todas", selecionado == null) { onSelecionar(null) } }
        items(danos) { dano ->
            FiltroChip(dano.rotulo, selecionado == dano) { onSelecionar(if (selecionado == dano) null else dano) }
        }
    }
}

@Composable
private fun FiltroChip(rotulo: String, selecionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selecionado,
        onClick = onClick,
        label = { Text(rotulo) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    )
}

@Composable
private fun Aviso(texto: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Info, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(texto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Legenda das marcações vermelhas (usada também no painel ADM). */
@Composable
fun Legenda() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(VermelhoArea.copy(alpha = 0.35f))
                    .border(2.dp, VermelhoArea, CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Área denunciada — quanto maior o círculo, maior a gravidade",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun CartaoDenuncia(item: DenunciaComFotos, onFechar: () -> Unit) {
    val d = item.denuncia
    val primeiraFoto = item.fotosOrdenadas().firstOrNull()
    val local = listOf(d.enderecoRua, d.enderecoBairro).filter { it.isNotBlank() }.joinToString(" — ")
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Row(Modifier.padding(12.dp)) {
            if (primeiraFoto != null) {
                MiniaturaFoto(
                    arquivo = File(primeiraFoto.caminho),
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    d.numeroCentral?.let { "Denúncia nº $it" } ?: "Denúncia (aguardando número)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(Formatadores.dataHoraCurta(d.dataHora), style = MaterialTheme.typography.bodySmall)
                if (local.isNotBlank()) Text(local, style = MaterialTheme.typography.bodySmall)
                Text(
                    d.danos.joinToString(", ") { it.rotulo } + if (d.outroDano.isNotBlank()) " (${d.outroDano})" else "",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Gravidade: ${d.gravidade.rotulo} • ${item.fotos.size} foto(s)",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "${d.statusEnvio.rotulo} • ${Formatadores.coordenadas(d.latitude, d.longitude)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onFechar) {
                Icon(Icons.Filled.Close, contentDescription = "Fechar")
            }
        }
    }
}
