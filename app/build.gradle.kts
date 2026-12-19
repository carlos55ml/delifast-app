import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization) // @Serializable para JSON y rutas de navegación
    alias(libs.plugins.ksp)                  // genera el código de Hilt al compilar
    alias(libs.plugins.hilt)
}

// Configuración local que NO se sube a git (ver secrets.properties.example).
val secretos = Properties().apply {
    val fichero = rootProject.file("secrets.properties")
    if (fichero.exists()) fichero.inputStream().use { load(it) }
}
fun secreto(clave: String, porDefecto: String = "") = secretos.getProperty(clave, porDefecto)

android {
    namespace = "dev.carlosmoran.delifast"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.carlosmoran.delifast"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // URL de la API: la desplegada en Railway. Para el backend local, http://10.0.2.2:8080 en secrets.properties.
        buildConfigField("String", "API_URL", "\"${secreto("API_URL", "https://api.delifast.es")}\"")
        // true = datos simulados en el móvil, sin backend (como NEXT_PUBLIC_API_MOCK en la web).
        buildConfigField("boolean", "API_MOCK", secreto("API_MOCK", "true"))
        // true = sesión simulada, sin Supabase (como NEXT_PUBLIC_AUTH_MOCK en la web).
        buildConfigField("boolean", "AUTH_MOCK", secreto("AUTH_MOCK", "true"))
        buildConfigField("String", "SUPABASE_URL", "\"${secreto("SUPABASE_URL")}\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"${secreto("SUPABASE_PUBLISHABLE_KEY")}\"")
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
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
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.viewmodel.compose)

    // Red
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)

    // Supabase Auth
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.ktor.client.okhttp)

    // Imágenes
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
