package credit.trace.feature.onboarding

import credit.trace.domain.model.Tier

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.*
import org.koin.compose.viewmodel.koinViewModel

/**
 * Onboarding — five pages outside the tab graph, so no bottom bar anywhere in the flow.
 *
 * Step 2 is the fragile one: connecting sends the user out to their wallet app and back through a
 * deep link, and Android may kill the process while they are gone. The step index and the
 * WalletConnect pairing topic have to be persisted for the flow to resume rather than restart —
 * `rememberSaveable` covers the first half; the topic belongs in Keychain / EncryptedSharedPrefs.
 */
@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    var page by rememberSaveable { mutableStateOf(0) }
    val connecting by viewModel.connecting.collectAsStateWithLifecycle()
    val connected by viewModel.connected.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    // The wallet handshake ends outside the app, so advance when the address arrives rather than
    // when the button is pressed.
    LaunchedEffect(connected) {
        if (connected != null && page == 1) page = 2
    }

    Column(modifier.fillMaxSize().background(Tc.colors.ground).statusBarsPadding()) {
        Column(
            Modifier.weight(1f).padding(horizontal = 24.dp).padding(top = 40.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            when (page) {
                0 -> Landing()
                1 -> ConnectWallet(connecting, error) { viewModel.connect() }
                2 -> SbtIntro()
                3 -> StakeAndMint()
                else -> Success()
            }
        }

        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 34.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TcPageIndicator(count = 5, current = page)
            if (page != 1) {
                TcButton(
                    label = when (page) {
                        0 -> "Get started"
                        2 -> "Continue"
                        3 -> "Stake 50 USDC & mint"
                        else -> "Go to dashboard"
                    },
                    onClick = { if (page >= 4) onDone() else page++ },
                )
                Text(
                    when (page) {
                        0 -> "I already have an SBT"
                        4 -> "Add attestation source"
                        else -> ""
                    },
                    style = Tc.type.body,
                    color = Tc.colors.inkSecondary,
                )
            } else if (connecting) {
                Text("Cancel", style = Tc.type.body, color = Tc.colors.inkSecondary)
            }
        }
    }
}

@Composable
private fun Landing() {
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)).background(Tc.colors.brand),
            contentAlignment = Alignment.Center,
        ) { Text("T", style = Tc.type.chip, color = Tc.colors.card) }
        Text("TraceCredit", style = Tc.type.sectionTitle, color = Tc.colors.brand)
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Borrow USDC with your reputation, not your collateral.",
            style = Tc.type.hero.copy(fontFamily = Tc.type.uiFamily),
            color = Tc.colors.ink,
        )
        Text(
            "Your on-chain history earns you a credit line. No over-collateralisation, no liquidation of your assets.",
            style = Tc.type.emphasis,
            color = Tc.colors.inkSecondary,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        landingPoints.forEach { (text, icon, tone) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(tone.toneColors().second),
                    contentAlignment = Alignment.Center,
                ) { Text(icon, style = Tc.type.caption, color = tone.toneColors().first) }
                Text(text, style = Tc.type.emphasis, color = Tc.colors.ink)
            }
        }
    }
}

@Composable
private fun ConnectWallet(connecting: Boolean, error: String?, onSelect: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Connect your wallet", style = Tc.type.screenTitle, color = Tc.colors.ink)
        Text(
            "TraceCredit reads your on-chain history to calculate your reputation score. We never take custody of your funds or keys.",
            style = Tc.type.emphasis,
            color = Tc.colors.inkSecondary,
        )
    }
    error?.let {
        TcInsetPanel(background = Tc.colors.dangerSubtle) {
            Text(it, style = Tc.type.caption, color = Tc.colors.danger)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        walletOptions.forEachIndexed { index, (name, tone) ->
            val active = connecting && index == 0
            val dimmed = connecting && index != 0
            TcCard(
                modifier = Modifier.alpha(if (dimmed) 0.4f else 1f),
                border = if (active) Tc.colors.brand else Tc.colors.line,
                padding = 14.dp,
                onClick = onSelect,
            ) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(tone.toneColors().second),
                        contentAlignment = Alignment.Center,
                    ) { Text(name.take(1), style = Tc.type.caption, color = tone.toneColors().first) }
                    Column(Modifier.weight(1f)) {
                        Text(name, style = Tc.type.emphasis, color = Tc.colors.ink)
                        if (active) {
                            Text("Waiting for $name…", style = Tc.type.numericMicro, color = Tc.colors.brand)
                        }
                    }
                    Text(if (active) "◌" else "›", style = Tc.type.body, color = Tc.colors.inkTertiary)
                }
            }
        }
    }
    Text(
        "You'll approve the connection in your wallet app and return here automatically.",
        style = Tc.type.caption,
        color = Tc.colors.inkTertiary,
    )
}

