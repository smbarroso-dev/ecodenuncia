package br.com.ecodenuncia.adm.relatorio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import br.com.ecodenuncia.adm.DenunciaCentral
import br.com.ecodenuncia.data.model.DanoAmbiental
import br.com.ecodenuncia.data.model.Gravidade
import br.com.ecodenuncia.data.model.StatusAnalise
import br.com.ecodenuncia.util.Formatadores
import java.io.File
import java.io.FileOutputStream

/**
 * Relatório em PDF (A4) para os órgãos competentes, gerado no próprio celular:
 *  1. capa com filtros e resumo (totais, gravidade, tipos de dano, bairros);
 *  2. tabela com todas as denúncias;
 *  3. ficha de cada denúncia, com a primeira foto (opcional).
 */
class RelatorioPdf(
    private val destino: File,
    private val geradoPor: String,
    private val filtro: FiltroRelatorio,
) {
    private val doc = PdfDocument()
    private var pagina: PdfDocument.Page? = null
    private lateinit var canvas: Canvas
    private var y = MARGEM
    private var numeroPagina = 0

    private val verde = Color.rgb(0x1F, 0x4D, 0x2C)
    private val verdeClaro = Color.rgb(0xEE, 0xF5, 0xEC)
    private val vermelho = Color.rgb(0xD3, 0x2F, 0x2F)
    private val cinza = Color.rgb(0x55, 0x5F, 0x58)

    private fun pincel(tamanho: Float, negrito: Boolean = false, cor: Int = Color.BLACK) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = tamanho
        color = cor
        typeface = Typeface.create(Typeface.SANS_SERIF, if (negrito) Typeface.BOLD else Typeface.NORMAL)
    }

    fun gerar(denuncias: List<DenunciaCentral>, fotos: Map<String, Bitmap>) {
        novaPagina()
        capa(denuncias)
        tabela(denuncias)
        if (denuncias.isNotEmpty()) {
            novaPagina()
            titulo("Fichas das denúncias")
            denuncias.forEach { ficha(it, if (filtro.incluirFotos) fotos[it.uid] else null) }
        }
        fecharPagina()
        destino.parentFile?.mkdirs()
        FileOutputStream(destino).use { doc.writeTo(it) }
        doc.close()
    }

    // ------------------------------------------------------------------ seções

    private fun capa(denuncias: List<DenunciaCentral>) {
        texto("Relatório de Denúncias Ambientais", pincel(20f, true, verde))
        texto(
            "EcoDenúncia · gerado em ${Formatadores.dataHoraCurta(System.currentTimeMillis())} por $geradoPor",
            pincel(9f, cor = cinza),
        )
        texto(filtro.descricao, pincel(9f, cor = cinza))
        y += 10f

        caixaResumo(
            listOf(
                "Denúncias" to denuncias.size.toString(),
                "Gravidade alta" to denuncias.count { it.gravidade == Gravidade.ALTA }.toString(),
                "Bairros" to denuncias.map { it.bairro.ifBlank { "?" } }.distinct().size.toString(),
                "Fotos" to denuncias.sumOf { it.qtdFotos }.toString(),
            ),
        )

        subtitulo("Denúncias por tipo de dano")
        barras(DanoAmbiental.entries.map { dano -> dano.rotulo to denuncias.count { dano in it.danos } }.filter { it.second > 0 })

        subtitulo("Denúncias por gravidade")
        barras(Gravidade.entries.reversed().map { g -> g.rotulo to denuncias.count { it.gravidade == g } })

        subtitulo("Bairros com mais denúncias")
        barras(
            denuncias.groupingBy { it.bairro.ifBlank { "(sem bairro identificado)" } }.eachCount()
                .entries.sortedByDescending { it.value }.take(8).map { it.key to it.value },
        )

        subtitulo("Situação (status)")
        barras(StatusAnalise.TODOS.map { s -> s to denuncias.count { it.status == s } })

        if (filtro.incluirDadosPessoais) {
            y += 6f
            texto(
                "ATENÇÃO: este relatório contém dados pessoais dos denunciantes, protegidos pela LGPD " +
                    "(Lei nº 13.709/2018). Use-os somente para apurar as denúncias e não os repasse a terceiros.",
                pincel(9f, true, vermelho),
            )
        }
    }

    private fun tabela(denuncias: List<DenunciaCentral>) {
        subtitulo("Lista de denúncias")
        if (denuncias.isEmpty()) {
            texto("Nenhuma denúncia encontrada com os filtros escolhidos.", pincel(10f, cor = cinza))
            return
        }
        val colunas = listOf("Nº" to 32f, "Data" to 70f, "Local" to 140f, "Danos" to 150f, "Gravidade" to 55f, "Status" to 68f)
        val cab = pincel(8.5f, true, Color.WHITE)
        val cel = pincel(8.5f)

        fun cabecalho() {
            garantirEspaco(20f)
            val p = Paint().apply { color = verde }
            canvas.drawRect(MARGEM, y, MARGEM + LARGURA, y + 16f, p)
            var x = MARGEM
            colunas.forEach { (t, w) -> canvas.drawText(t, x + 3f, y + 11.5f, cab); x += w }
            y += 16f
        }
        cabecalho()
        denuncias.forEachIndexed { i, d ->
            val valores = listOf(
                d.numero.toString(),
                Formatadores.dataHoraCurta(d.dataHora),
                d.local,
                d.danosTexto,
                d.gravidade?.rotulo.orEmpty(),
                d.status,
            )
            val layouts = valores.mapIndexed { c, v -> layout(v, cel, colunas[c].second - 6f) }
            val altura = layouts.maxOf { it.height } + 6f
            if (y + altura > LIMITE_INFERIOR) {
                novaPagina()
                cabecalho()
            }
            if (i % 2 == 1) canvas.drawRect(MARGEM, y, MARGEM + LARGURA, y + altura, Paint().apply { color = verdeClaro })
            var x = MARGEM
            layouts.forEachIndexed { c, l ->
                desenhar(l, x + 3f, y + 3f)
                x += colunas[c].second
            }
            y += altura
        }
        y += 8f
    }

    private fun ficha(d: DenunciaCentral, foto: Bitmap?) {
        val larguraFoto = if (foto != null) 150f else 0f
        val larguraTexto = LARGURA - if (foto != null) larguraFoto + 12f else 0f
        val linhas = buildList<String> {
            add("Data/hora: ${Formatadores.dataHora(d.dataHora)}   ·   Status: ${d.status}")
            add("Endereço aproximado: ${d.enderecoCompleto.ifBlank { "não identificado" }}")
            add("Coordenadas: ${Formatadores.coordenadas(d.latitude, d.longitude)}")
            add("Mapa: ${Formatadores.linkMapa(d.latitude, d.longitude)}")
            add("Danos: ${d.danosTexto}")
            add("Gravidade: ${d.gravidade?.rotulo.orEmpty()}   ·   Fotos: ${d.qtdFotos}")
            if (d.descricao.isNotBlank()) add("Descrição: ${d.descricao.take(600)}")
            if (filtro.incluirDadosPessoais) {
                add(
                    "Denunciante: ${d.nome}" +
                        (if (d.telefone.isNotBlank()) " · Tel.: ${d.telefone}" else "") +
                        (if (d.email.isNotBlank()) " · ${d.email}" else ""),
                )
            }
            if (d.pastaUrl.isNotBlank()) add("Fotos originais: ${d.pastaUrl}")
        }
        val tituloLayout = layout("Denúncia nº ${d.numero} — ${d.local}", pincel(11f, true, verde), larguraTexto)
        val corpo = layout(linhas.joinToString("\n"), pincel(8.5f), larguraTexto)
        val alturaFoto = foto?.let { larguraFoto * it.height / it.width.toFloat() }?.coerceAtMost(150f) ?: 0f
        val altura = maxOf(tituloLayout.height + 4f + corpo.height, alturaFoto) + 14f

        garantirEspaco(altura)
        val topo = y
        var xTexto = MARGEM
        if (foto != null) {
            val proporcao = minOf(larguraFoto / foto.width, alturaFoto / foto.height)
            val w = foto.width * proporcao
            val h = foto.height * proporcao
            canvas.drawBitmap(foto, null, RectF(MARGEM, topo, MARGEM + w, topo + h), Paint(Paint.FILTER_BITMAP_FLAG))
            xTexto = MARGEM + larguraFoto + 12f
        }
        desenhar(tituloLayout, xTexto, topo)
        desenhar(corpo, xTexto, topo + tituloLayout.height + 4f)
        y = topo + altura - 6f
        canvas.drawLine(MARGEM, y, MARGEM + LARGURA, y, Paint().apply { color = Color.LTGRAY; strokeWidth = 0.6f })
        y += 8f
    }

    // ------------------------------------------------------------------ componentes

    private fun titulo(t: String) {
        texto(t, pincel(15f, true, verde))
        y += 4f
    }

    private fun subtitulo(t: String) {
        garantirEspaco(40f)
        y += 8f
        texto(t, pincel(11.5f, true, verde))
        y += 2f
    }

    private fun caixaResumo(itens: List<Pair<String, String>>) {
        val largura = (LARGURA - (itens.size - 1) * 8f) / itens.size
        val altura = 52f
        garantirEspaco(altura)
        itens.forEachIndexed { i, (rotulo, valor) ->
            val x = MARGEM + i * (largura + 8f)
            canvas.drawRoundRect(RectF(x, y, x + largura, y + altura), 6f, 6f, Paint().apply { color = verdeClaro })
            canvas.drawText(valor, x + 10f, y + 28f, pincel(20f, true, verde))
            canvas.drawText(rotulo, x + 10f, y + 44f, pincel(8.5f, cor = cinza))
        }
        y += altura + 4f
    }

    private fun barras(dados: List<Pair<String, Int>>) {
        if (dados.isEmpty()) {
            texto("Sem dados.", pincel(9f, cor = cinza))
            return
        }
        val maximo = dados.maxOf { it.second }.coerceAtLeast(1)
        val rotulo = pincel(8.5f)
        val larguraRotulo = 150f
        val larguraBarra = LARGURA - larguraRotulo - 40f
        dados.forEach { (nome, valor) ->
            garantirEspaco(15f)
            canvas.drawText(cortar(nome, rotulo, larguraRotulo - 6f), MARGEM, y + 10f, rotulo)
            val w = larguraBarra * valor / maximo
            canvas.drawRect(MARGEM + larguraRotulo, y + 2f, MARGEM + larguraRotulo + w, y + 12f, Paint().apply { color = vermelho })
            canvas.drawText(valor.toString(), MARGEM + larguraRotulo + w + 4f, y + 10.5f, pincel(8.5f, true))
            y += 15f
        }
    }

    private fun texto(t: String, p: TextPaint) {
        val l = layout(t, p, LARGURA)
        garantirEspaco(l.height.toFloat())
        desenhar(l, MARGEM, y)
        y += l.height + 2f
    }

    private fun layout(t: String, p: TextPaint, largura: Float): StaticLayout =
        StaticLayout.Builder.obtain(t, 0, t.length, p, largura.toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.05f)
            .build()

    private fun desenhar(l: StaticLayout, x: Float, yTopo: Float) {
        canvas.save()
        canvas.translate(x, yTopo)
        l.draw(canvas)
        canvas.restore()
    }

    private fun cortar(t: String, p: Paint, largura: Float): String {
        if (p.measureText(t) <= largura) return t
        var fim = t.length
        while (fim > 0 && p.measureText(t, 0, fim) + p.measureText("…") > largura) fim--
        return t.substring(0, fim) + "…"
    }

    // ------------------------------------------------------------------ páginas

    private fun garantirEspaco(altura: Float) {
        if (y + altura > LIMITE_INFERIOR) novaPagina()
    }

    private fun novaPagina() {
        fecharPagina()
        numeroPagina++
        val p = doc.startPage(PdfDocument.PageInfo.Builder(LARGURA_A4, ALTURA_A4, numeroPagina).create())
        pagina = p
        canvas = p.canvas
        y = MARGEM
    }

    private fun fecharPagina() {
        val p = pagina ?: return
        val rodape = pincel(7.5f, cor = cinza)
        val texto = "EcoDenúncia · Relatório de denúncias ambientais · página $numeroPagina" +
            if (filtro.incluirDadosPessoais) " · CONTÉM DADOS PESSOAIS (LGPD) – USO RESTRITO" else ""
        canvas.drawText(texto, MARGEM, ALTURA_A4 - 22f, rodape)
        doc.finishPage(p)
        pagina = null
    }

    private companion object {
        const val LARGURA_A4 = 595
        const val ALTURA_A4 = 842
        const val MARGEM = 40f
        const val LARGURA = LARGURA_A4 - 2 * MARGEM
        const val LIMITE_INFERIOR = ALTURA_A4 - 50f
    }
}
