package com.prince.ghanaianteacherslessonaid.ads

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.prince.ghanaianteacherslessonaid.util.findActivity
import kotlinx.coroutines.launch

/** An action (share, print, save...) that only runs after the teacher has watched a rewarded ad. */
class AdGate(val actionName: String, val action: () -> Unit)

/**
 * The popup that tells the teacher an ad comes first. "Watch ad" plays it and runs the action when
 * it has been watched; if no ad can be shown at all, the action simply runs.
 */
@Composable
fun AdGateDialog(gate: AdGate?, onDismiss: () -> Unit) {
    if (gate == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember(gate) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Watch a short ad") },
        text = {
            Text(
                if (busy) "Getting the ad ready…"
                else "You will watch a short ad before \"${gate.actionName}\" works."
            )
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        val activity = context.findActivity()
                        val result = if (activity == null) RewardResult.Unavailable else Ads.playRewarded(activity)
                        when (result) {
                            RewardResult.Earned, RewardResult.Unavailable -> gate.action()
                            RewardResult.Skipped -> Toast.makeText(
                                context,
                                "Watch the whole ad to continue",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        onDismiss()
                    }
                }
            ) { Text("Watch ad") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } }
    )
}
