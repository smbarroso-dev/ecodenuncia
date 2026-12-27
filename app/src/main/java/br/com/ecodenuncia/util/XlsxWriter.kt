package br.com.ecodenuncia.util

import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Tipos de célula aceitos pela planilha. */
sealed interface Celula {
    data class Texto(val valor: String) : Celula
    data class Numero(val valor: Double, val seisCasasDecimais: Boolean = false) : Celula
    data class DataHora(val epochMillis: Long) : Celula
    data class Link(val url: String, val texto: String) : Celula
    data object Vazia : Celula
}

/**
 * Gerador mínimo de planilhas Excel (.xlsx), sem bibliotecas externas.
 *
 * Um arquivo .xlsx é um ZIP com alguns XMLs dentro. Gerar "na mão" evita o
 * Apache POI, que é pesado e problemático no Android. A planilha sai com:
 *  - cabeçalho em negrito e verde, congelado no topo;
 *  - FILTROS automáticos ativados em todas as colunas;
 *  - datas reais do Excel (permitem ordenar/filtrar por data);
 *  - links clicáveis.
 */
object XlsxWriter {

    private const val ESTILO_CABECALHO = 1
    private const val ESTILO_LINK = 2
    private const val ESTILO_DECIMAL6 = 3
    private const val ESTILO_DATAHORA = 4

