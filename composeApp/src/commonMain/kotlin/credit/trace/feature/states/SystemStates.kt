package credit.trace.feature.states

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.ui.TcScreenBody

/**
 * The screens between happy paths.
 *
 * Connecting a wallet is never a wall in front of the whole app — the tab bar stays live and Home
 * and Markets stay reachable, so a visitor can see what the protocol is before being asked for
 * anything.
 */
@Composable
fun WalletNotConnected(
    message: String = "Connect to view your credit line and borrow.",
    modifier: Modifier = Modifier,
    onConnect: () -> Unit = {},
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 40.dp).padding(top = 140.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(50)).background(Tc.colors.surface),
            contentAlignment = Alignment.Center,
        ) { Text("▤", style = Tc.type.gaugeValue, color = Tc.colors.inkTertiary) }
        Text("Connect your wallet", style = Tc.type.sectionTitle, color = Tc.colors.ink)
        Text(
            message,
            style = Tc.type.body,
            color = Tc.colors.inkSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        TcButton("Connect wallet", onConnect)
        Text(
            "Home and Markets stay available without a wallet.",
            style = Tc.type.micro,
            color = Tc.colors.inkTertiary,
        )
    }
}

/** Geometry-matched skeleton for Portfolio. Mirrors the real layout so the wait reads as loading. */
@Composable
fun PortfolioSkeleton(modifier: Modifier = Modifier) = TcScreenBody(modifier) {
    TcCard {
        TcSkeleton(width = 150.dp, height = 11.dp)
        TcGap(12.dp)
        TcSkeleton(width = 210.dp, height = 34.dp)
        TcGap(12.dp)
        TcSkeleton(width = 180.dp, height = 12.dp)
        TcGap(12.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { TcSkeleton(modifier = Modifier.weight(1f), height = 62.dp, shape = RoundedCornerShape(8.dp)) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { TcSkeleton(modifier = Modifier.weight(1f), height = 34.dp, shape = RoundedCornerShape(50)) }
    }
    TcSkeleton(height = 84.dp, shape = RoundedCornerShape(Tc.dimens.radiusCard))
    TcCard {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            TcSkeleton(width = 140.dp, height = 14.dp)
            TcSkeleton(width = 96.dp, height = 11.dp)
        }
        TcGap(12.dp)
        TcSkeleton(height = 88.dp, shape = RoundedCornerShape(10.dp))
        TcGap(12.dp)
        TcSkeleton(height = 88.dp, shape = RoundedCornerShape(10.dp))
    }
}

/** Reputation before an SBT exists. */
@Composable
fun NoSbtYet(modifier: Modifier = Modifier, onMint: () -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 40.dp).padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(
            Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(BorderStroke(2.dp, Tc.colors.brand.copy(alpha = 0.4f)), RoundedCornerShape(20.dp)),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("—", style = Tc.type.hero, color = Tc.colors.brand.copy(alpha = 0.35f))
            Text("SCORE", style = Tc.type.microLabel, color = Tc.colors.brand.copy(alpha = 0.5f))
        }
        Text("No reputation token yet", style = Tc.type.sectionTitle, color = Tc.colors.ink)
        Text(
            "Mint your SBT to start earning a credit line. It takes a 50 USDC stake.",
            style = Tc.type.body,
            color = Tc.colors.inkSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        TcButton("Mint SBT", onMint)
    }
}

/** Total failure with no cached data to fall back on. */
@Composable
fun NetworkError(modifier: Modifier = Modifier, onRetry: () -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 40.dp).padding(top = 88.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(50)).background(Tc.colors.surface),
            contentAlignment = Alignment.Center,
        ) { Text("⚠", style = Tc.type.gaugeValue, color = Tc.colors.inkTertiary) }
        Text("Can't reach TraceCredit", style = Tc.type.sectionTitle, color = Tc.colors.ink)
        Text(
            "Check your connection and try again.",
            style = Tc.type.body,
            color = Tc.colors.inkSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        TcOutlineButton("Retry", onRetry)
    }
}

/**
 * Frozen SBT — borrowing disabled.
 *
 * The credit figures stay visible but dimmed rather than hidden: the user still needs to see their
 * position, they just cannot act on it.
 */
@Composable
fun FrozenSbtBanner(modifier: Modifier = Modifier) {
    TcAlertBanner(
        title = "Your SBT is frozen",
        body = "Borrowing is disabled while your token is frozen. Contact the guardian set to restore access.",
        tone = TcTone.DANGER,
        modifier = modifier,
    )
}

/** Offline strip — shown above stale cached data rather than blanking the screen. */
@Composable
fun OfflineBar(modifier: Modifier = Modifier) =
    TcSystemBar("Offline — showing last known data", TcTone.WARNING, modifier)

/** Wrong chain — the wallet is connected but on the wrong network. */
@Composable
fun WrongNetworkBar(modifier: Modifier = Modifier, onSwitch: () -> Unit = {}) =
    TcSystemBar(
        message = "You're on Ethereum. TraceCredit runs on Base.",
        tone = TcTone.WARNING,
        modifier = modifier,
        action = {
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(Tc.colors.warning)
                    .padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
                Text("Switch network", style = Tc.type.chip, color = Tc.colors.card)
            }
        },
    )
