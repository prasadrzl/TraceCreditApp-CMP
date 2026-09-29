package credit.trace.feature.tx

import credit.trace.chain.TxHash
import credit.trace.chain.Usdc
import credit.trace.wallet.WalletError
import kotlin.time.Instant

/**
 * What a transaction sheet is showing, as values rather than as copy.
 *
 * Separated from the rendering in `TxSheets.kt` because this is the contract the rest of the app
 * speaks: `StickyActions`, `PortfolioScreen` and `TxViewModel` all construct these states, and
 * none of them should have to load a file of Compose layout to see the shape they are filling in.
 */
sealed interface TxSheetState {
    /** The four transactions a user can sign. Values, not copy — the sheet formats them. */
    sealed interface Confirm : TxSheetState {
        val amount: Usdc
    }

    data class BorrowConfirm(
        override val amount: Usdc,
        val interest: Usdc,
        val aprBps: Int,
        val deadline: Instant?,
        val creditBefore: Usdc,
    ) : Confirm {
        val total: Usdc get() = amount + interest
        val creditAfter: Usdc get() = creditBefore - amount
    }

    data class DepositConfirm(
        override val amount: Usdc,
        val shares: String,
        val netApyBps: Int,
        val sharePrice: Double,
        val poolSharePercent: Double,
        val lpBefore: Usdc,
    ) : Confirm {
        val annualYield: Usdc get() = Usdc(amount.raw * netApyBps / 10_000)
        val lpAfter: Usdc get() = lpBefore + amount
    }

    data class RepayConfirm(
        override val amount: Usdc,
        val loanId: String,
        val scoreDelta: Int,
        val principal: Usdc,
        val interest: Usdc,
        val onTime: Boolean,
        val scoreBefore: Int,
    ) : Confirm

    data class WithdrawConfirm(
        override val amount: Usdc,
        val shares: String,
        val poolShareAfterPercent: Double = 0.0,
        val availableLiquidity: Usdc? = null,
    ) : Confirm

    /**
     * Not dismissable — the user is away in their wallet and may return to a killed process.
     * Carries the request so the outcome can describe the transaction that ran.
     */
    data class Pending(val request: Confirm, val step: PendingStep, val txHash: TxHash? = null) : TxSheetState
    data class Success(val request: Confirm, val txHash: TxHash) : TxSheetState
    data class Failed(val cause: TxFailure, val request: Confirm? = null) : TxSheetState
}

sealed interface TxFailure {
    data object NoWallet : TxFailure
    data class Wallet(val error: WalletError) : TxFailure
    data class Other(val message: String?) : TxFailure
}

enum class PendingStep { SIGNING, SUBMITTED, CONFIRMING }
