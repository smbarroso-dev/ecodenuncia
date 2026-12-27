import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// ---------------------------------------------------------------------------
// Configurações do projeto (endereço da central de dados, chave do app e
// responsável pelos dados) ficam no arquivo local.properties, que NÃO deve
// ser enviado para o Git.
// Veja o modelo em local.properties.example.
// ---------------------------------------------------------------------------
val localProps = Properties().apply {
    val arquivo = rootProject.file("local.properties")
    // Lido como UTF-8 para aceitar acentos (ex.: nome da escola)
    if (arquivo.exists()) arquivo.reader(Charsets.UTF_8).use { load(it) }
}

fun prop(nome: String, padrao: String = ""): String =
    localProps.getProperty(nome)?.trim() ?: padrao

fun texto(valor: String): String =
    "\"" + valor.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "br.com.ecodenuncia"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.ecodenuncia"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"

        // Central de dados (Google Apps Script ligado ao e-mail padrão)
        buildConfigField("String", "CENTRAL_URL", texto(prop("CENTRAL_URL")))
        buildConfigField("String", "CENTRAL_CHAVE", texto(prop("CENTRAL_CHAVE")))

        // Responsável pelos dados (aparece no aviso de privacidade - LGPD)
        buildConfigField("String", "CONTROLADOR_NOME", texto(prop("CONTROLADOR_NOME")))
        buildConfigField("String", "CONTATO_PRIVACIDADE", texto(prop("CONTATO_PRIVACIDADE")))
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            // Arquivos de licença duplicados de algumas bibliotecas
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/LICENSE.md",
                "/META-INF/NOTICE.md",
                "/META-INF/LICENSE.txt",
                "/META-INF/NOTICE.txt",
                "/META-INF/DEPENDENCIES"
            )
        }
    }
}

dependencies {
    // Base Android + Compose
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)

    // Banco de dados local (usuários e denúncias)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Câmera
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // Geolocalização (GPS) e mapa OpenStreetMap (gratuito, sem chave)
    implementation(libs.play.services.location)
    implementation(libs.osmdroid.android)

    // Envio para a central em segundo plano (funciona mesmo sem internet na hora)
    implementation(libs.androidx.work.runtime.ktx)
}
