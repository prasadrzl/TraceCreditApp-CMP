package credit.trace.data

actual fun liveApiEnabled(): Boolean =
    System.getenv("TRACECREDIT_LIVE_API") == "1" || System.getProperty("tracecredit.liveApi") == "1"
