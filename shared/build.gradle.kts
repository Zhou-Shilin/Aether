import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties
import groovy.json.JsonOutput

val aetherVersionName = providers.gradleProperty("aether.versionName")
    .orElse("2.1.7")
    .get()

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.all {
            freeCompilerArgs += "-Xoverride-konan-properties=minVersion.ios=17.0"
        }
        binaries.framework {
            baseName = "AetherShared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.okio)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.websockets)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.coil.compose)
            implementation(libs.coil.svg)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

android {
    namespace = "com.zhousl.aether.shared"
    compileSdk = 36

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        minSdk = 26
        buildConfigField("String", "APP_VERSION_NAME", JsonOutput.toJson(aetherVersionName))
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.zhousl.aether.shared.resources"
    generateResClass = always
}

tasks.register("generateIosPostHogConfig") {
    val output = layout.buildDirectory.file("generated/posthog/PostHogConfig.json")
    outputs.file(output)
    outputs.upToDateWhen { false }
    doLast {
        val local = Properties()
        rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(local::load)
        val config = mapOf(
            "apiKey" to (System.getenv("POSTHOG_API_KEY") ?: local.getProperty("posthog.apiKey", "")).trim(),
            "host" to (System.getenv("POSTHOG_HOST") ?: local.getProperty("posthog.host", ""))
                .trim().ifBlank { "https://us.i.posthog.com" },
        )
        output.get().asFile.apply {
            parentFile.mkdirs()
            writeText(JsonOutput.toJson(config))
        }
    }
}
