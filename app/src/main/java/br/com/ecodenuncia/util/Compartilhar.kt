package br.com.ecodenuncia.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/** Atalhos para abrir outros apps (compartilhar arquivo, ligar, WhatsApp, e-mail, mapa, navegador). */
object Compartilhar {

    fun arquivo(context: Context, arquivo: File, mime: String, assunto: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.arquivos", arquivo)
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, assunto)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        abrir(context, Intent.createChooser(envio, "Enviar ou salvar o relatório"))
    }

    fun ligar(context: Context, telefone: String) =
        abrir(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Formatadores.somenteDigitos(telefone)}")))

    fun whatsapp(context: Context, telefone: String) {
        var numero = Formatadores.somenteDigitos(telefone)
        if (numero.length in 10..11) numero = "55$numero" // celular brasileiro sem o código do país
        abrir(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$numero")))
    }

    fun email(context: Context, para: String, assunto: String) =
        abrir(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$para")).putExtra(Intent.EXTRA_SUBJECT, assunto))

    fun mapa(context: Context, latitude: Double, longitude: Double, rotulo: String) =
        abrir(context, Intent(Intent.ACTION_VIEW, Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(rotulo)})")))

    fun link(context: Context, url: String) = abrir(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun abrir(context: Context, intent: Intent) {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "Nenhum app encontrado para esta ação.", Toast.LENGTH_SHORT).show()
        }
    }
}
