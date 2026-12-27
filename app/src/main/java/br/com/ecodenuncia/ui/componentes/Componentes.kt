package br.com.ecodenuncia.ui.componentes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.ecodenuncia.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Mostra uma miniatura de um arquivo de imagem, carregada fora da thread principal. */
@Composable
fun MiniaturaFoto(arquivo: File, modifier: Modifier = Modifier, ladoPx: Int = 256) {
    val imagem by produceState<ImageBitmap?>(initialValue = null, arquivo) {
        value = withContext(Dispatchers.IO) {
            ImageUtils.carregarMiniatura(arquivo, ladoPx)?.asImageBitmap()
        }
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        imagem?.let {
            Image(
                bitmap = it,
                contentDescription = "Foto do local",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Miniatura de uma foto que está na central (painel ADM). [carregar] baixa o arquivo
 * (ou pega a cópia já baixada) e devolve null se não conseguir.
 */
@Composable
fun MiniaturaRemota(
    arquivoId: String,
    carregar: suspend (String) -> File?,
    modifier: Modifier = Modifier,
    ladoPx: Int = 256,
) {
    val estado by produceState<Pair<Boolean, ImageBitmap?>>(initialValue = true to null, arquivoId) {
        val arquivo = if (arquivoId.isBlank()) null else carregar(arquivoId)
        val bitmap = arquivo?.let { withContext(Dispatchers.IO) { ImageUtils.carregarMiniatura(it, ladoPx)?.asImageBitmap() } }
        value = false to bitmap
    }
    val (carregando, imagem) = estado
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        when {
            imagem != null -> Image(
                bitmap = imagem,
                contentDescription = "Foto do local",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            carregando -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else -> Icon(Icons.Filled.BrokenImage, contentDescription = "Foto indisponível")
        }
    }
}

/**
 * Foto em tela cheia, com zoom (pinça), título no topo e botões de ação embaixo.
 *
 * O endereço, a data, a hora e as coordenadas NÃO são repetidos aqui: eles já estão
 * gravados na própria foto (faixa da parte de baixo). Topo, foto e botões ficam em
 * faixas separadas, então nada fica por cima da imagem. [arquivo] null = ainda carregando.
 */
@Composable
fun VisualizadorFoto(
    arquivo: File?,
    titulo: String,
    onFechar: () -> Unit,
    acoes: (@Composable RowScope.() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onFechar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val imagem by produceState<ImageBitmap?>(initialValue = null, arquivo) {
            value = arquivo?.let { withContext(Dispatchers.IO) { ImageUtils.carregarMiniatura(it, 1600)?.asImageBitmap() } }
        }
        var escala by remember { mutableFloatStateOf(1f) }
        var deslocamento by remember { mutableStateOf(Offset.Zero) }
        val gestos = rememberTransformableState { zoom, mover, _ ->
            escala = (escala * zoom).coerceIn(1f, 5f)
            deslocamento = if (escala == 1f) Offset.Zero else deslocamento + mover
        }

        Column(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // ---------- topo: fechar + título
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onFechar,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.15f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Fechar")
                }
                Text(
                    titulo,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            // ---------- foto (com a faixa de endereço gravada embaixo)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentAlignment = Alignment.Center,
            ) {
                val atual = imagem
                if (atual == null) {
                    CircularProgressIndicator(color = Color.White)
                } else {
                    Image(
                        bitmap = atual,
                        contentDescription = titulo,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .transformable(gestos)
                            .graphicsLayer {
                                scaleX = escala
                                scaleY = escala
                                translationX = deslocamento.x
                                translationY = deslocamento.y
                            },
                    )
                }
            }

            // ---------- botões
            if (acoes != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    content = acoes,
                )
            } else {
                Spacer(
                    Modifier
                        .navigationBarsPadding()
                        .height(16.dp)
                )
            }
        }
    }
}

/** Título de seção + conteúdo. */
@Composable
fun Secao(
    titulo: String,
    subtitulo: String? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            subtitulo?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        conteudo()
    }
}

/** Executa [acao] sempre que a tela volta ao primeiro plano (ex.: voltou das Configurações). */
@Composable
fun AoRetomar(acao: () -> Unit) {
    val dono = LocalLifecycleOwner.current
    val acaoAtual by rememberUpdatedState(acao)
    DisposableEffect(dono) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) acaoAtual()
        }
        dono.lifecycle.addObserver(observador)
        onDispose { dono.lifecycle.removeObserver(observador) }
    }
}
