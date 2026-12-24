import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Chave de assinatura própria, fora do repositório em ~/.config/kiri-assinatura.
// Sem ela, o release cai na chave debug (só para testes locais).
val chaveRelease: Properties? = File(System.getProperty("user.home"), ".config/kiri-assinatura/assinatura.properties")
    .takeIf { it.exists() }?.let { f -> Properties().apply { f.inputStream().use(::load) } }

android {
    namespace = "com.isaacconst.kiri"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "com.isaacconst.kiri"
        minSdk = 28
        targetSdk = 36
        versionCode = 15
        versionName = "0.14.0"
        // Endereço da API de releases. Só um build de teste troca (-PapiAtualizacao=...), para um servidor local.
        buildConfigField("String", "API_ATUALIZACAO", "\"${providers.gradleProperty("apiAtualizacao").getOrElse("https://api.github.com")}\"")
    }
    if (chaveRelease != null) signingConfigs.create("release") {
        storeFile = file(chaveRelease.getProperty("storeFile"))
        storePassword = chaveRelease.getProperty("storePassword")
        keyAlias = chaveRelease.getProperty("keyAlias")
        keyPassword = chaveRelease.getProperty("keyPassword")
    }
    buildTypes {
        // A versão de teste instala ao lado da final (outro pacote), com dados limpos.
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (chaveRelease != null) "release" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    // Os testes esperam textos e números em português, seja qual for o idioma de quem roda.
    testOptions { unitTests.all { it.systemProperty("user.language", "pt"); it.systemProperty("user.country", "BR") } }
    packaging { resources { excludes += setOf("META-INF/CONTRIBUTORS.md", "META-INF/LICENSE.md", "META-INF/NOTICE.md") } }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("com.materialkolor:material-kolor:5.0.1") // esquema Material You a partir da cor da capa
    // YouTube Music: biblioteca, busca, letras e extração do áudio
    implementation("com.github.MetrolistGroup.innertubex:innertubex:v0.14.0")
    implementation("io.ktor:ktor-client-okhttp:3.6.2")
    implementation("io.ktor:ktor-client-content-negotiation:3.6.2")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.6.2")
    // Romaji: separa palavras e lê kanji (dicionário IPADIC, ~13 MB)
    implementation("com.atilika.kuromoji:kuromoji-ipadic:0.9.0")
    // Reprodução em segundo plano, notificação e controles da tela de bloqueio
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    // Capas vindas da internet
    // Código QR para compartilhar playlists (só gera, não lê)
    implementation("com.google.zxing:core:3.5.3")
    implementation("io.coil-kt.coil3:coil-compose:3.7.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.7.0")
    testImplementation("junit:junit:4.13.2")
}
