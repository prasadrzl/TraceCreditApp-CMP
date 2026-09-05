import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvmToolchain(libs.versions.jvmToolchain.get().toInt())

    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    // No framework here — library modules reach iOS through :composeApp's umbrella framework
    // (TraceCreditKit). One framework per module produces redundant link tasks and extra
    // export() bookkeeping for no benefit.
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // The tier ladder is a protocol rule that happens to have colours, so the enum lives
            // in :core:domain and this module only maps it. Domain is pure Kotlin — no Compose,
            // no Ktor — so the dependency stays one-directional.
            api(projects.core.domain)
            api(compose.runtime)
            api(compose.foundation)
            api(compose.ui)
            // Material 3 is used for BEHAVIOUR only — ripple, sheets, text-field plumbing.
            // Colour and type come from TcColors / TcTypography, never from MaterialTheme.
            api(compose.material3)
            api(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
        }
        androidMain.dependencies {
            implementation(compose.preview)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

android {
    namespace = "credit.trace.design"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig { minSdk = libs.versions.minSdk.get().toInt() }
    buildFeatures { compose = true }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "credit.trace.design.resources"
    generateResClass = always
}
