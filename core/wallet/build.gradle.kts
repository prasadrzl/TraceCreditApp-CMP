/**
 * The only module with real platform code on both sides.
 *
 * There is no multiplatform WalletConnect SDK. `WalletConnector` is an `expect` interface;
 * androidMain implements it over Reown AppKit (Kotlin), and iosMain implements it as a thin
 * shim over a Swift `WalletBridge` that `iosApp` supplies at construction time.
 *
 * Keep this module's public surface as small as it is today — every type added here is a type
 * that must cross the Kotlin/Swift boundary.
 */
plugins {
    id("tracecredit.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.chain)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.multiplatform.settings)
            implementation(libs.kermit)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.reown.bom))
            implementation(libs.reown.core)
            implementation(libs.reown.appkit)
            implementation(libs.multiplatform.settings.noarg)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}


android {
    namespace = "credit.trace.wallet"
}
