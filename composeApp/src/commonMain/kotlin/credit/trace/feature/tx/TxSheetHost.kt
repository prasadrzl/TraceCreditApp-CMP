package credit.trace.feature.tx

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * Single host for the transaction sheet.
 *
 * Ports the shape of `tx-modal-provider.tsx`: every CTA writes to one place rather than each
 * screen owning a dialog. The scrim ignores taps while a transaction is in flight — the user is
 * away in their wallet and dismissing would strand a pending signature.
 */
@Composable
fun TxSheetHost(
    state: MutableState<TxSheetState?>,
    viewModel: TxViewModel = koinViewModel(),
) {
    val fromWallet by viewModel.sheet.collectAsStateWithLifecycle()
    val current = fromWallet ?: state.value ?: return
    val dismissable = current !is TxSheetState.Pending

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x80141311))
            .then(
                if (dismissable) Modifier.clickable { state.value = null; viewModel.dismiss() }
                else Modifier,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        TxSheet(
            state = current,
            onConfirm = { state.value = null; viewModel.confirm(current) },
            onDismiss = { state.value = null; viewModel.dismiss() },
        )
    }
}

/** Convenience holder so `App` can create the state in one line. */
@Composable
fun rememberTxSheetState() = remember { mutableStateOf<TxSheetState?>(null) }
