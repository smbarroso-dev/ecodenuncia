package br.com.ecodenuncia.ui.adm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.ecodenuncia.adm.PainelDados
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.data.model.Gravidade
import br.com.ecodenuncia.ui.componentes.AreaMapa
import br.com.ecodenuncia.ui.componentes.CreditoOsm
import br.com.ecodenuncia.ui.componentes.MapaOsm
import br.com.ecodenuncia.ui.componentes.MiniaturaRemota
import br.com.ecodenuncia.ui.mapa.FiltrosDano
import br.com.ecodenuncia.ui.mapa.Legenda
import br.com.ecodenuncia.util.Formatadores

/** Todas as áreas denunciadas (de todos os aparelhos) em vermelho no mapa. */
@Composable
fun AbaMapaAdm(dados: PainelDados, vm: AdmViewModel) {
    val filtro = vm.filtroDanoMapa
    val filtradas = remember(dados, filtro) {
        dados.denuncias.filter { filtro == null || filtro in it.danos }
    }
    val danosPresentes = remember(dados) {
        DanoAmbiental.entries.filter { dano -> dados.denuncias.any { dano in it.danos } }
    }
    val areas = remember(filtradas) {
        filtradas.map {
            AreaMapa(it.uid, it.latitude, it.longitude, (it.gravidade ?: Gravidade.MEDIA).raioMetros, "Denúncia ${it.numero}")
        }
    }
    val selecionada = filtradas.find { it.uid == vm.selecionadaMapa }

    Box(Modifier.fillMaxSize()) {
        MapaOsm(
            areas = areas,
            onSelecionar = { vm.selecionadaMapa = it },
            modifier = Modifier.fillMaxSize(),
            pedirLocalizacao = false,
            espacoTopoBotoes = if (danosPresentes.isNotEmpty()) 64.dp else 12.dp,
        )
        if (danosPresentes.isNotEmpty()) {
            FiltrosDano(danosPresentes, filtro) {
                vm.filtroDanoMapa = it
                vm.selecionadaMapa = null
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (selecionada != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val foto = dados.fotosDe(selecionada.uid).firstOrNull()
                        MiniaturaRemota(
                            arquivoId = foto?.let { f -> f.miniaturaId.ifBlank { f.arquivoId } }.orEmpty(),
                            carregar = { vm.foto(it) },
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Nº ${selecionada.numero}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                EtiquetaStatus(selecionada.status)
                            }
                            Text(Formatadores.dataHoraCurta(selecionada.dataHora), style = MaterialTheme.typography.bodySmall)
                            Text(selecionada.danosTexto, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                            Text(selecionada.local, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { vm.abrirDenuncia(selecionada.uid) }) { Text("Ver detalhes") }
                        }
                    }
                }
            } else if (filtradas.isNotEmpty()) {
                Legenda()
            }
            CreditoOsm(Modifier.align(Alignment.End))
        }
    }
}
