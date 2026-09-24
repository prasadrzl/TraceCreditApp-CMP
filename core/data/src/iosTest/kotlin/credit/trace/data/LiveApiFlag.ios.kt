package credit.trace.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.getenv

@OptIn(ExperimentalForeignApi::class)
actual fun liveApiEnabled(): Boolean = getenv("TRACECREDIT_LIVE_API")?.toKString() == "1"
