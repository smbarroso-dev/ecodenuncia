package br.com.ecodenuncia

import android.app.Application
import android.content.Context
import br.com.ecodenuncia.adm.AdminRepository
import br.com.ecodenuncia.central.CentralApi
import br.com.ecodenuncia.data.DenunciaRepository
import br.com.ecodenuncia.data.PerfilRepository
import br.com.ecodenuncia.data.local.AppDatabase
import org.osmdroid.config.Configuration
import java.io.File

/**
 * Classe Application: cria uma única vez os objetos compartilhados do app
 * (banco de dados, central de dados e repositórios) e configura o mapa OpenStreetMap.
 */
class EcoDenunciaApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        configurarMapa()
    }

    /**
     * Configuração do osmdroid (OpenStreetMap):
     * - "User-Agent" com o nome do app, exigido pela política de uso dos servidores do OSM;
     * - cache do mapa na pasta interna do app (sem permissão de armazenamento).
     */
    private fun configurarMapa() {
        Configuration.getInstance().apply {
            load(this@EcoDenunciaApp, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
            userAgentValue = BuildConfig.APPLICATION_ID
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(cacheDir, "osmdroid/tiles")
        }
    }
}

/** "Injeção de dependências" manual e simples. */
class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.get(context)
    val centralApi = CentralApi(BuildConfig.CENTRAL_URL, BuildConfig.CENTRAL_CHAVE)
    val perfilRepository = PerfilRepository(context.applicationContext)
    val denunciaRepository = DenunciaRepository(context.applicationContext, database.denunciaDao())
    val adminRepository = AdminRepository(context.applicationContext, centralApi)
}
