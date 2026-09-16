plugins {
    id("tracecredit.kmp.library")
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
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
    buildFeatures { compose = true }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "credit.trace.design.resources"
    generateResClass = always
}
