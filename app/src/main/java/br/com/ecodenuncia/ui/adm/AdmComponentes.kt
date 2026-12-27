package br.com.ecodenuncia.ui.adm

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Etiqueta colorida com o status da análise da denúncia. */
@Composable
fun EtiquetaStatus(status: String, modifier: Modifier = Modifier) {
    val (fundo, texto) = when (status) {
        "Nova" -> Color(0xFFFFDAD6) to Color(0xFF8C1D18)
        "Em análise" -> Color(0xFFFFF0C2) to Color(0xFF6B4E00)
        "Encaminhada" -> Color(0xFFD6E8FF) to Color(0xFF0B3D72)
        "Concluída" -> Color(0xFFC8EFC4) to Color(0xFF1B5E20)
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = fundo, contentColor = texto, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(
            status,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

/** Cartão com um número grande (indicador) e um rótulo. */
@Composable
fun CartaoIndicador(valor: String, rotulo: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(valor, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(rotulo, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Gráfico de barras horizontais simples (rótulo, barra proporcional e valor). */
@Composable
fun GraficoBarras(dados: List<Pair<String, Int>>, cor: Color, modifier: Modifier = Modifier) {
    val maximo = (dados.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (dados.isEmpty()) {
            Text("Sem dados ainda.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        dados.forEach { (rotulo, valor) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    rotulo,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(130.dp),
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(valor / maximo.toFloat())
                            .height(14.dp)
                            .background(cor)
                    )
                }
                Text(
                    valor.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .width(36.dp)
                        .padding(start = 6.dp),
                )
            }
        }
    }
}

/** Cartão com título, usado para agrupar conteúdo nas abas do painel. */
@Composable
fun CartaoSecao(titulo: String, modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            conteudo()
        }
    }
}
