package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * The tier ladder as the API spells it, and the contract every `*Dto.kt` beside it follows.
 *
 * Matched against the running Nest API rather than inferred from the web client. Two unit systems
 * are in play and must not be confused: chain-backed endpoints send raw 6-decimal strings
 * ("34035000000"), while the DB-backed /portfolio and /score/:wallet/profile send decimal units
 * ("100000.00"). Fields are commented wherever that is not obvious.
 *
 * The rest is split one file per endpoint group, mirroring the mappers that read them —
 * `PoolDto.kt` to `PoolMappers.kt`, and so on.
 */

@Serializable
enum class TierDto { None, Bronze, Silver, Gold, Platinum, Diamond }
