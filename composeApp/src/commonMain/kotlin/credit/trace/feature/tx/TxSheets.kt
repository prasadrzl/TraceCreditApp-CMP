package credit.trace.feature.tx

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import credit.trace.chain.TxHash
import credit.trace.chain.Usdc
import credit.trace.design.*
import credit.trace.feature.bpsPercent
import credit.trace.feature.longDate
import credit.trace.feature.money
import credit.trace.feature.sharePrice
import credit.trace.feature.signedPoints
import credit.trace.feature.whole
import credit.trace.wallet.WalletError
import kotlin.time.Instant

/**
 * The seven states of one bottom-sheet component, replacing the web app's modal dialogs.
 *
 * Ports `tx-modal-store.ts` directly: four confirms, pending, success, failed. A sealed interface
 * suits this better in Kotlin than the TypeScript union did — the `when` is exhaustive, so a new
 * transaction type cannot be added without handling its sheet.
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

@Composable
fun TxSheet(
    state: TxSheetState,
    modifier: Modifier = Modifier,
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    val dismissable = state !is TxSheetState.Pending

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = Tc.dimens.radiusSheet, topEnd = Tc.dimens.radiusSheet))
            .background(Tc.colors.card)
            .padding(horizontal = Tc.dimens.gutter)
            .padding(top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // The grab handle is the affordance; dropping it is how the pending state signals
        // "you cannot swipe this away" without needing a disabled close button.
        if (dismissable) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(50)).background(Tc.colors.line))
            }
        }

        when (state) {
            is TxSheetState.BorrowConfirm -> {
                Header("Confirm borrow")
                Text(state.amount.usdc(), style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow("APR", state.aprBps.bpsPercent())
                TcKeyValueRow("Term", "30 days")
                TcKeyValueRow("Interest", state.interest.money())
                TcKeyValueRow("Total due", state.total.money())
                TcKeyValueRow("Deadline", state.deadline?.longDate() ?: "\u2014")
                TcInsetPanel(background = Tc.colors.brandSubtle) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("AVAILABLE CREDIT", style = Tc.type.microLabel, color = Tc.colors.brand)
                        Text(
                            "${state.creditBefore.whole()} → ${state.creditAfter.money()}",
                            style = Tc.type.numericBody,
                            color = Tc.colors.brand,
                        )
                    }
                }
                Confirm(TcTone.BRAND, onConfirm, onDismiss)
            }

            is TxSheetState.DepositConfirm -> {
                Header("Confirm deposit")
                Text(state.amount.usdc(), style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow("LP shares received", state.shares)
                TcKeyValueRow("Share price", state.sharePrice.sharePrice())
                TcKeyValueRow("New pool share", "${state.poolSharePercent}%")
                TcKeyValueRow("Est. annual yield", state.annualYield.money(), valueColor = Tc.colors.success)
                TcInsetPanel(background = Tc.colors.successSubtle) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("LP POSITION", style = Tc.type.microLabel, color = Tc.colors.success)
                        Text(
                            "${state.lpBefore.whole()} → ${state.lpAfter.money()}",
                            style = Tc.type.numericBody,
                            color = Tc.colors.success,
                        )
                    }
                }
                Confirm(TcTone.SUCCESS, onConfirm, onDismiss)
            }

            is TxSheetState.RepayConfirm -> {
                Header("Confirm repayment")
                Text(state.amount.usdc(), style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow("Loan", state.loanId)
                TcKeyValueRow("Principal", state.principal.whole())
                TcKeyValueRow("Interest", state.interest.money())
                TcKeyValueRow(
                    "Status",
                    if (state.onTime) "On time" else "Late",
                    valueColor = if (state.onTime) Tc.colors.success else Tc.colors.warning,
                )
                TcInsetPanel(background = Tc.colors.successSubtle) {
                    TcKeyValueRow(
                        "Score",
                        "${state.scoreDelta.signedPoints()} · ${state.scoreBefore} → ${state.scoreBefore + state.scoreDelta}",
                        valueColor = if (state.scoreDelta >= 0) Tc.colors.success else Tc.colors.danger,
                    )
                    TcKeyValueRow("Credit restored", state.principal.whole(), valueColor = Tc.colors.success)
                }
                Confirm(TcTone.SUCCESS, onConfirm, onDismiss)
            }

            is TxSheetState.WithdrawConfirm -> {
                Header("Confirm withdrawal")
                Text(state.amount.usdc(), style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow("Shares redeemed", state.shares)
                TcKeyValueRow("Pool share after", "${state.poolShareAfterPercent}%")
                TcKeyValueRow("Available liquidity", state.availableLiquidity?.money() ?: "\u2014")
                TcKeyValueRow("Utilisation impact", "+0.1%", valueColor = Tc.colors.warning)
                TcOutlineButton("Confirm & sign", onConfirm)
                Cancel(onDismiss)
            }

            is TxSheetState.Pending -> {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("◌", style = Tc.type.gaugeValue, color = Tc.colors.brand)
                        Text(state.request.pendingLabel(), style = Tc.type.screenTitle, color = Tc.colors.ink)
                        Text(
                            "Keep the app open. This usually takes 10–20 seconds.",
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Step(
                        "Signing",
                        "approved in wallet",
                        state.step.ordinal > 0,
                        state.step == PendingStep.SIGNING,
                        true,
                    )
                    Step(
                        "Submitted",
                        "broadcast to Base",
                        state.step.ordinal > 1,
                        state.step == PendingStep.SUBMITTED,
                        true,
                    )
                    Step("Confirming", "waiting for 1 block", false, state.step == PendingStep.CONFIRMING, false)
                }
                TcInsetPanel {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(
                            state.txHash?.short() ?: "awaiting signature",
                            style = Tc.type.numericCaption,
                            color = Tc.colors.inkSecondary,
                        )
                        Text("⧉", style = Tc.type.caption, color = Tc.colors.inkSecondary)
                    }
                }
            }

            is TxSheetState.Success -> {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(64.dp).clip(CircleShape).background(Tc.colors.successSubtle),
                            contentAlignment = Alignment.Center,
                        ) { Text("✓", style = Tc.type.gaugeValue, color = Tc.colors.success) }
                        Text(state.request.successTitle(), style = Tc.type.screenTitle, color = Tc.colors.ink)
                        Text(state.request.successDetail(), style = Tc.type.numericBody, color = Tc.colors.inkSecondary)
                    }
                }
                (state.request as? TxSheetState.RepayConfirm)?.scoreDelta?.let { delta ->
                    TcInsetPanel {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            TcArcGauge(score = 612, size = 56.dp, strokeWidth = 7.dp, showIndicator = false)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "+$delta pts · 590 → 612",
                                    style = Tc.type.numericCaption,
                                    color = Tc.colors.success,
                                )
                                Text(
                                    "Gold tier · 11 pts from Platinum",
                                    style = Tc.type.micro,
                                    color = Tc.colors.inkSecondary,
                                )
                            }
                        }
                    }
                }
                TcButton("View in Portfolio", onDismiss, tone = TcTone.BRAND)
                Cancel(onDismiss, "Done")
                Text(
                    "View on BaseScan · ${state.txHash.short()}",
                    style = Tc.type.numericMicro,
                    color = Tc.colors.brand,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }

            is TxSheetState.Failed -> {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(64.dp).clip(CircleShape).background(Tc.colors.dangerSubtle),
                            contentAlignment = Alignment.Center,
                        ) { Text("!", style = Tc.type.gaugeValue, color = Tc.colors.danger) }
                        Text("Transaction failed", style = Tc.type.screenTitle, color = Tc.colors.ink)
                    }
                }
                // Plain language, never a raw revert string — the reason has to tell the user
                // what to do next, which "execution reverted" does not.
                TcInsetPanel(background = Tc.colors.dangerSubtle) {
                    Text(state.cause.readable(), style = Tc.type.body, color = Tc.colors.ink)
                }
                TcButton("Try again", onConfirm, tone = TcTone.BRAND)
                Cancel(onDismiss)
            }
        }
    }
}

@Composable
private fun Header(title: String) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
        Text(title, style = Tc.type.screenTitle, color = Tc.colors.ink)
        Text("USDC · Base", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
    }
}

@Composable
private fun Confirm(tone: TcTone, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TcButton("Confirm & sign", onConfirm, tone = tone)
    Cancel(onDismiss)
}

@Composable
private fun Cancel(onDismiss: () -> Unit, label: String = "Cancel") {
    Text(
        label,
        style = Tc.type.body,
        color = Tc.colors.inkSecondary,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Step(label: String, detail: String, done: Boolean, active: Boolean, connector: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(
                    when {
                        done -> Tc.colors.success
                        active -> Tc.colors.brand
                        else -> Tc.colors.surface
                    },
                ),
                contentAlignment = Alignment.Center,
            ) {
                if (done) Text("✓", style = Tc.type.micro, color = Tc.colors.card)
            }
            if (connector) {
                Box(
                    Modifier.width(2.dp).height(26.dp)
                        .background(if (done) Tc.colors.success else Tc.colors.line),
                )
            }
        }
        Column(Modifier.padding(top = 2.dp)) {
            Text(
                label,
                style = Tc.type.body,
                color = if (active || done) Tc.colors.ink else Tc.colors.inkTertiary,
            )
            Text(detail, style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
        }
    }
}

private fun Usdc.usdc() = money() + " USDC"

private fun TxSheetState.Confirm.pendingLabel(): String = when (this) {
    is TxSheetState.BorrowConfirm -> "Borrowing ${amount.usdc()}"
    is TxSheetState.DepositConfirm -> "Depositing ${amount.usdc()}"
    is TxSheetState.RepayConfirm -> "Repaying ${amount.usdc()}"
    is TxSheetState.WithdrawConfirm -> "Withdrawing ${amount.usdc()}"
}

private fun TxSheetState.Confirm.successTitle(): String = when (this) {
    is TxSheetState.BorrowConfirm -> "Borrow complete"
    is TxSheetState.DepositConfirm -> "Deposit complete"
    is TxSheetState.RepayConfirm -> "Repayment complete"
    is TxSheetState.WithdrawConfirm -> "Withdrawal complete"
}

private fun TxSheetState.Confirm.successDetail(): String = when (this) {
    is TxSheetState.BorrowConfirm -> "${amount.usdc()} sent to your wallet"
    is TxSheetState.DepositConfirm -> "$shares LP shares received"
    is TxSheetState.RepayConfirm -> "Loan $loanId closed"
    is TxSheetState.WithdrawConfirm -> "${amount.usdc()} returned to your wallet"
}

/** Plain language, never a raw revert string — the reason has to say what to do next. */
private fun TxFailure.readable(): String = when (this) {
    TxFailure.NoWallet -> "Connect a wallet before sending a transaction."
    is TxFailure.Wallet -> when (val e = error) {
        WalletError.UserRejected -> "You cancelled the request in your wallet."
        WalletError.NoWalletInstalled ->
            "No compatible wallet found. Install MetaMask, Rainbow, or Coinbase Wallet to continue."
        WalletError.SessionExpired -> "Your wallet session expired. Reconnect to continue."
        is WalletError.WrongChain -> "Your wallet is on another network. TraceCredit runs on Base."
        WalletError.InsufficientGas ->
            "Insufficient gas. Your wallet needs a small amount of ETH on Base to pay for the transaction."
        is WalletError.Reverted -> e.reason ?: "The network rejected the transaction. Nothing was charged."
        is WalletError.Unknown -> "Something went wrong talking to your wallet. Try again."
    }
    is TxFailure.Other -> message ?: "The wallet rejected the request."
}
