package br.com.ecodenuncia.ui.adm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.ecodenuncia.adm.PainelDados
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.data.model.Gravidade
import br.com.ecodenuncia.data.model.StatusAnalise
import br.com.ecodenuncia.ui.theme.VermelhoArea

/** Visão geral: números principais e gráficos por tipo de dano, gravidade, status e bairro. */
@Composable
fun AbaResumo(dados: PainelDados) {
    val denuncias = dados.denuncias
    val trintaDias = System.currentTimeMillis() - 30L * 86_400_000L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                CartaoIndicador(denuncias.size.toString(), "denúncias no total", Modifier.weight(1f))
                CartaoIndicador(denuncias.count { it.dataHora >= trintaDias }.toString(), "nos últimos 30 dias", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                CartaoIndicador(dados.denunciantes.size.toString(), "denunciantes", Modifier.weight(1f))
                CartaoIndicador(dados.fotos.size.toString(), "fotos recebidas", Modifier.weight(1f))
            }
        }
        item {
            CartaoSecao("Por tipo de dano") {
                GraficoBarras(
                    DanoAmbiental.entries
                        .map { dano -> dano.rotulo to denuncias.count { dano in it.danos } }
                        .filter { it.second > 0 }
                        .sortedByDescending { it.second },
                    VermelhoArea,
                )
            }
        }
        item {
            CartaoSecao("Por gravidade") {
                GraficoBarras(
                    Gravidade.entries.reversed().map { g -> g.rotulo to denuncias.count { it.gravidade == g } },
                    MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        item {
            CartaoSecao("Situação das denúncias") {
                GraficoBarras(
                    StatusAnalise.TODOS.map { s -> s to denuncias.count { it.status == s } },
                    MaterialTheme.colorScheme.primary,
                )
            }
        }
        item {
            CartaoSecao("Bairros com mais denúncias") {
                GraficoBarras(
                    denuncias.groupingBy { it.bairro.ifBlank { "(sem bairro)" } }.eachCount()
                        .entries.sortedByDescending { it.value }.take(8).map { it.key to it.value },
                    MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}
