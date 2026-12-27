package br.com.ecodenuncia.ui.denuncia

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.data.model.Gravidade
import br.com.ecodenuncia.ui.componentes.MiniaturaFoto
import br.com.ecodenuncia.ui.componentes.Secao
import br.com.ecodenuncia.ui.componentes.VisualizadorFoto
import br.com.ecodenuncia.util.Formatadores

/** Etapa 2 da denúncia: o usuário marca os danos ambientais que o local sofre. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClassificacaoEtapa(vm: DenunciaViewModel) {
    val snackbar = remember { SnackbarHostState() }
    var fotoAberta by remember { mutableStateOf<FotoCapturada?>(null) }

    LaunchedEffect(vm.mensagem) {
        vm.mensagem?.let {
            snackbar.showSnackbar(it)
            vm.mensagemExibida()
        }
    }

    BackHandler(enabled = !vm.salvando) { vm.voltarParaCamera() }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text("Classificar denúncia") },
                navigationIcon = {
                    IconButton(onClick = vm::voltarParaCamera, enabled = !vm.salvando) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar para a câmera")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = vm::enviar,
                    enabled = !vm.salvando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(52.dp),
                ) {
                    if (vm.salvando) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Enviar denúncia")
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // ---------- Fotos
            Secao(titulo = "Fotos (${vm.fotos.size})") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vm.fotos, key = { it.arquivo.name }) { foto ->
                        MiniaturaFoto(
                            arquivo = foto.arquivo,
                            modifier = Modifier
                                .size(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClickLabel = "Ver foto") { fotoAberta = foto },
                        )
                    }
                }
                if (vm.fotos.size < DenunciaViewModel.MAX_FOTOS) {
                    TextButton(onClick = vm::voltarParaCamera) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Adicionar mais fotos")
                    }
                }
            }

            // ---------- Localização
            vm.fotos.minByOrNull { it.precisaoMetros }?.let { ref ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Localização registrada", style = MaterialTheme.typography.titleSmall)
                            ref.endereco?.let { end ->
                                if (end.linha1.isNotBlank()) Text(end.linha1, style = MaterialTheme.typography.bodyMedium)
                                if (end.linha2.isNotBlank()) Text(end.linha2, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(Formatadores.coordenadas(ref.latitude, ref.longitude), style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Precisão do GPS: ${Formatadores.precisao(ref.precisaoMetros)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // ---------- Tipos de dano
            Secao(titulo = "Danos ambientais no local", subtitulo = "Selecione um ou mais") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    DanoAmbiental.entries.forEach { dano ->
                        val selecionado = dano in vm.danos
                        FilterChip(
                            selected = selecionado,
                            onClick = { vm.alternarDano(dano) },
                            label = { Text(dano.rotulo) },
                            leadingIcon = if (selecionado) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                            } else {
                                null
                            },
                        )
                    }
                }
                if (DanoAmbiental.OUTRO in vm.danos) {
                    OutlinedTextField(
                        value = vm.outroDano,
                        onValueChange = { vm.outroDano = it },
                        label = { Text("Qual outro dano?") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // ---------- Gravidade
            Secao(titulo = "Gravidade") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Gravidade.entries.forEachIndexed { i, g ->
                        SegmentedButton(
                            selected = vm.gravidade == g,
                            onClick = { vm.gravidade = g },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = Gravidade.entries.size),
                        ) {
                            Text(g.rotulo)
                        }
                    }
                }
            }

            // ---------- Descrição
            Secao(titulo = "Descrição (opcional)") {
                OutlinedTextField(
                    value = vm.descricao,
                    onValueChange = { vm.descricao = it },
                    placeholder = { Text("Ex.: árvores cortadas às margens do rio, fumaça no local…") },
                    minLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    fotoAberta?.let { foto ->
        VisualizadorFoto(
            arquivo = foto.arquivo,
            titulo = "Foto ${vm.fotos.indexOf(foto) + 1} de ${vm.fotos.size}",
            onFechar = { fotoAberta = null },
        )
    }
}
