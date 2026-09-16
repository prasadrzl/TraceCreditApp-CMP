rootProject.name = "TraceCreditMobile"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // Lets Gradle download the compile toolchain declared in gradle/libs.versions.toml
    // instead of requiring that exact JDK to be installed locally.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        // Reown's transitive deps (kethereum, Scarlet) are published only on JitPack.
        maven("https://jitpack.io") {
            mavenContent {
                includeGroupAndSubgroups("com.github.komputing")
                includeGroupAndSubgroups("com.walletconnect")
                includeGroupAndSubgroups("com.github.multiformats")
                includeGroupAndSubgroups("com.github.alexzhirkevich")
            }
        }
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":composeApp")
include(":core:domain")
include(":core:design")
include(":core:data")
include(":core:chain")
include(":core:wallet")
