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
import credit.trace.design.*
import credit.trace.feature.liquidations.LiquidationsScreen
import credit.trace.feature.onboarding.OnboardingScreen
import credit.trace.feature.states.*
import credit.trace.feature.tx.PendingStep
import credit.trace.feature.tx.TxSheet
import credit.trace.feature.tx.TxSheetState
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody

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
                Text("‹ Gallery", style = Tc.type.chip, color = Tc.colors.ground)
            }
        }
        return
    }

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = "Design gallery",
            subtitle = "${GalleryEntry.entries.size} states from the design set",
            onBack = onBack,
        )
        TcScreenBody {
            GallerySection.entries.forEach { section ->
                Text(section.label.uppercase(), style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                GalleryEntry.entries.filter { it.section == section }.forEach { entry ->
                    TcCard(onClick = { showing = entry }, padding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.label, style = Tc.type.emphasis, color = Tc.colors.ink)
                                Text(entry.note, style = Tc.type.micro, color = Tc.colors.inkTertiary)
                            }
                            Text("›", style = Tc.type.body, color = Tc.colors.inkTertiary)
                        }
                    }
                }
            }
        }
    }
}

enum class GallerySection(val label: String) {
    FLOWS("Flows"),
    TRANSACTION_SHEETS("Transaction sheets"),
    SYSTEM_STATES("System states"),
    VARIANTS("Screen variants"),
}

enum class GalleryEntry(val section: GallerySection, val label: String, val note: String) {
    ONBOARDING(GallerySection.FLOWS, "Onboarding", "Five pages plus the connecting state"),

    TX_BORROW(GallerySection.TRANSACTION_SHEETS, "Borrow confirm", "Violet — borrowing"),
    TX_DEPOSIT(GallerySection.TRANSACTION_SHEETS, "Deposit confirm", "Green — lending"),
    TX_REPAY(GallerySection.TRANSACTION_SHEETS, "Repay confirm", "Green, with score projection"),
    TX_WITHDRAW(GallerySection.TRANSACTION_SHEETS, "Withdraw confirm", "Outline confirm"),
    TX_PENDING(GallerySection.TRANSACTION_SHEETS, "Pending", "Not dismissable — no grab handle"),
    TX_SUCCESS(GallerySection.TRANSACTION_SHEETS, "Success", "Score delta and gauge"),
    TX_FAILED(GallerySection.TRANSACTION_SHEETS, "Failed", "Plain language, never a revert string"),

    NO_WALLET(GallerySection.SYSTEM_STATES, "Wallet not connected", "Tab bar stays live"),
    SKELETON(GallerySection.SYSTEM_STATES, "Loading skeleton", "Geometry-matched, never a spinner"),
    NO_SBT(GallerySection.SYSTEM_STATES, "No SBT yet", "Dashed empty badge"),
    NETWORK_ERROR(GallerySection.SYSTEM_STATES, "Network error", "No cached data to fall back on"),
    OFFLINE(GallerySection.SYSTEM_STATES, "Offline bar", "Stale data still shown"),
    WRONG_NETWORK(GallerySection.SYSTEM_STATES, "Wrong network", "Switch-chain prompt"),
    FROZEN_SBT(GallerySection.SYSTEM_STATES, "Frozen SBT", "Borrowing disabled"),

    KEEPER_ACTIVE(GallerySection.VARIANTS, "Liquidations · keeper active", "The online variant"),
}

@Composable
private fun GalleryDetail(entry: GalleryEntry) {
    when (entry) {
        GalleryEntry.ONBOARDING -> OnboardingScreen()

        GalleryEntry.TX_BORROW -> Sheet(
            TxSheetState.BorrowConfirm("$500.00 USDC", "$5.75", "$505.75"),
        )
        GalleryEntry.TX_DEPOSIT -> Sheet(
            TxSheetState.DepositConfirm("$1,000.00 USDC", "959,969,281", "$47.60"),
        )
        GalleryEntry.TX_REPAY -> Sheet(
            TxSheetState.RepayConfirm("$2,423.04 USDC", "#42", 22),
        )
        GalleryEntry.TX_WITHDRAW -> Sheet(
            TxSheetState.WithdrawConfirm("$10,417.00 USDC", "10,000,000,000"),
        )
        GalleryEntry.TX_PENDING -> Sheet(
            TxSheetState.Pending(
                "Borrowing $500.00 USDC",
                "0x8d41…b2e7",
                PendingStep.SUBMITTED,
                TxSheetState.Success("Borrow complete", "$500.00 USDC sent to your wallet", null, "0x8d41…b2e7"),
            ),
        )
        GalleryEntry.TX_SUCCESS -> Sheet(
            TxSheetState.Success("Borrow complete", "$500.00 USDC sent to your wallet", 22, "0x8d41…b2e7"),
        )
        GalleryEntry.TX_FAILED -> Sheet(
            TxSheetState.Failed(
                "Insufficient gas. Your wallet needs a small amount of ETH on Base to pay for the transaction.",
            ),
        )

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