@Composable
private fun SbtIntro() {
    Text(
        "Your reputation lives in a soulbound token",
        style = Tc.type.screenTitle,
        color = Tc.colors.ink,
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.size(132.dp).clip(RoundedCornerShape(24.dp)).background(Tc.colors.brandSubtle),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("590", style = Tc.type.hero, color = Tc.colors.brand)
            Text("SCORE", style = Tc.type.microLabel, color = Tc.colors.brand)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        sbtPoints.forEach { (bold, rest) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(Tc.colors.brandSubtle),
                    contentAlignment = Alignment.Center,
                ) { Text("◈", style = Tc.type.caption, color = Tc.colors.brand) }
                Column {
                    Text(bold, style = Tc.type.emphasis, color = Tc.colors.ink)
                    Text(rest, style = Tc.type.body, color = Tc.colors.inkSecondary)
                }
            }
        }
    }
}

@Composable
private fun StakeAndMint() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Stake 50 USDC to mint your SBT", style = Tc.type.screenTitle, color = Tc.colors.ink)
        Text(
            "The stake is locked while your SBT is active and returned in full when you unstake, after a 30-day delay. It exists to make reputation costly to farm.",
            style = Tc.type.emphasis,
            color = Tc.colors.inkSecondary,
        )
    }
    TcCard {
        TcInsetPanel {
            TcKeyValueRow("Stake amount", "50.00 USDC")
            TcKeyValueRow("Wallet balance", walletBalance)
            TcKeyValueRow("Unlock delay", "30 days")
            TcKeyValueRow("Starting tier", "", trailing = { TcTierChip(Tier.BRONZE, compact = true) })
            TcKeyValueRow("Starting limit", "$0")
        }
    }
    TcInsetPanel(background = Tc.colors.warningSubtle) {
        Text(
            "Bronze tier starts at $0 credit. Your first attestations will raise it.",
            style = Tc.type.caption,
            color = Tc.colors.warning,
        )
    }
}

@Composable
private fun Success() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Tc.colors.successSubtle),
                contentAlignment = Alignment.Center,
            ) { Text("✓", style = Tc.type.gaugeValue, color = Tc.colors.success) }
            Text("Your SBT is live", style = Tc.type.screenTitle, color = Tc.colors.ink)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Column(
                    Modifier.size(104.dp).clip(RoundedCornerShape(22.dp)).background(Tc.colors.brandSubtle),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("0", style = Tc.type.hero, color = Tc.colors.brand)
                    Text("SCORE", style = Tc.type.microLabel, color = Tc.colors.brand)
                }
                Text("Token ID #1,205", style = Tc.type.numericCaption, color = Tc.colors.inkSecondary)
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        successNextSteps.forEach { step ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(Tc.colors.surface),
                    contentAlignment = Alignment.Center,
                ) { Text("→", style = Tc.type.caption, color = Tc.colors.inkSecondary) }
                Text(step, style = Tc.type.body, color = Tc.colors.ink)
            }
        }
    }
}


// ── Onboarding copy ───────────────────────────────────────────────────────────
// Marketing copy and the wallet list, not protocol data — so it lives with the screen that says
// it rather than in the domain model or the design system.

private val landingPoints = listOf(
    Triple("Up to $100,000 credit at Diamond tier", "\u25ae", TcTone.BRAND),
    Triple("Rates from 7% APR", "%", TcTone.SUCCESS),
    Triple("Your score is a soulbound token you own", "\u25c8", TcTone.BRAND),
)

private val walletOptions = listOf(
    "MetaMask" to TcTone.WARNING,
    "Rainbow" to TcTone.BRAND,
    "Coinbase Wallet" to TcTone.BRAND,
    "All wallets" to TcTone.NEUTRAL,
)

private val sbtPoints = listOf(
    "Non-transferable" to "it can't be sold, bought, or borrowed",
    "ERC-5192" to "permanently bound to your wallet",
    "Guardian-protected" to "a 3-of-5 multisig can freeze it if your wallet is compromised",
)

private val successNextSteps = listOf(
    "Connect an attestation source to earn your first points",
    "Bronze \u2192 Silver at 201 pts unlocks $500",
    "Track your score any time from the Reputation tab",
)

/**
 * Placeholder until the wallet bridge reports a real balance.
 *
 * Onboarding runs before any repository has a wallet to query, so this is the one figure in the
 * app that legitimately has no source yet.
 */
private const val walletBalance = "3,847.21 USDC"
