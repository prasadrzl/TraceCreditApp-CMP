package credit.trace.feature.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import credit.trace.chain.TxHash
import credit.trace.chain.Usdc
import credit.trace.design.*
import credit.trace.feature.liquidations.LiquidationsScreen
import credit.trace.feature.onboarding.OnboardingScreen
import credit.trace.feature.states.*
import credit.trace.feature.tx.PendingStep
import credit.trace.feature.tx.TxFailure
import credit.trace.feature.tx.TxSheet
import credit.trace.feature.tx.TxSheetState
import credit.trace.resources.*
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import credit.trace.wallet.WalletError
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/**
 * Design gallery — every artboard in one place.
 *
 * Most of these states are gated on data the app does not have yet: wallet connection drives the
 * no-wallet and no-SBT screens, socket state drives the offline bar, chain id drives the wrong-
 * network bar, loading drives the skeleton. Without a gallery they are written but unseeable, and
 * a state nobody can look at is a state nobody can check against the design.
 *
 * This stays useful after the ViewModels land — it is the surface a visual-regression pass would
 * walk, and the fastest way to review a component change across every state it appears in.
 */
@Composable
fun GalleryScreen(modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    var showing by remember { mutableStateOf<GalleryEntry?>(null) }

    showing?.let { entry ->
        Box(Modifier.fillMaxSize()) {
            GalleryDetail(entry)
            // Always-available exit — some states (skeleton, sheets) have no chrome of their own.
            Box(
                Modifier
                    .padding(12.dp)
                    .background(Tc.colors.ink, androidx.compose.foundation.shape.RoundedCornerShape(50))
                    .clickable { showing = null }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(stringResource(Res.string.gallery_back), style = Tc.type.chip, color = Tc.colors.ground)
            }
        }
        return
    }

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = stringResource(Res.string.gallery_title),
            subtitle = stringResource(Res.string.gallery_subtitle, GalleryEntry.entries.size),
            onBack = onBack,
        )
        TcScreenBody {
            GallerySection.entries.forEach { section ->
                Text(
                    stringResource(section.label).uppercase(),
                    style = Tc.type.microLabel,
                    color = Tc.colors.inkTertiary,
                )
                GalleryEntry.entries.filter { it.section == section }.forEach { entry ->
                    TcCard(onClick = { showing = entry }, padding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(entry.label), style = Tc.type.emphasis, color = Tc.colors.ink)
                                Text(stringResource(entry.note), style = Tc.type.micro, color = Tc.colors.inkTertiary)
                            }
                            Text("›", style = Tc.type.body, color = Tc.colors.inkTertiary)
                        }
                    }
                }
            }
        }
    }
}

enum class GallerySection(val label: StringResource) {
    FLOWS(Res.string.gallery_section_flows),
    TRANSACTION_SHEETS(Res.string.gallery_section_tx),
    SYSTEM_STATES(Res.string.gallery_section_states),
    VARIANTS(Res.string.gallery_section_variants),
}

enum class GalleryEntry(val section: GallerySection, val label: StringResource, val note: StringResource) {
    ONBOARDING(GallerySection.FLOWS, Res.string.gallery_onboarding, Res.string.gallery_onboarding_note),

    TX_BORROW(GallerySection.TRANSACTION_SHEETS, Res.string.gallery_tx_borrow, Res.string.gallery_tx_borrow_note),
    TX_DEPOSIT(GallerySection.TRANSACTION_SHEETS, Res.string.gallery_tx_deposit, Res.string.gallery_tx_deposit_note),
    TX_REPAY(GallerySection.TRANSACTION_SHEETS, Res.string.gallery_tx_repay, Res.string.gallery_tx_repay_note),
    TX_WITHDRAW(GallerySection.TRANSACTION_SHEETS, Res.string.gallery_tx_withdraw, Res.string.gallery_tx_withdraw_note),
    TX_PENDING(GallerySection.TRANSACTION_SHEETS, Res.string.label_pending, Res.string.gallery_tx_pending_note),
    TX_SUCCESS(GallerySection.TRANSACTION_SHEETS, Res.string.gallery_tx_success, Res.string.gallery_tx_success_note),
    TX_FAILED(GallerySection.TRANSACTION_SHEETS, Res.string.gallery_tx_failed, Res.string.gallery_tx_failed_note),

