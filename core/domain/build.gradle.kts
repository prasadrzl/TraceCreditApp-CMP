/**
 * The innermost layer: models and repository *interfaces*, no framework.
 *
 * No Compose, no Ktor, no Koin — nothing here knows how data arrives or how it is drawn. That is
 * what lets `:core:data` depend inward on these interfaces rather than the UI depending outward
 * on Ktor DTOs, and it is why the whole layer is testable with no engine, no simulator and no
 * dispatcher.
 */
plugins {
    id("tracecredit.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.chain)              // Usdc / Address are domain value types
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

android { namespace = "credit.trace.domain" }
