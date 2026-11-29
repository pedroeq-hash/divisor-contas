import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Chave de assinatura fica fora do repositorio (o repo e publico). Sem o arquivo, o release sai sem assinatura.
// Mesmo padrao do tv-facil.
val chave = file("C:/dev/chaves/divisor.properties").takeIf { it.exists() }
    ?.let { f -> Properties().apply { f.inputStream().use { load(it) } } }

android {
    signingConfigs {
        if (chave != null) {
            create("release") {
                storeFile = file(chave.getProperty("storeFile"))
                storePassword = chave.getProperty("storePassword")
                keyAlias = chave.getProperty("keyAlias")
                keyPassword = chave.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Sem R8 por enquanto: o APK ja e pequeno e assim nada some por reflexao.
            isMinifyEnabled = false
            if (chave != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    namespace = "br.divisorcontas"
    compileSdk = 37

    defaultConfig {
        // applicationId nao muda nunca depois do primeiro release (senao vira outro app)
        applicationId = "br.divisorcontas"
        minSdk = 26
        targetSdk = 36
        // Subir os dois a cada release, senao o Obtainium/Android nao atualiza
        versionCode = 2
        versionName = "0.1.1"
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.0")
}
