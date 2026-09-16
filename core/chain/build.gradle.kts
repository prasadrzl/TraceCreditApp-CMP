plugins {
    id("tracecredit.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.bignum)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.kermit)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        // Keccak-256 is needed ONLY to prove the selector table hasn't drifted.
        // It never runs in the shipped app — selectors are compile-time constants.
        getByName("androidUnitTest").dependencies {
            implementation(kotlin("test"))
            implementation(libs.bouncycastle)
        }
    }
}


android {
    namespace = "credit.trace.chain"
}
