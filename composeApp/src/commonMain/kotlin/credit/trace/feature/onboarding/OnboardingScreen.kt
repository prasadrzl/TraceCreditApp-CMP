package credit.trace.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.*
import credit.trace.domain.model.Tier
import credit.trace.feature.readable
import credit.trace.resources.*
import credit.trace.wallet.WalletError
import org.jetbrains.compose.resources.stringResource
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
                        0 -> stringResource(Res.string.onboarding_get_started)
                        2 -> stringResource(Res.string.action_continue)
                        3 -> stringResource(Res.string.onboarding_stake_and_mint)
                        else -> stringResource(Res.string.onboarding_go_to_dashboard)
                    },
                    onClick = { if (page >= 4) onDone() else page++ },
                )
                Text(
                    when (page) {
                        0 -> stringResource(Res.string.onboarding_already_have_sbt)
                        4 -> stringResource(Res.string.onboarding_add_attestation_source)
                        else -> ""
                    },
                    style = Tc.type.body,
                    color = Tc.colors.inkSecondary,
                )
            } else if (connecting) {
                Text(stringResource(Res.string.action_cancel), style = Tc.type.body, color = Tc.colors.inkSecondary)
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
        Text(stringResource(Res.string.app_name), style = Tc.type.sectionTitle, color = Tc.colors.brand)
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            stringResource(Res.string.onboarding_landing_title),
            style = Tc.type.hero.copy(fontFamily = Tc.type.uiFamily),
            color = Tc.colors.ink,
        )
        Text(
            stringResource(Res.string.onboarding_landing_body),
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
                Text(stringResource(text), style = Tc.type.emphasis, color = Tc.colors.ink)
            }
        }
    }
}

@Composable
private fun ConnectWallet(connecting: Boolean, error: WalletError?, onSelect: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(Res.string.onboarding_connect_title), style = Tc.type.screenTitle, color = Tc.colors.ink)
        Text(
            stringResource(Res.string.onboarding_connect_body),
            style = Tc.type.emphasis,
            color = Tc.colors.inkSecondary,
        )
    }
    error?.let {
        TcInsetPanel(background = Tc.colors.dangerSubtle) {
            Text(it.readable(), style = Tc.type.caption, color = Tc.colors.danger)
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
                            Text(
                                stringResource(Res.string.onboarding_waiting_for, name),
                                style = Tc.type.numericMicro,
                                color = Tc.colors.brand,
                            )
                        }
                    }
                    Text(if (active) "◌" else "›", style = Tc.type.body, color = Tc.colors.inkTertiary)
                }
            }
        }
    }
    Text(
        stringResource(Res.string.onboarding_connect_footnote),
        style = Tc.type.caption,
        color = Tc.colors.inkTertiary,
    )
}

@Composable
private fun SbtIntro() {
    Text(
        stringResource(Res.string.onboarding_sbt_title),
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
            Text(stringResource(Res.string.label_score_caps), style = Tc.type.microLabel, color = Tc.colors.brand)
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
                    Text(stringResource(bold), style = Tc.type.emphasis, color = Tc.colors.ink)
                    Text(stringResource(rest), style = Tc.type.body, color = Tc.colors.inkSecondary)
                }
            }
        }
    }
}

@Composable
private fun StakeAndMint() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(Res.string.onboarding_stake_title), style = Tc.type.screenTitle, color = Tc.colors.ink)
        Text(
            stringResource(Res.string.onboarding_stake_body),
            style = Tc.type.emphasis,
            color = Tc.colors.inkSecondary,
        )
    }
    TcCard {
        TcInsetPanel {
            TcKeyValueRow(stringResource(Res.string.onboarding_stake_amount), "50.00 USDC")
            TcKeyValueRow(stringResource(Res.string.onboarding_wallet_balance), WALLET_BALANCE)
            TcKeyValueRow(stringResource(Res.string.label_unlock_delay), "30 days")
            TcKeyValueRow(stringResource(Res.string.onboarding_starting_tier), "", trailing = {
                TcTierChip(Tier.BRONZE, compact = true)
            })
            TcKeyValueRow(stringResource(Res.string.onboarding_starting_limit), "$0")
        }
    }
    TcInsetPanel(background = Tc.colors.warningSubtle) {
        Text(
            stringResource(Res.string.onboarding_bronze_note),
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
            Text(
                stringResource(Res.string.onboarding_success_title),
                style = Tc.type.screenTitle,
                color = Tc.colors.ink,
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Column(
                    Modifier.size(104.dp).clip(RoundedCornerShape(22.dp)).background(Tc.colors.brandSubtle),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("0", style = Tc.type.hero, color = Tc.colors.brand)
                    Text(
                        stringResource(Res.string.label_score_caps),
                        style = Tc.type.microLabel,
                        color = Tc.colors.brand,
                    )
                }
                Text(
                    stringResource(Res.string.onboarding_success_token_id),
                    style = Tc.type.numericCaption,
                    color = Tc.colors.inkSecondary,
                )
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
                Text(stringResource(step), style = Tc.type.body, color = Tc.colors.ink)
            }
        }
    }
}

// ── Onboarding copy ───────────────────────────────────────────────────────────
// Marketing copy and the wallet list, not protocol data — so it lives with the screen that says
// it rather than in the domain model or the design system.

private val landingPoints = listOf(
    Triple(Res.string.onboarding_point_credit, "\u25ae", TcTone.BRAND),
    Triple(Res.string.onboarding_point_rates, "%", TcTone.SUCCESS),
    Triple(Res.string.onboarding_point_sbt, "\u25c8", TcTone.BRAND),
)

private val walletOptions = listOf(
    "MetaMask" to TcTone.WARNING,
    "Rainbow" to TcTone.BRAND,
    "Coinbase Wallet" to TcTone.BRAND,
    "All wallets" to TcTone.NEUTRAL,
)

private val sbtPoints = listOf(
    Res.string.onboarding_sbt_non_transferable to Res.string.onboarding_sbt_non_transferable_body,
    Res.string.onboarding_sbt_erc to Res.string.onboarding_sbt_erc_body,
    Res.string.onboarding_sbt_guardian to Res.string.onboarding_sbt_guardian_body,
)

private val successNextSteps = listOf(
    Res.string.onboarding_next_attestation,
    Res.string.onboarding_next_silver,
    Res.string.onboarding_next_track,
)

/**
 * Placeholder until the wallet bridge reports a real balance.
 *
 * Onboarding runs before any repository has a wallet to query, so this is the one figure in the
 * app that legitimately has no source yet.
 */
private const val WALLET_BALANCE = "3,847.21 USDC"
