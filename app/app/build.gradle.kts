import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
fun config(name: String): String? = System.getenv(name)?.takeIf { it.isNotBlank() }
    ?: localProperties.getProperty(name)?.takeIf { it.isNotBlank() }

// These values are public client configuration. Signing keys and OAuth client secrets never belong in the APK.
val apiBase = config("JDSG_API_BASE_URL").orEmpty().trim().trimEnd('/')
if (apiBase.isNotEmpty()) {
    val uri = URI(apiBase)
    require(uri.scheme == "https" && uri.host != null && uri.userInfo == null && uri.rawPath.orEmpty().isEmpty()
        && uri.rawQuery == null && uri.rawFragment == null) { "JDSG_API_BASE_URL must be an HTTPS origin." }
}
val webClient = config("WEB_CLIENT_ID").orEmpty().trim()
require(webClient.isEmpty() || Regex("[A-Za-z0-9_-]+\\.apps\\.googleusercontent\\.com").matches(webClient)) {
    "WEB_CLIENT_ID must be a Google OAuth web client ID, not a secret."
}

android {
    namespace = "edu.jdsgcollege.bokakhat"
    compileSdk = 34
    defaultConfig {
        applicationId = "in.edu.jdsgcollege.bokakhat"
        minSdk = 26
        targetSdk = 34
        buildConfigField("String", "API_BASE_URL", "\"$apiBase\"")
        buildConfigField("String", "WEB_CLIENT_ID", "\"$webClient\"")
        versionCode = 11
        versionName = "3.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    val signingValues = listOf("KEYSTORE_PATH", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD").associateWith(::config)
    val hasSigning = signingValues.values.all { it != null }
    signingConfigs {
        if (hasSigning) create("release") {
            storeFile = rootProject.file(requireNotNull(signingValues["KEYSTORE_PATH"]))
            storePassword = signingValues["KEYSTORE_PASSWORD"]
            keyAlias = signingValues["KEY_ALIAS"]
            keyPassword = signingValues["KEY_PASSWORD"]
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.0.1")
    implementation("org.jsoup:jsoup:1.24.1")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.coil.compose)
    implementation("androidx.compose.material:material-icons-extended")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation(libs.androidx.ui.tooling)
}
