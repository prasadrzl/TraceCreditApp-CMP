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
import credit.trace.domain.model.Tier
import credit.trace.feature.bpsPercent
import credit.trace.feature.longDate
import credit.trace.feature.money
import credit.trace.feature.readable
import credit.trace.feature.sharePrice
import credit.trace.feature.signedPoints
import credit.trace.feature.whole
import credit.trace.resources.*
import credit.trace.wallet.WalletError
import org.jetbrains.compose.resources.stringResource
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
                Header(stringResource(Res.string.tx_confirm_borrow))
                Text(state.amount.usdc(), style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow(stringResource(Res.string.label_apr), state.aprBps.bpsPercent())
                TcKeyValueRow(stringResource(Res.string.tx_term), stringResource(Res.string.note_30_days))
                TcKeyValueRow(stringResource(Res.string.label_interest), state.interest.money())
                TcKeyValueRow(stringResource(Res.string.label_total_due), state.total.money())
                TcKeyValueRow(stringResource(Res.string.label_deadline), state.deadline?.longDate() ?: "\u2014")
                TcInsetPanel(background = Tc.colors.brandSubtle) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(
                            stringResource(Res.string.tx_available_credit_caps),
                            style = Tc.type.microLabel,
                            color = Tc.colors.brand,
                        )
                        Text(
                            stringResource(
                                Res.string.tx_before_after,
                                state.creditBefore.whole(),
                                state.creditAfter.money(),
                            ),
                            style = Tc.type.numericBody,
                            color = Tc.colors.brand,
                        )
                    }
                }
                Confirm(TcTone.BRAND, onConfirm, onDismiss)
            }

            is TxSheetState.DepositConfirm -> {
                Header(stringResource(Res.string.tx_confirm_deposit))
                Text(state.amount.usdc(), style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow(stringResource(Res.string.lend_shares_received), state.shares)
                TcKeyValueRow(stringResource(Res.string.label_share_price), state.sharePrice.sharePrice())
                TcKeyValueRow(stringResource(Res.string.lend_new_pool_share), "${state.poolSharePercent}%")
                TcKeyValueRow(
                    stringResource(Res.string.lend_est_annual_yield),
                    state.annualYield.money(),
                    valueColor = Tc.colors.success,
                )
                TcInsetPanel(background = Tc.colors.successSubtle) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(
                            stringResource(Res.string.tx_lp_position_caps),
                            style = Tc.type.microLabel,
                            color = Tc.colors.success,
                        )
                        Text(
                            stringResource(Res.string.tx_before_after, state.lpBefore.whole(), state.lpAfter.money()),
                            style = Tc.type.numericBody,
                            color = Tc.colors.success,
                        )
                    }
                }
                Confirm(TcTone.SUCCESS, onConfirm, onDismiss)
            }

            is TxSheetState.RepayConfirm -> {
                Header(stringResource(Res.string.tx_confirm_repayment))
                Text(state.amount.usdc(), style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow(stringResource(Res.string.label_loan), state.loanId)
                TcKeyValueRow(stringResource(Res.string.label_principal), state.principal.whole())
                TcKeyValueRow(stringResource(Res.string.label_interest), state.interest.money())
                TcKeyValueRow(
                    stringResource(Res.string.label_status),
                    if (state.onTime) stringResource(Res.string.tx_on_time) else stringResource(Res.string.tx_late),
                    valueColor = if (state.onTime) Tc.colors.success else Tc.colors.warning,
                )
                TcInsetPanel(background = Tc.colors.successSubtle) {
                    TcKeyValueRow(
                        stringResource(Res.string.reputation_tab_score),
                        stringResource(
                            Res.string.tx_score_change,
                            state.scoreDelta.signedPoints(),
                            state.scoreBefore,
                            state.scoreBefore + state.scoreDelta,
                        ),
                        valueColor = if (state.scoreDelta >= 0) Tc.colors.success else Tc.colors.danger,
                    )
                    TcKeyValueRow(
                        stringResource(Res.string.tx_credit_restored),
                        state.principal.whole(),
                        valueColor = Tc.colors.success,
                    )
                }
                Confirm(TcTone.SUCCESS, onConfirm, onDismiss)
            }

            is TxSheetState.WithdrawConfirm -> {
                Header(stringResource(Res.string.tx_confirm_withdrawal))
                Text(state.amount.usdc(), style = Tc.type.hero, color = Tc.colors.ink)
                TcKeyValueRow(stringResource(Res.string.lend_shares_redeemed), state.shares)
                TcKeyValueRow(stringResource(Res.string.lend_pool_share_after), "${state.poolShareAfterPercent}%")
                TcKeyValueRow(
                    stringResource(Res.string.label_available_liquidity),
                    state.availableLiquidity?.money() ?: "\u2014",
                )
                TcKeyValueRow(stringResource(Res.string.tx_utilisation_impact), "+0.1%", valueColor = Tc.colors.warning)
                TcOutlineButton(stringResource(Res.string.tx_confirm_and_sign), onConfirm)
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
                            stringResource(Res.string.tx_pending_note),
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Step(
                        stringResource(Res.string.tx_step_signing),
                        stringResource(Res.string.tx_step_signing_detail),
                        state.step.ordinal > 0,
                        state.step == PendingStep.SIGNING,
                        true,
                    )
                    Step(
                        stringResource(Res.string.tx_step_submitted),
                        stringResource(Res.string.tx_step_submitted_detail),
                        state.step.ordinal > 1,
                        state.step == PendingStep.SUBMITTED,
                        true,
                    )
                    Step(
                        stringResource(Res.string.tx_step_confirming),
                        stringResource(Res.string.tx_step_confirming_detail),
                        false,
                        state.step == PendingStep.CONFIRMING,
                        false,
                    )
                }
                TcInsetPanel {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(
                            state.txHash?.short() ?: stringResource(Res.string.tx_awaiting_signature),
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
                (state.request as? TxSheetState.RepayConfirm)?.let { repay ->
                    val after = repay.scoreBefore + repay.scoreDelta
                    val tier = Tier.of(after)
                    TcInsetPanel {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            TcArcGauge(score = after, size = 56.dp, strokeWidth = 7.dp, showIndicator = false)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(
                                        Res.string.tx_score_change,
                                        repay.scoreDelta.signedPoints(),
                                        repay.scoreBefore,
                                        after,
                                    ),
                                    style = Tc.type.numericCaption,
                                    color = Tc.colors.success,
                                )
                                Text(
                                    tier.next?.let {
                                        stringResource(
                                            Res.string.tx_tier_progress,
                                            tier.protocolName,
                                            it.range.first - after,
                                            it.protocolName,
                                        )
                                    } ?: stringResource(Res.string.tx_top_tier, tier.protocolName),
                                    style = Tc.type.micro,
                                    color = Tc.colors.inkSecondary,
                                )
                            }
                        }
                    }
                }
                TcButton(stringResource(Res.string.tx_view_in_portfolio), onDismiss, tone = TcTone.BRAND)
                Cancel(onDismiss, stringResource(Res.string.action_done))
                Text(
                    stringResource(Res.string.tx_view_on_explorer, state.txHash.short()),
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
                        Text(
                            stringResource(Res.string.tx_failed_title),
                            style = Tc.type.screenTitle,
                            color = Tc.colors.ink,
                        )
                    }
                }
                // Plain language, never a raw revert string — the reason has to tell the user
                // what to do next, which "execution reverted" does not.
                TcInsetPanel(background = Tc.colors.dangerSubtle) {
                    Text(state.cause.readable(), style = Tc.type.body, color = Tc.colors.ink)
                }
                TcButton(stringResource(Res.string.action_try_again), onConfirm, tone = TcTone.BRAND)
                Cancel(onDismiss)
            }
        }
    }
}