    NO_WALLET(GallerySection.SYSTEM_STATES, Res.string.gallery_no_wallet, Res.string.gallery_no_wallet_note),
    SKELETON(GallerySection.SYSTEM_STATES, Res.string.gallery_skeleton, Res.string.gallery_skeleton_note),
    NO_SBT(GallerySection.SYSTEM_STATES, Res.string.gallery_no_sbt, Res.string.gallery_no_sbt_note),
    NETWORK_ERROR(
        GallerySection.SYSTEM_STATES,
        Res.string.gallery_network_error,
        Res.string.gallery_network_error_note,
    ),
    OFFLINE(GallerySection.SYSTEM_STATES, Res.string.gallery_offline, Res.string.gallery_offline_note),
    WRONG_NETWORK(
        GallerySection.SYSTEM_STATES,
        Res.string.gallery_wrong_network,
        Res.string.gallery_wrong_network_note,
    ),
    FROZEN_SBT(GallerySection.SYSTEM_STATES, Res.string.gallery_frozen, Res.string.gallery_frozen_note),

    KEEPER_ACTIVE(GallerySection.VARIANTS, Res.string.gallery_keeper_active, Res.string.gallery_keeper_active_note),
}

private val hash = TxHash("0x8d41000000000000000000000000000000000000000000000000000000000b2e7")
private val borrow = TxSheetState.BorrowConfirm(
    Usdc.ofUnits("500"),
    Usdc.ofUnits("5.75"),
    1400,
    Clock.System.now() + 30.days,
    Usdc.ofUnits("2120"),
)

@Composable
private fun GalleryDetail(entry: GalleryEntry) {
    when (entry) {
        GalleryEntry.ONBOARDING -> OnboardingScreen()

        GalleryEntry.TX_BORROW -> Sheet(borrow)
        GalleryEntry.TX_DEPOSIT -> Sheet(
            TxSheetState.DepositConfirm(Usdc.ofUnits("1000"), "959,969,281", 476, 1.0417, 0.08, Usdc.ofUnits("10417")),
        )
        GalleryEntry.TX_REPAY -> Sheet(
            TxSheetState.RepayConfirm(
                Usdc.ofUnits("2423.04"),
                "#42",
                22,
                Usdc.ofUnits("2400"),
                Usdc.ofUnits("23.04"),
                true,
                590,
            ),
        )
        GalleryEntry.TX_WITHDRAW -> Sheet(
            TxSheetState.WithdrawConfirm(Usdc.ofUnits("10417"), "10,000,000,000"),
        )
        GalleryEntry.TX_PENDING -> Sheet(TxSheetState.Pending(borrow, PendingStep.SUBMITTED, hash))
        GalleryEntry.TX_SUCCESS -> Sheet(TxSheetState.Success(borrow, hash))
        GalleryEntry.TX_FAILED -> Sheet(TxSheetState.Failed(TxFailure.Wallet(WalletError.InsufficientGas), borrow))

        GalleryEntry.NO_WALLET -> Ground { WalletNotConnected() }
        GalleryEntry.SKELETON -> Ground { PortfolioSkeleton(Modifier.padding(top = 60.dp)) }
        GalleryEntry.NO_SBT -> Ground { NoSbtYet() }
        GalleryEntry.NETWORK_ERROR -> Ground { NetworkError() }
        GalleryEntry.OFFLINE -> Ground {
            Column(Modifier.padding(top = 60.dp)) {
                OfflineBar()
                TcGap(16.dp)
                PortfolioSkeleton()
            }
        }
        GalleryEntry.WRONG_NETWORK -> Ground {
            Column(Modifier.padding(top = 60.dp)) { WrongNetworkBar() }
        }
        GalleryEntry.FROZEN_SBT -> Ground {
            Column(Modifier.padding(top = 60.dp).padding(horizontal = Tc.dimens.gutter)) {
                FrozenSbtBanner()
            }
        }

        GalleryEntry.KEEPER_ACTIVE -> LiquidationsScreen(keeperActive = true)
    }
}

@Composable
private fun Ground(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Tc.colors.ground)) { content() }
}

@Composable
private fun Sheet(state: TxSheetState) {
    Box(
        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0x80141311)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        TxSheet(state)
    }
}
