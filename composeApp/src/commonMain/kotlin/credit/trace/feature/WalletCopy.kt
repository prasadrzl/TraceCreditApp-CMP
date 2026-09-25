package credit.trace.feature

import androidx.compose.runtime.Composable
import credit.trace.resources.*
import credit.trace.wallet.WalletError
import org.jetbrains.compose.resources.stringResource

/** Plain language, never a raw revert string — the reason has to say what to do next. */
@Composable
fun WalletError.readable(): String = when (this) {
    WalletError.NotConfigured -> stringResource(Res.string.wallet_error_not_configured)
    WalletError.UserRejected -> stringResource(Res.string.wallet_error_rejected)
    WalletError.NoWalletInstalled -> stringResource(Res.string.wallet_error_not_installed)
    WalletError.SessionExpired -> stringResource(Res.string.wallet_error_session_expired)
    is WalletError.WrongChain -> stringResource(Res.string.wallet_error_wrong_chain)
    WalletError.InsufficientGas -> stringResource(Res.string.wallet_error_gas)
    is WalletError.Reverted -> reason ?: stringResource(Res.string.wallet_error_reverted)
    is WalletError.Unknown -> stringResource(Res.string.wallet_error_unknown)
}
