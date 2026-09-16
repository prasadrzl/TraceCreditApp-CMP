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
import credit.trace.design.*

/**
 * The seven states of one bottom-sheet component, replacing the web app's modal dialogs.
 *
 * Ports `tx-modal-store.ts` directly: four confirms, pending, success, failed. A sealed interface
 * suits this better in Kotlin than the TypeScript union did — the `when` is exhaustive, so a new
 * transaction type cannot be added without handling its sheet.
 */
sealed interface TxSheetState {
    data class BorrowConfirm(
        val amount: String,
        val interest: String,
        val total: String,
        val aprLabel: String = "—",
        val deadline: String = "—",
        val creditBefore: String = "—",
        val creditAfter: String = "—",
    ) : TxSheetState

    data class DepositConfirm(
        val amount: String,
        val shares: String,
        val annualYield: String,
        val sharePrice: String = "—",
        val poolShareAfter: String = "—",
        val lpBefore: String = "—",
        val lpAfter: String = "—",
    ) : TxSheetState

    data class RepayConfirm(
        val amount: String,
        val loanId: String,
        val scoreDelta: Int,
        val principal: String = "—",
        val interest: String = "—",
        val onTime: Boolean = true,
        val scoreBefore: Int = 0,
        val creditRestored: String = "—",
    ) : TxSheetState

    data class WithdrawConfirm(
        val amount: String,
        val shares: String,
        val poolShareAfter: String = "0.00%",
        val availableLiquidity: String = "—",
    ) : TxSheetState

    /**
     * Not dismissable — the user is away in their wallet and may return to a killed process.
     * Carries the success it resolves to, so the outcome describes the transaction that ran.
     */
    data class Pending(val label: String, val txHash: String, val step: PendingStep, val success: Success) :
        TxSheetState
    data class Success(val title: String, val detail: String, val scoreDelta: Int?, val txHash: String) : TxSheetState
    data class Failed(val reason: String) : TxSheetState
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
                Text(state.amount, style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow("APR", state.aprLabel)
                TcKeyValueRow("Term", "30 days")
                TcKeyValueRow("Interest", state.interest)
                TcKeyValueRow("Total due", state.total)
                TcKeyValueRow("Deadline", state.deadline)
                TcInsetPanel(background = Tc.colors.brandSubtle) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("AVAILABLE CREDIT", style = Tc.type.microLabel, color = Tc.colors.brand)
                        Text(
                            "${state.creditBefore} → ${state.creditAfter}",
                            style = Tc.type.numericBody,
                            color = Tc.colors.brand,
                        )
                    }
                }
                Confirm(TcTone.BRAND, onConfirm, onDismiss)
            }

            is TxSheetState.DepositConfirm -> {
                Header("Confirm deposit")
                Text(state.amount, style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow("LP shares received", state.shares)
                TcKeyValueRow("Share price", state.sharePrice)
                TcKeyValueRow("New pool share", state.poolShareAfter)
                TcKeyValueRow("Est. annual yield", state.annualYield, valueColor = Tc.colors.success)
                TcInsetPanel(background = Tc.colors.successSubtle) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("LP POSITION", style = Tc.type.microLabel, color = Tc.colors.success)
                        Text(
                            "${state.lpBefore} → ${state.lpAfter}",
                            style = Tc.type.numericBody,
                            color = Tc.colors.success,
                        )
                    }
                }
                Confirm(TcTone.SUCCESS, onConfirm, onDismiss)
            }

            is TxSheetState.RepayConfirm -> {
                Header("Confirm repayment")
                Text(state.amount, style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow("Loan", state.loanId)
                TcKeyValueRow("Principal", state.principal)
                TcKeyValueRow("Interest", state.interest)
                TcKeyValueRow(
                    "Status",
                    if (state.onTime) "On time" else "Late",
                    valueColor = if (state.onTime) Tc.colors.success else Tc.colors.warning,
                )
                TcInsetPanel(background = Tc.colors.successSubtle) {
                    TcKeyValueRow(
                        "Score",
                        "${if (state.scoreDelta >= 0) "+" else "−"}${kotlin.math.abs(state.scoreDelta)} pts · " +
                            "${state.scoreBefore} → ${state.scoreBefore + state.scoreDelta}",
                        valueColor = if (state.scoreDelta >= 0) Tc.colors.success else Tc.colors.danger,
                    )
                    TcKeyValueRow("Credit restored", state.creditRestored, valueColor = Tc.colors.success)
                }
                Confirm(TcTone.SUCCESS, onConfirm, onDismiss)
            }

            is TxSheetState.WithdrawConfirm -> {
                Header("Confirm withdrawal")
                Text(state.amount, style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow("Shares redeemed", state.shares)
                TcKeyValueRow("Pool share after", state.poolShareAfter)
                TcKeyValueRow("Available liquidity", state.availableLiquidity)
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
                        Text(state.label, style = Tc.type.screenTitle, color = Tc.colors.ink)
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
                        Text(state.txHash, style = Tc.type.numericCaption, color = Tc.colors.inkSecondary)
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
                        Text(state.title, style = Tc.type.screenTitle, color = Tc.colors.ink)
                        Text(state.detail, style = Tc.type.numericBody, color = Tc.colors.inkSecondary)
                    }
                }
                state.scoreDelta?.let { delta ->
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
                    "View on BaseScan · ${state.txHash}",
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
                    Text(state.reason, style = Tc.type.body, color = Tc.colors.ink)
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