    fun escrever(
        destino: File,
        nomeAba: String,
        cabecalho: List<String>,
        linhas: List<List<Celula>>,
    ) {
        require(cabecalho.isNotEmpty()) { "A planilha precisa de pelo menos uma coluna." }
        val aba = nomeAbaValido(nomeAba)
        val totalColunas = maxOf(cabecalho.size, linhas.maxOfOrNull { it.size } ?: 0)
        val ultimaColuna = nomeColuna(totalColunas - 1)
        val ultimaLinha = linhas.size + 1
        val intervalo = "A1:$ultimaColuna$ultimaLinha"

        destino.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(destino)).use { zip ->
            fun gravar(caminho: String, conteudo: String) {
                zip.putNextEntry(ZipEntry(caminho))
                zip.write(conteudo.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            gravar("[Content_Types].xml", CONTENT_TYPES)
            gravar("_rels/.rels", RELS_RAIZ)
            gravar("xl/workbook.xml", workbook(aba, ultimaColuna, ultimaLinha))
            gravar("xl/_rels/workbook.xml.rels", RELS_WORKBOOK)
            gravar("xl/styles.xml", ESTILOS)
            gravar("xl/worksheets/sheet1.xml", planilha(cabecalho, linhas, totalColunas, intervalo))
        }
    }

    // ------------------------------------------------------------------ planilha

    private fun planilha(cabecalho: List<String>, linhas: List<List<Celula>>, totalColunas: Int, intervalo: String): String {
        val sb = StringBuilder()
        sb.append(XML_DECL)
        sb.append("""<worksheet xmlns="$NS_MAIN" xmlns:r="$NS_REL">""")
        sb.append("""<dimension ref="$intervalo"/>""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.append("""<sheetFormatPr defaultRowHeight="15"/>""")

        sb.append("<cols>")
        larguras(cabecalho, linhas, totalColunas).forEachIndexed { i, largura ->
            sb.append("""<col min="${i + 1}" max="${i + 1}" width="$largura" customWidth="1"/>""")
        }
        sb.append("</cols>")

        sb.append("<sheetData>")
        sb.append("""<row r="1">""")
        cabecalho.forEachIndexed { c, titulo ->
            celula(sb, "${nomeColuna(c)}1", Celula.Texto(titulo), ESTILO_CABECALHO)
        }
        sb.append("</row>")
        linhas.forEachIndexed { l, linha ->
            val numeroLinha = l + 2
            sb.append("""<row r="$numeroLinha">""")
            linha.forEachIndexed { c, valor -> celula(sb, "${nomeColuna(c)}$numeroLinha", valor) }
            sb.append("</row>")
        }
        sb.append("</sheetData>")

        sb.append("""<autoFilter ref="$intervalo"/>""")
        sb.append("""<pageMargins left="0.7" right="0.7" top="0.75" bottom="0.75" header="0.3" footer="0.3"/>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun celula(sb: StringBuilder, ref: String, valor: Celula, estiloTexto: Int = 0) {
        when (valor) {
            is Celula.Texto -> {
                sb.append("""<c r="$ref" t="inlineStr"""")
                if (estiloTexto != 0) sb.append(""" s="$estiloTexto"""")
                sb.append("""><is><t xml:space="preserve">""").append(esc(valor.valor)).append("</t></is></c>")
            }
            is Celula.Numero -> {
                if (valor.valor.isNaN() || valor.valor.isInfinite()) return
                val estilo = if (valor.seisCasasDecimais) """ s="$ESTILO_DECIMAL6"""" else ""
                sb.append("""<c r="$ref"$estilo><v>${BigDecimal.valueOf(valor.valor).toPlainString()}</v></c>""")
            }
            is Celula.DataHora -> {
                sb.append("""<c r="$ref" s="$ESTILO_DATAHORA"><v>${serialExcel(valor.epochMillis)}</v></c>""")
            }
            is Celula.Link -> {
                val url = esc(valor.url.replace("\"", "\"\""))
                val texto = esc(valor.texto.replace("\"", "\"\""))
                sb.append("""<c r="$ref" s="$ESTILO_LINK" t="str"><f>HYPERLINK(&quot;$url&quot;,&quot;$texto&quot;)</f>""")
                sb.append("<v>").append(esc(valor.texto)).append("</v></c>")
            }
            Celula.Vazia -> Unit
        }
    }

    private fun larguras(cabecalho: List<String>, linhas: List<List<Celula>>, totalColunas: Int): List<Int> =
        (0 until totalColunas).map { c ->
            val textos = buildList<Int> {
                cabecalho.getOrNull(c)?.let { add(it.length + 4) } // + espaço do botão de filtro
                linhas.forEach { linha ->
                    add(
                        when (val v = linha.getOrNull(c)) {
                            is Celula.Texto -> v.valor.lines().maxOfOrNull { it.length } ?: 0
                            is Celula.Numero -> 12
                            is Celula.DataHora -> 19
                            is Celula.Link -> v.texto.length
                            else -> 0
                        }
                    )
                }
            }
            ((textos.maxOrNull() ?: 10) + 2).coerceIn(10, 60)
        }

    // ------------------------------------------------------------------ utilidades

    /** 0 -> A, 25 -> Z, 26 -> AA ... */
    fun nomeColuna(indice: Int): String {
        var n = indice + 1
        val sb = StringBuilder()
        while (n > 0) {
            val resto = (n - 1) % 26
            sb.insert(0, ('A' + resto))
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    /** Data no formato numérico do Excel (dias desde 30/12/1899), no fuso do aparelho. */
    private fun serialExcel(epochMillis: Long): String {
        // Trunca para segundos inteiros e soma 1 ms: assim Excel e LibreOffice exibem o mesmo segundo.
        val segundos = Math.floorDiv(epochMillis, 1000L) * 1000L
        val local = segundos + TimeZone.getDefault().getOffset(epochMillis) + 1
        return BigDecimal.valueOf(local)
            .divide(BigDecimal.valueOf(86_400_000L), 10, java.math.RoundingMode.HALF_UP)
            .add(BigDecimal.valueOf(25_569L))
            .toPlainString()
    }

    private fun nomeAbaValido(nome: String): String =
        nome.replace(Regex("""[\[\]:*?/\\']"""), " ").trim().ifEmpty { "Planilha1" }.take(31)

    private fun esc(texto: String): String {
        val sb = StringBuilder(texto.length + 16)
        for (ch in texto) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch == '\t' || ch == '\n' || ch == '\r' -> sb.append(ch)
                ch < ' ' -> Unit // caracteres de controle são inválidos em XML
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun workbook(aba: String, ultimaColuna: String, ultimaLinha: Int): String =
        XML_DECL +
            """<workbook xmlns="$NS_MAIN" xmlns:r="$NS_REL">""" +
            """<sheets><sheet name="${esc(aba)}" sheetId="1" r:id="rId1"/></sheets>""" +
            """<definedNames><definedName name="_xlnm._FilterDatabase" localSheetId="0" hidden="1">""" +
            esc("'$aba'!\$A\$1:\$$ultimaColuna\$$ultimaLinha") +
            """</definedName></definedNames>""" +
            """</workbook>"""

    private const val XML_DECL = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
    private const val NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    private const val CONTENT_TYPES = XML_DECL +
        """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
        """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
        """<Default Extension="xml" ContentType="application/xml"/>""" +
        """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
        """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
        """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
        """</Types>"""

    private const val RELS_RAIZ = XML_DECL +
        """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
        """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
        """</Relationships>"""

    private const val RELS_WORKBOOK = XML_DECL +
        """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
        """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>""" +
        """<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""" +
        """</Relationships>"""

    // Estilos: 0 normal | 1 cabeçalho | 2 link | 3 número 6 casas | 4 data/hora
    private const val ESTILOS = XML_DECL +
        """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
        """<numFmts count="2"><numFmt numFmtId="164" formatCode="0.000000"/><numFmt numFmtId="165" formatCode="dd/mm/yyyy hh:mm:ss"/></numFmts>""" +
        """<fonts count="3">""" +
        """<font><sz val="11"/><name val="Calibri"/><family val="2"/></font>""" +
        """<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/><family val="2"/></font>""" +
        """<font><u/><sz val="11"/><color rgb="FF0563C1"/><name val="Calibri"/><family val="2"/></font>""" +
        """</fonts>""" +
        """<fills count="3">""" +
        """<fill><patternFill patternType="none"/></fill>""" +
        """<fill><patternFill patternType="gray125"/></fill>""" +
        """<fill><patternFill patternType="solid"><fgColor rgb="FF2E7D32"/><bgColor indexed="64"/></patternFill></fill>""" +
        """</fills>""" +
        """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
        """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
        """<cellXfs count="5">""" +
        """<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
        """<xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>""" +
        """<xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>""" +
        """<xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""" +
        """<xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""" +
        """</cellXfs>""" +
        """<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>""" +
        """</styleSheet>"""
}
