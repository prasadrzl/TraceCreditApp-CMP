import com.android.build.gradle.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * The shared shape of every `:core:*` module: Android plus the three iOS targets, one JDK
 * toolchain, one SDK level, coverage on. Modules add only their dependencies and namespace.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
        fun version(alias: String) = libs.findVersion(alias).get().requiredVersion

        with(pluginManager) {
            apply("org.jetbrains.kotlin.multiplatform")
            apply("com.android.library")
            apply("org.jetbrains.kotlinx.kover")
        }

        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(version("jvmToolchain").toInt())
            androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
            // No framework per module: :composeApp exports one umbrella framework.
            iosX64()
            iosArm64()
            iosSimulatorArm64()
        }

        extensions.configure<LibraryExtension> {
            compileSdk = version("compileSdk").toInt()
            defaultConfig { minSdk = version("minSdk").toInt() }
            // Kermit logs via android.util.Log, which is a stub in plain unit tests.
            testOptions.unitTests.isReturnDefaultValues = true
        }
    }
}
