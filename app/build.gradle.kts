import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Backend Spring Boot (repositorio cmqdocs-backend). 10.0.2.2 es el "localhost" del PC visto desde el
// emulador. Se puede cambiar sin tocar este archivo, en local.properties (no se sube a Git):
//   cmq.apiUrl=http://192.168.1.20:8080/api/   (teléfono físico: IP del PC en la misma Wi-Fi)
//   cmq.usarApiFalsa=true                       (sin servidor: datos ficticios en memoria y en Room)
val localProps = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
val apiUrl: String = localProps.getProperty("cmq.apiUrl", "http://10.0.2.2:8080/api/")
val usarApiFalsa: Boolean = localProps.getProperty("cmq.usarApiFalsa", "false").toBoolean()

/**
 * Android solo permite HTTPS. Genera res/xml/network_security_config.xml permitiendo HTTP únicamente
 * hacia el emulador (10.0.2.2), localhost y el servidor de cmq.apiUrl si este usa http://.
 * Así el APK debug y el release funcionan con el backend local sin abrir HTTP a cualquier sitio.
 */
abstract class GenerarConfigRed : DefaultTask() {
    @get:Input
    abstract val dominios: ListProperty<String>

    @get:OutputDirectory
    abstract val salida: DirectoryProperty

    @TaskAction
    fun generar() {
        val entradas = dominios.get().joinToString("\n") {
            "        <domain includeSubdomains=\"false\">$it</domain>"
        }
        val archivo = salida.get().file("xml/network_security_config.xml").asFile
        archivo.parentFile.mkdirs()
        archivo.writeText(
            """
            |<?xml version="1.0" encoding="utf-8"?>
            |<!-- Generado por la tarea GenerarConfigRed (app/build.gradle.kts). No editar a mano. -->
            |<network-security-config>
            |    <base-config cleartextTrafficPermitted="false" />
            |    <domain-config cleartextTrafficPermitted="true">
            |$entradas
            |    </domain-config>
            |</network-security-config>
            |""".trimMargin()
        )
    }
}

val dominiosHttp: List<String> = buildList {
    add("10.0.2.2")
    add("localhost")
    val uri = URI(apiUrl)
    if (uri.scheme == "http" && uri.host != null) add(uri.host)
}.distinct()

androidComponents {
    onVariants { variant ->
        val nombre = variant.name.replaceFirstChar { it.uppercase() }
        val tarea = tasks.register<GenerarConfigRed>("generarConfigRed$nombre") {
            dominios.set(dominiosHttp)
        }
        variant.sources.res?.addGeneratedSourceDirectory(tarea, GenerarConfigRed::salida)
    }
}

android {
    namespace = "cl.duoc.cmqdocs"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.cmqdocs"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
        // Pruebas de interfaz (app/src/androidTest): se ejecutan en el emulador.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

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
            // R8 quita el codigo y los recursos que no se usan y ofusca el resto (APK mas liviano).
            // Las clases que lee Gson se conservan en proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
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
    // Orientación de las fotos de la cámara (reemplaza a android.media.ExifInterface, obsoleto)
    implementation(libs.androidx.exifinterface)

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
    // WorkManager: revisa los avisos dos veces al día aunque la app esté cerrada.
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.mockito.kotlin)

    // Pruebas de interfaz con Compose (connectedDebugAndroidTest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    // Espresso 3.7: la version que trae Compose falla en Android recientes (InputManager.getInstance).
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.ui.test.manifest)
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
