package br.com.ecodenuncia.ui.componentes

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.ecodenuncia.R
import br.com.ecodenuncia.ui.theme.VermelhoArea
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

/** Uma área denunciada no mapa: pino + círculo vermelho do tamanho do [raioMetros]. */
data class AreaMapa(
    val chave: String,
    val latitude: Double,
    val longitude: Double,
    val raioMetros: Double,
    val titulo: String,
)

/** Centro aproximado do Brasil, usado antes de haver denúncias. */
private val CENTRO_BRASIL = GeoPoint(-14.235, -51.925)

private fun temPermissaoLocalizacao(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Mapa OpenStreetMap (gratuito, sem chave de API) usado na "Análise da área" e no painel ADM.
 * Desenha uma marcação VERMELHA para cada área e avisa qual foi tocada em [onSelecionar].
 */
@Composable
fun MapaOsm(
    areas: List<AreaMapa>,
    onSelecionar: (String?) -> Unit,
    modifier: Modifier = Modifier,
    pedirLocalizacao: Boolean = true,
    espacoTopoBotoes: Dp = 12.dp,
    onSemSinal: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val selecionar by rememberUpdatedState(onSelecionar)

    var mapaPronto by remember { mutableStateOf(false) }
    val mapa = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setMinZoomLevel(3.0)
            setMaxZoomLevel(19.0)
            controller.setZoom(4.0)
            controller.setCenter(CENTRO_BRASIL)
            // Toque em área vazia do mapa fecha o cartão de detalhes
            overlays.add(0, MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    selecionar(null)
                    return false
                }

                override fun longPressHelper(p: GeoPoint?): Boolean = false
            }))
            addOnFirstLayoutListener { _, _, _, _, _ -> mapaPronto = true }
        }
    }
    val iconeVermelho = remember {
        val vetor = requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_marcador_vermelho))
        BitmapDrawable(context.resources, vetor.toBitmap())
    }
    val camadasAreas = remember { mutableListOf<Overlay>() }
    val camadaMinhaPosicao = remember { mutableStateOf<MyLocationNewOverlay?>(null) }

    // Ciclo de vida do mapa (pausa downloads/GPS quando o app vai para segundo plano)
    DisposableEffect(lifecycleOwner) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> {
                    mapa.onResume()
                    camadaMinhaPosicao.value?.enableMyLocation()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    mapa.onPause()
                    camadaMinhaPosicao.value?.disableMyLocation()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observador)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observador)
            camadaMinhaPosicao.value?.disableMyLocation()
            mapa.onDetach()
        }
    }

    // "Ponto azul" com a posição de quem está usando o app
    var temLocalizacao by remember { mutableStateOf(temPermissaoLocalizacao(context)) }
    val pedirPermissao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { temLocalizacao = temPermissaoLocalizacao(context) }
    val permissoes = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

    LaunchedEffect(Unit) {
        if (pedirLocalizacao && !temLocalizacao) pedirPermissao.launch(permissoes)
    }
    LaunchedEffect(temLocalizacao) {
        if (temLocalizacao && camadaMinhaPosicao.value == null) {
            val camada = MyLocationNewOverlay(GpsMyLocationProvider(context), mapa)
            camada.enableMyLocation()
            mapa.overlays.add(camada)
            camadaMinhaPosicao.value = camada
            mapa.invalidate()
        }
    }

    // Redesenha as marcações vermelhas sempre que a lista muda
    LaunchedEffect(areas) {
        mapa.overlays.removeAll(camadasAreas)
        camadasAreas.clear()
        val corBorda = VermelhoArea.toArgb()
        val corPreenchimento = VermelhoArea.copy(alpha = 0.30f).toArgb()
        val circulos = mutableListOf<Overlay>()
        val marcadores = mutableListOf<Overlay>()
        areas.forEach { area ->
            val ponto = GeoPoint(area.latitude, area.longitude)
            circulos += Polygon().apply {
                setPoints(Polygon.pointsAsCircle(ponto, area.raioMetros))
                fillPaint.color = corPreenchimento
                outlinePaint.color = corBorda
                outlinePaint.strokeWidth = 4f
                setOnClickListener { _, _, _ ->
                    selecionar(area.chave)
                    true
                }
            }
            marcadores += Marker(mapa).apply {
                position = ponto
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = iconeVermelho
                title = area.titulo
                setOnMarkerClickListener { _, _ ->
                    selecionar(area.chave)
                    true // true = não abre o balão padrão; a tela mostra um cartão
                }
            }
        }
        camadasAreas += circulos
        camadasAreas += marcadores // pinos por cima dos círculos
        mapa.overlays.addAll(camadasAreas)
        mapa.invalidate()
    }

    // Enquadra as áreas (só quando a lista de chaves muda, não a cada atualização de status)
    val chaves = areas.map { it.chave }
    LaunchedEffect(chaves, mapaPronto) {
        if (!mapaPronto || areas.isEmpty()) return@LaunchedEffect
        val pontos = areas.map { GeoPoint(it.latitude, it.longitude) }
        if (pontos.distinctBy { it.latitude to it.longitude }.size == 1) {
            mapa.controller.animateTo(pontos.first(), 16.0, 800L)
        } else {
            mapa.zoomToBoundingBox(BoundingBox.fromGeoPoints(pontos), true, 150)
        }
    }

    Box(modifier) {
        AndroidView(factory = { mapa }, modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = espacoTopoBotoes, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallFloatingActionButton(onClick = { mapa.controller.zoomIn() }) {
                Icon(Icons.Filled.Add, contentDescription = "Aproximar")
            }
            SmallFloatingActionButton(onClick = { mapa.controller.zoomOut() }) {
                Icon(Icons.Filled.Remove, contentDescription = "Afastar")
            }
            SmallFloatingActionButton(onClick = {
                val posicao = camadaMinhaPosicao.value?.myLocation
                when {
                    posicao != null -> mapa.controller.animateTo(posicao, 17.0, 800L)
                    !temLocalizacao -> pedirPermissao.launch(permissoes)
                    else -> onSemSinal()
                }
            }) {
                Icon(Icons.Filled.MyLocation, contentDescription = "Minha localização")
            }
        }
    }
}

/** Crédito obrigatório pelos termos de uso do OpenStreetMap. */
@Composable
fun CreditoOsm(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        shape = RoundedCornerShape(4.dp),
    ) {
        Text(
            "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
