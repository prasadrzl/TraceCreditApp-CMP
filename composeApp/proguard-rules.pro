# R8 rules for the release build.
#
# Deliberately short. kotlinx.serialization, Ktor and Compose each ship consumer rules that AGP
# merges automatically — `build/outputs/mapping/release/configuration.txt` shows what was applied —
# so re-declaring them here would be cargo cult that rots the moment a library changes its own.
# What follows is only what this app needs on top of that.

# ── Readable crash reports ────────────────────────────────────────────────────
# Without these a Play Console stack trace is a list of obfuscated frames with no line numbers,
# which is the difference between diagnosing a crash and guessing at it. Upload mapping.txt with
# each release so the traces are deobfuscated automatically.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Coroutine and suspend-function frames survive into those traces too.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions

# ── Enums read back from build config ─────────────────────────────────────────
# `ChainEnv.valueOf(BuildConfig.CHAIN)` and `DataSource.valueOf(BuildConfig.DATA_SOURCE)` look a
# constant up by its name, so the names have to survive. AGP's defaults cover this today; stating
# it means a future rule change cannot quietly break startup.
-keepclassmembers enum credit.trace.chain.ChainEnv { *; }
-keepclassmembers enum credit.trace.di.DataSource { *; }
