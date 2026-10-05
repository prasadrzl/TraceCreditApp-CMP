import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
}

kotlin {
    jvmToolchain(libs.versions.jvmToolchain.get().toInt())

    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    // One umbrella framework for iOS. Every :core module whose types appear in the
    // framework's public API must be export()-ed here, or Kotlin/Native errors on
    // exported classes with non-exported supertypes.
    listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "TraceCreditKit"
            isStatic = true
            export(projects.core.design)
            export(projects.core.domain)
            export(projects.core.data)
            export(projects.core.chain)
            export(projects.core.wallet)
        }
    }

    sourceSets {
        all { languageSettings.optIn("kotlin.time.ExperimentalTime") }
        commonMain.dependencies {
            api(projects.core.design)
            api(projects.core.domain)
            api(projects.core.data)
            api(projects.core.chain)
            api(projects.core.wallet)

            implementation(compose.components.resources)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.navigation.compose)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kermit)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(compose.preview)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

/**
 * Build-time configuration, read from local.properties so nothing environment-specific is compiled
 * into a source file. Every key is optional; the defaults are the local-development setup.
 */
val localProperties: Map<String, String> = providers.fileContents(
    rootProject.layout.projectDirectory.file("local.properties"),
).asText.map { text ->
    text.lineSequence()
        .filter { it.contains("=") && !it.trimStart().startsWith("#") }
        .associate { it.substringBefore("=").trim() to it.substringAfter("=").trim() }
}.getOrElse(emptyMap())

fun buildConfigValue(key: String, default: String): String =
    providers.environmentVariable(key).orNull ?: localProperties[key] ?: default

/**
 * Release signing, read from `keystore.properties` beside `local.properties`.
 *
 * Both that file and the keystore itself are gitignored: an upload key in version control is a key
 * anyone who clones the repo can publish with. Absent, the release build stays unsigned and Gradle
 * says why rather than failing with a null — `assembleDebug` is unaffected either way.
 *
 *     storeFile=upload-keystore.jks
 *     storePassword=…
 *     keyAlias=upload
 *     keyPassword=…
 */
val keystoreProperties: Map<String, String> = providers.fileContents(
    rootProject.layout.projectDirectory.file("keystore.properties"),
).asText.map { text ->
    text.lineSequence()
        .filter { it.contains("=") && !it.trimStart().startsWith("#") }
        .associate { it.substringBefore("=").trim() to it.substringAfter("=").trim() }
}.getOrElse(emptyMap())

val hasUploadKey: Boolean = keystoreProperties["storeFile"]
    ?.let { rootProject.layout.projectDirectory.file(it).asFile.exists() } == true

android {
    namespace = "credit.trace"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        // 10.0.2.2 is the emulator's route to the host machine running the Nest API.
        buildConfigField(
            "String",
            "WALLETCONNECT_PROJECT_ID",
            "\"${buildConfigValue("WALLETCONNECT_PROJECT_ID", "")}\"",
        )
        buildConfigField("String", "API_HOST", "\"${buildConfigValue("API_HOST", "10.0.2.2")}\"")
        buildConfigField("int", "API_PORT", buildConfigValue("API_PORT", "3001"))
        buildConfigField("String", "CHAIN", "\"${buildConfigValue("CHAIN", "OPTIMISM_SEPOLIA")}\"")
        // SAMPLE runs the whole app off the bundled fixtures — no API, no Docker. Useful for
        // demos, screenshots and reviewing a UI change, which previously meant editing a source
        // file and remembering to put it back.
        buildConfigField("String", "DATA_SOURCE", "\"${buildConfigValue("DATA_SOURCE", "API")}\"")
        // No default here: a release build must never carry a wallet nobody connected. Debug
        // overrides it below so a fresh clone still gets past onboarding.
        buildConfigField("String", "DEV_WALLET", "\"${buildConfigValue("DEV_WALLET", "")}\"")
        applicationId = "credit.trace"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        // Play rejects a versionCode it has seen before, so this is read from the build rather
        // than edited in source for each upload: `VERSION_CODE=4 ./gradlew bundleRelease`.
        versionCode = buildConfigValue("VERSION_CODE", "1").toInt()
        versionName = buildConfigValue("VERSION_NAME", "0.1.0")
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    signingConfigs {
        if (hasUploadKey) {
            create("upload") {
                storeFile = rootProject.layout.projectDirectory.file(keystoreProperties.getValue("storeFile")).asFile
                storePassword = keystoreProperties["storePassword"]
                keyAlias = keystoreProperties["keyAlias"]
                keyPassword = keystoreProperties["keyPassword"]
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (hasUploadKey) {
                signingConfigs.getByName("upload")
            } else {
                logger.lifecycle("No keystore.properties — the release build will be unsigned.")
                null
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            applicationIdSuffix = ".debug"
            // Wallet-scoped screens need an address, and connecting one needs a Reown project id
            // that no fresh clone has. Without this the app stops on onboarding step 2 and no
            // data screen is reachable at all — which is how it shipped between Sep 28 and now.
            buildConfigField(
                "String",
                "DEV_WALLET",
                "\"${buildConfigValue("DEV_WALLET", "0x0de0b61e8815791ce462b8182a10e83d569fc13c")}\"",
            )
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

ktlint {
    filter { exclude { it.file.absolutePath.contains("/build/") } }
}

tasks.withType<org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask>().configureEach {
    exclude { it.file.absolutePath.contains("/build/") }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "credit.trace.resources"
    generateResClass = always
}
