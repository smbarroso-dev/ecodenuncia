package br.com.ecodenuncia.ui.adm

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.ecodenuncia.adm.DenunciaCentral
import br.com.ecodenuncia.adm.FotoCentral
import br.com.ecodenuncia.adm.PainelDados
import br.com.ecodenuncia.data.model.StatusAnalise
import br.com.ecodenuncia.ui.componentes.MiniaturaRemota
import br.com.ecodenuncia.ui.componentes.VisualizadorFoto
import br.com.ecodenuncia.util.Compartilhar
import br.com.ecodenuncia.util.Formatadores
import java.io.File

/** Tela cheia com todos os dados de uma denúncia (fotos, local, classificação, denunciante e status). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetalheDenuncia(d: DenunciaCentral, dados: PainelDados, vm: AdmViewModel, onFechar: () -> Unit) {
    val context = LocalContext.current
    val fotos = dados.fotosDe(d.uid)
    var fotoAberta by remember { mutableStateOf<FotoCentral?>(null) }

    BackHandler(onBack = onFechar)

    Surface(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Denúncia nº ${d.numero}") },
                    navigationIcon = {
                        IconButton(onClick = onFechar) {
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
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // ---------- fotos
                if (fotos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(fotos, key = { it.arquivoId }) { foto ->
                            MiniaturaRemota(
                                arquivoId = foto.miniaturaId.ifBlank { foto.arquivoId },
                                carregar = { vm.foto(it) },
                                modifier = Modifier
                                    .size(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClickLabel = "Ampliar foto") { fotoAberta = foto },
                            )
                        }
                    }
                    Text(
                        "Toque em uma foto para ver em tamanho real.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // ---------- status
                CartaoSecao("Situação") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusAnalise.TODOS.forEach { status ->
                            FilterChip(
                                selected = d.status == status,
                                onClick = { if (d.status != status) vm.atualizarStatus(d.uid, status) },
                                label = { Text(status) },
                            )
                        }
                    }
                }

                // ---------- local
                CartaoSecao("Local") {
                    Linha("Endereço aproximado", d.enderecoCompleto.ifBlank { "não identificado" })
                    Linha("Coordenadas", Formatadores.coordenadas(d.latitude, d.longitude))
                    Linha("Data/hora", Formatadores.dataHora(d.dataHora))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { Compartilhar.mapa(context, d.latitude, d.longitude, "Denúncia ${d.numero}") },
                            label = { Text("Abrir no mapa") },
                            leadingIcon = { Icon(Icons.Filled.Map, contentDescription = null) },
                        )
                        if (d.pastaUrl.isNotBlank()) {
                            AssistChip(
                                onClick = { Compartilhar.link(context, d.pastaUrl) },
                                label = { Text("Pasta no Drive") },
                                leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null) },
                            )
                        }
                    }
                }

                // ---------- classificação
                CartaoSecao("Classificação") {
                    Linha("Danos", d.danosTexto)
                    Linha("Gravidade", d.gravidade?.rotulo ?: "-")
                    Linha("Descrição", d.descricao.ifBlank { "(sem descrição)" })
                }

                // ---------- denunciante (dados pessoais)
                CartaoSecao("Denunciante") {
                    Text(
                        "Dados pessoais protegidos pela LGPD: use somente para apurar esta denúncia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Linha("Nome", d.nome)
                    Linha("Mora em", listOf(d.bairroDenunciante, d.cidadeDenunciante).filter { it.isNotBlank() }.joinToString(", "))
                    if (d.telefone.isNotBlank()) Linha("Telefone", d.telefone)
                    if (d.email.isNotBlank()) Linha("E-mail", d.email)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (d.telefone.isNotBlank()) {
                            AssistChip(
                                onClick = { Compartilhar.ligar(context, d.telefone) },
                                label = { Text("Ligar") },
                                leadingIcon = { Icon(Icons.Filled.Call, contentDescription = null) },
                            )
                            AssistChip(
                                onClick = { Compartilhar.whatsapp(context, d.telefone) },
                                label = { Text("WhatsApp") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null) },
                            )
                        }
                        if (d.email.isNotBlank()) {
                            AssistChip(
                                onClick = { Compartilhar.email(context, d.email, "Sua denúncia nº ${d.numero} – EcoDenúncia") },
                                label = { Text("E-mail") },
                                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                            )
                        }
                    }
                }
            }
        }
    }

    fotoAberta?.let { foto ->
        val arquivo by produceState<File?>(initialValue = null, foto.arquivoId) { value = vm.foto(foto.arquivoId) }
        VisualizadorFoto(
            arquivo = arquivo,
            titulo = "Foto ${foto.indice} de ${fotos.size}",
            onFechar = { fotoAberta = null },
        )
    }
}

@Composable
private fun Linha(rotulo: String, valor: String) {
    Column {
        Text(rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
