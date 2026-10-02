package credit.trace.domain.model

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import kotlin.time.Instant

// Something that happened, with the facts a screen needs to describe it.

enum class ActivityKind { REPAID, BORROWED, DEPOSITED, WITHDRAWN, LIQUIDATED, ATTESTATION, PENALTY }

/** Something that happened, with the facts a screen needs to describe it. */
data class ActivityItem(
    val kind: ActivityKind,
    val occurredAt: Instant,
    val amount: Usdc? = null,
    val scoreDelta: Int? = null,
    val counterparty: Address? = null,
    /** What the event was about — a loan id, an attestation source. Data, not copy. */
    val reference: String? = null,
    val tier: Tier? = null,
)
