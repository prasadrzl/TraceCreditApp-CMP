plugins {
    alias(libs.plugins.android.application)   apply false
    alias(libs.plugins.android.library)       apply false
    alias(libs.plugins.kotlin.multiplatform)  apply false
    alias(libs.plugins.kotlin.serialization)  apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler)      apply false
    // Applied here so :koverHtmlReport aggregates every module; each module applies it too.
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint) apply false
}

// One report across the whole app: every module that applies Kover feeds this.
dependencies {
    kover(projects.composeApp)
    kover(projects.core.domain)
    kover(projects.core.data)
    kover(projects.core.chain)
    kover(projects.core.wallet)
    kover(projects.core.design)
}

kover {
    reports {
        filters {
            excludes {
                // Generated and framework glue, not logic. The compose-resources accessors are
                // one generated line per string, so counting them buries the code that has logic.
                classes("*.BuildConfig", "*ComposableSingletons*", "*_Factory", "*.di.*")
                annotatedBy("androidx.compose.runtime.Composable")
            }
        }

        // A floor, not a target. It exists so coverage cannot quietly rot; raise it when a batch
        // of tests lands rather than leaving headroom for the next change to spend.
        //
        // The absolute number reads low because ~2,300 lines of generated compose-resource
        // accessors sit in the denominator and no class filter reaches them — `credit.trace
        // .resources.*` matches nothing, unlike the same glob against hand-written packages. Judge
        // movement, not the figure.
        verify {
            rule {
                minBound(31)
            }
        }
    }
}
