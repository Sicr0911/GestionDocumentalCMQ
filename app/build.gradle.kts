import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "cl.duoc.cmqdocs"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.cmqdocs"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"

        // Backend Spring Boot (repositorio cmqdocs-backend). 10.0.2.2 es el "localhost" del PC visto
        // desde el emulador. Se puede cambiar sin tocar este archivo, en local.properties:
        //   cmq.apiUrl=http://192.168.1.20:8080/api/   (teléfono físico: IP del PC en la misma Wi-Fi)
        //   cmq.usarApiFalsa=true                       (vuelve a los datos ficticios en memoria)
        val localProps = Properties().apply {
            val archivo = rootProject.file("local.properties")
            if (archivo.exists()) archivo.inputStream().use { load(it) }
        }
        val apiUrl = localProps.getProperty("cmq.apiUrl", "http://10.0.2.2:8080/api/")
        val usarApiFalsa = localProps.getProperty("cmq.usarApiFalsa", "false").toBoolean()
        buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
        buildConfigField("boolean", "USE_FAKE_API", "$usarApiFalsa")
        // API pública real (HTTPS, sin clave) usada por la pantalla "Feriados y plazos".
        buildConfigField("String", "FERIADOS_BASE_URL", "\"https://date.nager.at/api/v3/\"")
    }

    // Firma release: las credenciales se leen de keystore.properties (local, fuera de Git).
    // El keystore .jks está fuera del repositorio. Si el archivo no existe (por ejemplo en otro
    // equipo), la release se genera sin firmar y se puede firmar con Build > Generate Signed APK.
    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
    }

    signingConfigs {
        if (keystorePropsFile.exists()) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (keystorePropsFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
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
    implementation(libs.androidx.material.icons.core)
    debugImplementation(libs.androidx.ui.tooling)

    // Navegación con rutas tipadas
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    // Red (network/)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)

    // Base local (dao/ y database/)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.mockito.kotlin)
}

// Al ejecutar las pruebas, la terminal lista cada una (PASSED / FAILED / SKIPPED) y un resumen final.
tasks.withType<Test>().configureEach {
    testLogging {
        events("passed", "failed", "skipped")
    }
    afterSuite(KotlinClosure2<TestDescriptor, TestResult, Unit>({ suite, resultado ->
        if (suite.parent == null) {
            println(
                "\nTOTAL: ${resultado.testCount} pruebas | OK: ${resultado.successfulTestCount} | " +
                    "FALLAS: ${resultado.failedTestCount} | OMITIDAS: ${resultado.skippedTestCount}"
            )
        }
    }))
}
