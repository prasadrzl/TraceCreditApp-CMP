plugins {
    `kotlin-dsl`
}

group = "credit.trace.buildlogic"

kotlin { jvmToolchain(17) }

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.kover.gradlePlugin)
    compileOnly(libs.ktlint.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "tracecredit.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
    }
}
