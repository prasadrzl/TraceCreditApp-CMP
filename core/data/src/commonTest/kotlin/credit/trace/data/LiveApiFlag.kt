package credit.trace.data

/**
 * Whether the live-API contract checks should run.
 *
 * They need a Nest API and a seeded database on localhost, which no CI box has, so they are opt-in
 * rather than permanently `@Ignore`d — an ignored test is one nobody ever runs again. Set
 * `TRACECREDIT_LIVE_API=1` and they execute; leave it unset and they return before touching the
 * network, which is what keeps them from hanging the Gradle sandbox.
 */
expect fun liveApiEnabled(): Boolean
