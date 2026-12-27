package br.com.ecodenuncia.ui.denuncia

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.ecodenuncia.ui.AppViewModelProvider
import br.com.ecodenuncia.ui.componentes.AoRetomar

private val PERMISSOES = arrayOf(
    Manifest.permission.CAMERA,
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private fun temPermissoes(context: Context): Boolean {
    fun ok(p: String) = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED
    // Localização PRECISA é obrigatória: a "aproximada" pode errar por quilômetros.
    return ok(Manifest.permission.CAMERA) && ok(Manifest.permission.ACCESS_FINE_LOCATION)
}

/**
 * Tela do botão "Denúncia". Controla as permissões e alterna entre:
 * 1) câmera (captura com geolocalização) e 2) classificação dos danos.
 */
@Composable
fun DenunciaScreen(
    onConcluir: () -> Unit,
    onVoltar: () -> Unit,
    vm: DenunciaViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val context = LocalContext.current
    var permissoesOk by remember { mutableStateOf(temPermissoes(context)) }
    var jaPediu by rememberSaveable { mutableStateOf(false) }

    val pedirPermissoes = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        jaPediu = true
        permissoesOk = temPermissoes(context)
    }

    // Reavalia ao voltar das Configurações do Android
    AoRetomar { permissoesOk = temPermissoes(context) }

    LaunchedEffect(Unit) {
        if (!permissoesOk) pedirPermissoes.launch(PERMISSOES)
    }

    if (!permissoesOk) {
        TelaPermissoes(
            jaPediu = jaPediu,
            onPedir = { pedirPermissoes.launch(PERMISSOES) },
            onAbrirConfiguracoes = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                )
            },
            onVoltar = onVoltar,
        )
        return
    }

    when (vm.etapa) {
        Etapa.CAMERA -> CameraEtapa(vm = vm, onSair = onVoltar)
        Etapa.CLASSIFICACAO -> ClassificacaoEtapa(vm = vm)
    }

    if (vm.concluida) {
        AlertDialog(
            onDismissRequest = onConcluir,
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Denúncia registrada!") },
            text = {
                Text(
                    "As fotos (PNG) e a planilha (Excel) serão enviadas automaticamente para a central do " +
                        "EcoDenúncia, que avisa os administradores por e-mail. Se o aparelho estiver sem internet, " +
                        "o envio será feito assim que a conexão voltar."
                )
            },
            confirmButton = { TextButton(onClick = onConcluir) { Text("OK") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelaPermissoes(
    jaPediu: Boolean,
    onPedir: () -> Unit,
    onAbrirConfiguracoes: () -> Unit,
    onVoltar: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Denúncia") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Icon(
                Icons.Filled.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text("Permissões necessárias", style = MaterialTheme.typography.titleLarge)
            Text(
                "Para registrar uma denúncia o app precisa da CÂMERA e da LOCALIZAÇÃO PRECISA, " +
                    "para que cada imagem fique marcada com as coordenadas do local.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onPedir, modifier = Modifier.fillMaxWidth()) {
                Text("Conceder permissões")
            }
            if (jaPediu) {
                OutlinedButton(onClick = onAbrirConfiguracoes, modifier = Modifier.fillMaxWidth()) {
                    Text("Abrir configurações do app")
                }
            }
        }
    }
}
