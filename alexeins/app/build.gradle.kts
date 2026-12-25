import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// La firma identifica a la app: sin ella no se puede actualizar en los celulares donde ya esta.
val firma = Properties().apply {
    val archivo = rootProject.file("firma/firma.properties")
    if (archivo.exists()) archivo.inputStream().use(::load)
}

android {
    namespace = "com.alexeins.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.alexeins.app"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    signingConfigs {
        create("propia") {
            storeFile = rootProject.file("firma/alexeins.p12")
            storeType = "PKCS12"
            storePassword = firma.getProperty("clave")
            keyAlias = "alexeins"
            keyPassword = firma.getProperty("clave")
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.getByName("propia") }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // La revision extra de la version final descargaria mas librerias.
    lint { checkReleaseBuilds = false }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
}
