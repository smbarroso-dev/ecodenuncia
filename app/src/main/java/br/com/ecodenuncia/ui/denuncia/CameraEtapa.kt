package br.com.ecodenuncia.ui.denuncia

import android.annotation.SuppressLint
import android.content.Intent
import android.location.Location
import android.provider.Settings
import android.util.Log
import android.util.Size
import android.view.MotionEvent
import android.view.OrientationEventListener
import android.view.ScaleGestureDetector
import androidx.activity.compose.BackHandler
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.ecodenuncia.ui.componentes.AoRetomar
import br.com.ecodenuncia.ui.componentes.MiniaturaFoto
import br.com.ecodenuncia.ui.componentes.VisualizadorFoto
import br.com.ecodenuncia.util.Endereco
import java.util.concurrent.Executors
import kotlin.math.roundToInt

private const val TAG = "CameraEtapa"

/**
 * Etapa 1 da denúncia: câmera com GPS.
 * - Fotos em qualquer ângulo (em pé, deitado, de cabeça para baixo) e com câmera traseira ou frontal;
 * - zoom com dois dedos;
 * - rua, bairro, data, hora e coordenadas gravados na parte de baixo da foto;
 * - depois de cada foto, o denunciante confere a imagem antes de usar.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun CameraEtapa(vm: DenunciaViewModel, onSair: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbar = remember { SnackbarHostState() }
    var confirmarDescarte by remember { mutableStateOf(false) }
    var gpsLigado by remember { mutableStateOf(vm.localizacaoAtiva()) }
    var cameraFrontal by rememberSaveable { mutableStateOf(false) }
    var temCameraFrontal by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var fotoAberta by remember { mutableStateOf<FotoCapturada?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    // Resolução moderada (~1920x1440): suficiente para a evidência e evita falta de memória
    val seletorResolucao = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(
                ResolutionStrategy(Size(1920, 1440), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
            )
            .build()
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setResolutionSelector(seletorResolucao)
            .build()
    }
    val executorCaptura = remember { Executors.newSingleThreadExecutor() }

    // Acompanha a posição FÍSICA do celular: a foto sai sempre "em pé", em qualquer ângulo
    DisposableEffect(Unit) {
        val ouvinte = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientacao: Int) {
                if (orientacao == OrientationEventListener.ORIENTATION_UNKNOWN) return
                imageCapture.targetRotation = when (orientacao) {
                    in 45 until 135 -> android.view.Surface.ROTATION_270
                    in 135 until 225 -> android.view.Surface.ROTATION_180
                    in 225 until 315 -> android.view.Surface.ROTATION_90
                    else -> android.view.Surface.ROTATION_0
                }
            }
        }
        ouvinte.enable()
        vm.iniciarGps()
        onDispose {
            ouvinte.disable()
            vm.pararGps()
            executorCaptura.shutdown()
        }
    }

    // Liga a câmera escolhida (traseira ou frontal)
    DisposableEffect(lifecycleOwner, cameraFrontal) {
        var ativo = true
        var provider: ProcessCameraProvider? = null
        val futuro = ProcessCameraProvider.getInstance(context)
        futuro.addListener({
            if (!ativo) return@addListener
            try {
                val p = futuro.get()
                provider = p
                temCameraFrontal = p.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                val seletor = if (cameraFrontal && temCameraFrontal) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                val preview = Preview.Builder()
                    .setResolutionSelector(seletorResolucao)
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                p.unbindAll()
                camera = p.bindToLifecycle(lifecycleOwner, seletor, preview, imageCapture)
            } catch (e: Exception) {
                Log.e(TAG, "Não foi possível abrir a câmera", e)
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            ativo = false
            provider?.unbindAll()
            camera = null
        }
    }

    // Zoom com dois dedos (pinça) na imagem da câmera
    DisposableEffect(previewView) {
        val detector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val cam = camera ?: return false
                val zoom = cam.cameraInfo.zoomState.value ?: return false
                val novo = (zoom.zoomRatio * detector.scaleFactor).coerceIn(zoom.minZoomRatio, zoom.maxZoomRatio)
                cam.cameraControl.setZoomRatio(novo)
                return true
            }
        })
        previewView.setOnTouchListener { v, evento ->
            detector.onTouchEvent(evento)
            if (evento.action == MotionEvent.ACTION_UP) v.performClick()
            true
        }
        onDispose { previewView.setOnTouchListener(null) }
    }

    AoRetomar { gpsLigado = vm.localizacaoAtiva() }

    LaunchedEffect(vm.mensagem) {
        vm.mensagem?.let {
            snackbar.showSnackbar(it)
            vm.mensagemExibida()
        }
    }

    BackHandler {
        if (vm.fotos.isNotEmpty()) confirmarDescarte = true else onSair()
    }

    fun capturar() {
        val local: Location = vm.iniciarCaptura() ?: return
        imageCapture.takePicture(executorCaptura, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                try {
                    val rotacao = image.imageInfo.rotationDegrees
                    val bitmap = image.toBitmap()
                    vm.processarFoto(bitmap, rotacao, local)
                } catch (e: Exception) {
                    vm.falhaNaCaptura(e)
                } finally {
                    image.close()
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e(TAG, "Erro na captura", exception)
                vm.falhaNaCaptura(exception)
            }
        })
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        // ---------- topo: voltar, GPS e endereço atual
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (vm.fotos.isNotEmpty()) confirmarDescarte = true else onSair() },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.45f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                }
                Spacer(Modifier.weight(1f))
                StatusGps(
                    local = vm.localizacao,
                    gpsLigado = gpsLigado,
                    onAtivar = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                )
            }
            EnderecoAtual(vm.enderecoAtual, temSinal = vm.localizacao != null)
        }

        // ---------- base: miniaturas + trocar câmera + disparo + avançar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.5f))
                .navigationBarsPadding()
                .padding(vertical = 12.dp),
        ) {
            if (vm.fotos.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(vm.fotos, key = { it.arquivo.name }) { foto ->
                        MiniaturaFoto(
                            arquivo = foto.arquivo,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClickLabel = "Ver foto") { fotoAberta = foto },
                        )
                    }
                }
                Spacer(Modifier.size(8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (temCameraFrontal) {
                            IconButton(
                                onClick = { cameraFrontal = !cameraFrontal },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.2f),
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(Icons.Filled.Cameraswitch, contentDescription = "Trocar câmera (frontal/traseira)")
                            }
                        }
                        Text(
                            "${vm.fotos.size}/${DenunciaViewModel.MAX_FOTOS} fotos",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                BotaoDisparo(processando = vm.processandoFoto, onClick = { capturar() })
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Button(
                        onClick = vm::irParaClassificacao,
                        enabled = vm.fotos.isNotEmpty() && !vm.processandoFoto,
                    ) {
                        Text("Avançar")
                    }
                }
            }
        }

        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.Center))
    }

    // ---------- revisão da foto recém-tirada
    vm.fotoEmRevisao?.let { foto ->
        VisualizadorFoto(
            arquivo = foto.arquivo,
            titulo = "Confira a foto",
            onFechar = vm::descartarFotoEmRevisao,
        ) {
            OutlinedButton(onClick = vm::descartarFotoEmRevisao) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Text("Tirar outra", modifier = Modifier.padding(start = 6.dp), color = Color.White)
            }
            Button(onClick = vm::usarFotoEmRevisao) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Text("Usar esta foto", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }

    // ---------- foto já usada, aberta pela miniatura
    fotoAberta?.let { foto ->
        VisualizadorFoto(
            arquivo = foto.arquivo,
            titulo = "Foto ${vm.fotos.indexOf(foto) + 1} de ${vm.fotos.size}",
            onFechar = { fotoAberta = null },
        ) {
            OutlinedButton(onClick = {
                vm.removerFoto(foto)
                fotoAberta = null
            }) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = Color.White)
                Text("Remover", modifier = Modifier.padding(start = 6.dp), color = Color.White)
            }
        }
    }

    if (confirmarDescarte) {
        AlertDialog(
            onDismissRequest = { confirmarDescarte = false },
            title = { Text("Descartar denúncia?") },
            text = { Text("As fotos tiradas serão apagadas.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDescarte = false
                    vm.descartarTudo()
                    onSair()
                }) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDescarte = false }) { Text("Continuar") }
            },
        )
    }
}

@Composable
private fun EnderecoAtual(endereco: Endereco?, temSinal: Boolean) {
    if (!temSinal) return
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.55f),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFFF8A80))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    endereco?.linha1?.takeIf { it.isNotBlank() } ?: "Buscando endereço…",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                endereco?.linha2?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusGps(local: Location?, gpsLigado: Boolean, onAtivar: () -> Unit) {
    val (texto, cor, icone) = when {
        !gpsLigado -> Triple("GPS desligado — toque para ativar", Color(0xFFC62828), Icons.Filled.GpsOff)
        local == null -> Triple("Buscando GPS…", Color(0xFFF9A825), Icons.Filled.GpsNotFixed)
        else -> Triple("GPS ±${local.accuracy.roundToInt()} m", Color(0xFF2E7D32), Icons.Filled.GpsFixed)
    }
    Surface(
        onClick = onAtivar,
        enabled = !gpsLigado,
        shape = RoundedCornerShape(50),
        color = cor,
        contentColor = Color.White,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icone, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun BotaoDisparo(processando: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(76.dp)
            .border(4.dp, Color.White, CircleShape)
            .padding(8.dp)
            .clip(CircleShape)
            .background(if (processando) Color.Gray else Color.White)
            .clickable(enabled = !processando, onClickLabel = "Tirar foto", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (processando) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp, color = Color.White)
        }
    }
}
