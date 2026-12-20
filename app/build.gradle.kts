import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

fun signingProp(propKey: String, envKey: String): String =
    keystoreProps.getProperty(propKey)?.trim().orEmpty()
        .ifBlank { System.getenv(envKey)?.trim().orEmpty() }

val releaseStorePath = signingProp("storeFile", "VIVIAN_KEYSTORE_PATH")
val releaseStorePassword = signingProp("storePassword", "VIVIAN_KEYSTORE_PASSWORD")
val releaseKeyAlias = signingProp("keyAlias", "VIVIAN_KEY_ALIAS")
val releaseKeyPassword = signingProp("keyPassword", "VIVIAN_KEY_PASSWORD")
val hasReleaseSigning = releaseStorePath.isNotBlank() &&
    releaseStorePassword.isNotBlank() &&
    releaseKeyAlias.isNotBlank() &&
    releaseKeyPassword.isNotBlank()

val runSyntheticUi = providers.gradleProperty("vivianSyntheticUi").orNull == "true"
val runPreview = providers.gradleProperty("vivianPreview").orNull == "true"
require(!runSyntheticUi || !runPreview) {
    "Synthetic QA and Vivian preview are separate packages; choose one."
}

android {
    if (runSyntheticUi) {
        sourceSets.getByName("debug").apply {
            kotlin.directories.add("src/syntheticUi/java")
            manifest.srcFile("src/syntheticUi/AndroidManifest.xml")
        }
    } else if (runPreview) {
        sourceSets.getByName("debug").apply {
            kotlin.directories.add("src/companionPreview/java")
            assets.directories.add("src/companionPreview/assets")
            manifest.srcFile("src/companionPreview/AndroidManifest.xml")
        }
    }
    namespace = "com.celestiasora.vivian"
    compileSdk = 37

    defaultConfig {
        applicationId = if (runPreview) "com.celestiasora.vivian.preview" else "com.celestiasora.vivian"
        minSdk = 26
        targetSdk = 37
        versionCode = 4
        versionName = "1.2.0-alpha.1"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStorePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            if (runSyntheticUi) applicationIdSuffix = ".syntheticqa"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

androidComponents {
    beforeVariants(selector().withBuildType("release")) { variant ->
        if (runPreview) variant.enable = false
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("io.github.valentinerutto:orbmotion:1.0.1")

    val cameraxVersion = "1.4.1"
    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