@Composable
private fun Header(title: String) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
        Text(title, style = Tc.type.screenTitle, color = Tc.colors.ink)
        Text(stringResource(Res.string.tx_header_chip), style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
    }
}

@Composable
private fun Confirm(tone: TcTone, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TcButton(stringResource(Res.string.tx_confirm_and_sign), onConfirm, tone = tone)
    Cancel(onDismiss)
}

@Composable
private fun Cancel(onDismiss: () -> Unit, label: String = stringResource(Res.string.action_cancel)) {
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

@Composable
private fun Usdc.usdc() = stringResource(Res.string.usdc_amount, money())

@Composable
private fun TxSheetState.Confirm.pendingLabel(): String = when (this) {
    is TxSheetState.BorrowConfirm -> stringResource(Res.string.tx_pending_borrow, amount.usdc())
    is TxSheetState.DepositConfirm -> stringResource(Res.string.tx_pending_deposit, amount.usdc())
    is TxSheetState.RepayConfirm -> stringResource(Res.string.tx_pending_repay, amount.usdc())
    is TxSheetState.WithdrawConfirm -> stringResource(Res.string.tx_pending_withdraw, amount.usdc())
}

@Composable
private fun TxSheetState.Confirm.successTitle(): String = when (this) {
    is TxSheetState.BorrowConfirm -> stringResource(Res.string.tx_success_borrow)
    is TxSheetState.DepositConfirm -> stringResource(Res.string.tx_success_deposit)
    is TxSheetState.RepayConfirm -> stringResource(Res.string.tx_success_repay)
    is TxSheetState.WithdrawConfirm -> stringResource(Res.string.tx_success_withdraw)
}

@Composable
private fun TxSheetState.Confirm.successDetail(): String = when (this) {
    is TxSheetState.BorrowConfirm -> stringResource(Res.string.tx_detail_borrow, amount.usdc())
    is TxSheetState.DepositConfirm -> stringResource(Res.string.tx_detail_deposit, shares)
    is TxSheetState.RepayConfirm -> stringResource(Res.string.tx_detail_repay, loanId)
    is TxSheetState.WithdrawConfirm -> stringResource(Res.string.tx_detail_withdraw, amount.usdc())
}

@Composable
private fun TxFailure.readable(): String = when (this) {
    TxFailure.NoWallet -> stringResource(Res.string.tx_error_no_wallet)
    is TxFailure.Wallet -> error.readable()
    is TxFailure.Other -> message ?: stringResource(Res.string.tx_error_generic)
}
