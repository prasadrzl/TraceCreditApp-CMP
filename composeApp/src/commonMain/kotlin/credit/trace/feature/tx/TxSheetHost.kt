package credit.trace.feature.tx

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Single host for the transaction sheet, driven entirely by [TxViewModel].
 *
 * The scrim ignores taps while a transaction is in flight — the user is away in their wallet
 * and dismissing would strand a pending signature.
 */
@Composable
fun TxSheetHost(viewModel: TxViewModel) {
    val current by viewModel.sheet.collectAsStateWithLifecycle()
    val state = current ?: return
    val dismissable = state !is TxSheetState.Pending

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x80141311))
            .then(if (dismissable) Modifier.clickable { viewModel.dismiss() } else Modifier),
        contentAlignment = Alignment.BottomCenter,
    ) {
        TxSheet(
            state = state,
            onConfirm = { viewModel.confirm(state) },
            onDismiss = { viewModel.dismiss() },
        )
    }
}
