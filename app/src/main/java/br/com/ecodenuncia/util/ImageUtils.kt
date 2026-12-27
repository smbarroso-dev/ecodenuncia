package br.com.ecodenuncia.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ImageUtils {

    /**
     * Gira a foto para ficar "em pé" (em qualquer ângulo em que o celular foi segurado)
     * e reduz o tamanho: o maior lado fica com [maxLado] px. Assim cada PNG tem poucos MB.
     */
    fun prepararFoto(original: Bitmap, rotacaoGraus: Int, maxLado: Int): Bitmap {
        val escala = minOf(1f, maxLado.toFloat() / maxOf(original.width, original.height))
        val matriz = Matrix().apply {
            if (escala < 1f) postScale(escala, escala)
            if (rotacaoGraus != 0) postRotate(rotacaoGraus.toFloat())
        }
        val transformada = Bitmap.createBitmap(original, 0, 0, original.width, original.height, matriz, true)
        if (transformada !== original) original.recycle()

        if (transformada.isMutable && transformada.config == Bitmap.Config.ARGB_8888) return transformada
        val editavel = transformada.copy(Bitmap.Config.ARGB_8888, true)
        transformada.recycle()
        return editavel
    }

    /**
     * Escreve uma faixa na PARTE DE BAIXO da imagem (já em pé) com rua, bairro, cidade,
     * data, hora e coordenadas. Funciona igual para fotos em pé ou deitadas.
     */
    fun carimbar(imagem: Bitmap, linhas: List<String>): Bitmap {
        val canvas = Canvas(imagem)
        val base = minOf(imagem.width, imagem.height)
        val tamanho = base / 26f
        val margem = tamanho * 0.7f
        val alturaLinha = tamanho * 1.4f
        val alturaFaixa = margem * 2 + alturaLinha * linhas.size
        val topo = imagem.height - alturaFaixa

        canvas.drawRect(
            0f, topo, imagem.width.toFloat(), imagem.height.toFloat(),
            Paint().apply { color = Color.argb(165, 0, 0, 0) },
        )

        val larguraMax = imagem.width - margem * 2
        linhas.forEachIndexed { i, linha ->
            val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (i == 0) tamanho * 1.1f else tamanho
                typeface = Typeface.create(Typeface.DEFAULT, if (i == 0) Typeface.BOLD else Typeface.NORMAL)
                setShadowLayer(2f, 1f, 1f, Color.BLACK)
            }
            canvas.drawText(caber(linha, pincel, larguraMax), margem, topo + margem + tamanho + i * alturaLinha, pincel)
        }
        return imagem
    }

    /** Corta o texto com "…" se não couber na largura da foto. */
    private fun caber(texto: String, pincel: Paint, largura: Float): String {
        if (pincel.measureText(texto) <= largura) return texto
        val reticencias = "…"
        var fim = texto.length
        while (fim > 0 && pincel.measureText(texto, 0, fim) + pincel.measureText(reticencias) > largura) fim--
        return texto.substring(0, fim).trimEnd() + reticencias
    }

    fun salvarPng(imagem: Bitmap, destino: File): File {
        destino.parentFile?.mkdirs()
        FileOutputStream(destino).use { saida ->
            check(imagem.compress(Bitmap.CompressFormat.PNG, 100, saida)) { "Não foi possível gravar o PNG." }
        }
        return destino
    }

    /** Carrega uma versão reduzida da imagem (miniaturas e tela cheia, sem estourar memória). */
    fun carregarMiniatura(arquivo: File, ladoAlvo: Int): Bitmap? {
        if (!arquivo.exists()) return null
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(arquivo.absolutePath, limites)
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return null

        var amostra = 1
        while (limites.outWidth / (amostra * 2) >= ladoAlvo && limites.outHeight / (amostra * 2) >= ladoAlvo) {
            amostra *= 2
        }
        return BitmapFactory.decodeFile(arquivo.absolutePath, BitmapFactory.Options().apply { inSampleSize = amostra })
    }

    /** Miniatura em JPEG (para o painel ADM carregar rápido). */
    fun miniaturaJpeg(arquivo: File, maxLado: Int): ByteArray? {
        val bitmap = carregarMiniatura(arquivo, maxLado) ?: return null
        val escala = minOf(1f, maxLado.toFloat() / maxOf(bitmap.width, bitmap.height))
        val reduzida = if (escala < 1f) {
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * escala).toInt(), (bitmap.height * escala).toInt(), true)
        } else {
            bitmap
        }
        val saida = ByteArrayOutputStream()
        reduzida.compress(Bitmap.CompressFormat.JPEG, 75, saida)
        if (reduzida !== bitmap) reduzida.recycle()
        bitmap.recycle()
        return saida.toByteArray()
    }
}
