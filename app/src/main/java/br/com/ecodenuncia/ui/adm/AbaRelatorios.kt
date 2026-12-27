package br.com.ecodenuncia.ui.adm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.ecodenuncia.adm.PainelDados
import br.com.ecodenuncia.adm.relatorio.Periodo
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.data.model.StatusAnalise

/** Relatórios em PDF e Excel para os órgãos competentes, com filtros. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AbaRelatorios(dados: PainelDados, vm: AdmViewModel) {
    val filtro = vm.filtroRelatorio
    val quantidade = filtro.aplicar(dados.denuncias).size
    val gerando = vm.progressoRelatorio != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CartaoSecao("Período") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Periodo.entries.forEach { p ->
                    FilterChip(
                        selected = filtro.periodo == p,
                        onClick = { vm.filtroRelatorio = filtro.copy(periodo = p) },
                        label = { Text(p.rotulo) },
                    )
                }
            }
        }
        CartaoSecao("Tipo de dano") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filtro.dano == null,
                    onClick = { vm.filtroRelatorio = filtro.copy(dano = null) },
                    label = { Text("Todos") },
                )
                DanoAmbiental.entries.forEach { d ->
                    FilterChip(
                        selected = filtro.dano == d,
                        onClick = { vm.filtroRelatorio = filtro.copy(dano = if (filtro.dano == d) null else d) },
                        label = { Text(d.rotulo) },
                    )
                }
            }
        }
        CartaoSecao("Situação") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filtro.status == null,
                    onClick = { vm.filtroRelatorio = filtro.copy(status = null) },
                    label = { Text("Todas") },
                )
                StatusAnalise.TODOS.forEach { s ->
                    FilterChip(
                        selected = filtro.status == s,
                        onClick = { vm.filtroRelatorio = filtro.copy(status = if (filtro.status == s) null else s) },
                        label = { Text(s) },
                    )
                }
            }
        }
        CartaoSecao("Opções") {
            Opcao(
                titulo = "Incluir dados pessoais dos denunciantes",
                detalhe = "Nome, telefone e e-mail. Pela LGPD, inclua só se o órgão realmente precisar.",
                marcado = filtro.incluirDadosPessoais,
                onMudar = { vm.filtroRelatorio = filtro.copy(incluirDadosPessoais = it) },
            )
            Opcao(
                titulo = "Incluir fotos no PDF",
                detalhe = "Coloca a primeira foto de cada denúncia (até 40 denúncias).",
                marcado = filtro.incluirFotos,
                onMudar = { vm.filtroRelatorio = filtro.copy(incluirFotos = it) },
            )
        }

        Text(
            if (quantidade == 1) "1 denúncia será incluída no relatório." else "$quantidade denúncias serão incluídas no relatório.",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Button(
            onClick = { vm.gerarRelatorio(pdf = true) },
            enabled = !gerando && quantidade > 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
            Text("Gerar relatório em PDF", modifier = Modifier.padding(start = 8.dp))
        }
        OutlinedButton(
            onClick = { vm.gerarRelatorio(pdf = false) },
            enabled = !gerando && quantidade > 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(Icons.Filled.TableChart, contentDescription = null)
            Text("Gerar planilha Excel", modifier = Modifier.padding(start = 8.dp))
        }

        vm.progressoRelatorio?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(it, modifier = Modifier.padding(start = 12.dp))
            }
        }

        Text(
            "Depois de gerado, escolha onde enviar ou salvar: e-mail, WhatsApp, Google Drive, Arquivos…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Opcao(titulo: String, detalhe: String, marcado: Boolean, onMudar: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = marcado, onCheckedChange = onMudar)
    }
}
