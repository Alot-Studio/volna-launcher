import groovy.json.JsonSlurper
import java.io.File
import java.net.URI
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val launcherConfig = rootProject.file("launcher.json")
val expectedOnScreen = layout.buildDirectory.file("launcher-expected.txt").get().asFile

// Pinned official sherpa-onnx Android AAR (Apache-2.0) for on-device GigaAM-v3/v4 INT8 speech transcription.
val sherpaAarFile: File = layout.projectDirectory.file("libs/sherpa-onnx-2.0.4.aar").asFile
val sherpaAarUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4/sherpa-onnx-2.0.4.aar"
val sherpaAarSha256 = "1a0408dd0b315e20c2f7a340476c56e5581e923f44e0dc38e9f7750640905efc"

fun sha256Hex(target: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    target.inputStream().buffered().use { ins ->
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = ins.read(buf)
            if (n <= 0) break
            md.update(buf, 0, n)
        }
    }
    return md.digest().joinToString("") { "%02x".format(it) }
}

if (!sherpaAarFile.exists() || sha256Hex(sherpaAarFile) != sherpaAarSha256) {
    sherpaAarFile.parentFile.mkdirs()
    val tmp = File(sherpaAarFile.parentFile, "sherpa-onnx-2.0.4.aar.part")
    URI.create(sherpaAarUrl).toURL().openConnection().apply {
        setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; Google-Agent)")
        connectTimeout = 30_000
        readTimeout = 60_000
    }.getInputStream().use { input ->
        tmp.outputStream().buffered().use { output -> input.copyTo(output) }
    }
    check(sha256Hex(tmp) == sherpaAarSha256) { "SHA-256 mismatch downloading sherpa-onnx-2.0.4.aar" }
    tmp.copyTo(sherpaAarFile, overwrite = true)
    tmp.delete()
}

// The launcher's name on the phone. A broken launcher.json falls back here and is reported by LauncherConfigFileTest.
val launcherName: String = runCatching {
    (JsonSlurper().parse(launcherConfig) as Map<*, *>)["name"] as String
}.getOrDefault("Launcher")

android {
    namespace = "studio.alot.volna.launcher"
    compileSdk = 37

    signingConfigs {
        getByName("debug") {
            val pinnedKeystore = file("wave-debug.keystore")
            if (pinnedKeystore.exists()) {
                storeFile = pinnedKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        create("release") {
            val releaseStorePath = System.getenv("VOLNA_KEYSTORE_PATH")
            if (!releaseStorePath.isNullOrBlank() && File(releaseStorePath).exists()) {
                storeFile = File(releaseStorePath)
                storePassword = System.getenv("VOLNA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("VOLNA_KEY_ALIAS")
                keyPassword = System.getenv("VOLNA_KEY_PASSWORD")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            isCrunchPngs = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val relSigning = signingConfigs.getByName("release")
            if (relSigning.storeFile != null) {
                signingConfig = relSigning
            }
        }
    }

    defaultConfig {
        applicationId = "studio.alot.volna.launcher"
        minSdk = 26
        targetSdk = 36
        versionCode = 135
        versionName = "1.0.2"
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        resValues = true
    }

    testOptions {
        // launcher.json is checked from the repo root by LauncherConfigFileTest.
        unitTests.all {
            it.systemProperty("launcher.config", launcherConfig.absolutePath)
            it.systemProperty("launcher.expected", expectedOnScreen.absolutePath)
            it.outputs.file(expectedOnScreen)
            it.inputs.file(launcherConfig)
            it.testLogging {
                events("failed")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
            }
        }
    }
}

// Packages launcher.json from the repo root, the one place people and agents edit it.
abstract class PackageLauncherConfig : DefaultTask() {
    @get:InputFile abstract val config: RegularFileProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction fun copy() {
        config.get().asFile.copyTo(outputDir.get().file("launcher.json").asFile, overwrite = true)
    }
}

val packageLauncherConfig = tasks.register<PackageLauncherConfig>("packageLauncherConfig") {
    config.set(launcherConfig)
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(packageLauncherConfig, PackageLauncherConfig::outputDir)
    }
}

dependencies {
    implementation(files(sherpaAarFile))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.commons.compress)
    implementation(libs.androidx.window)

    testImplementation(libs.junit)
}
