package app.marigold.demo.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.marigold.demo.data.PinResult
import app.marigold.demo.data.Session
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
import com.composables.icons.lucide.Delete
import com.composables.icons.lucide.Lucide
import kotlinx.coroutines.delay

/** PIN entry on a keypad whose digits are shuffled each time it opens or a PIN fails. */
@Composable
fun PinSheet(title: String, session: Session, now: () -> Long, onDismiss: () -> Unit, onSuccess: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var lockedUntil by remember { mutableStateOf<Long?>(null) }
    var round by remember { mutableIntStateOf(0) }
    val digits = remember(round) { ('0'..'9').shuffled() }

    LaunchedEffect(lockedUntil) {
        val until = lockedUntil ?: return@LaunchedEffect
        while (now() < until) {
            message = "Too many attempts. Try again in ${(until - now() + 999) / 1000}s"
            delay(500)
        }
        message = null
        lockedUntil = null
    }

    fun press(digit: Char) {
        if (lockedUntil != null || pin.length == Session.DEMO_PIN.length) return
        message = null
        pin += digit
        if (pin.length < Session.DEMO_PIN.length) return
        when (val result = session.tryPin(pin)) {
            PinResult.Ok -> onSuccess()
            is PinResult.Wrong -> {
                message = "Wrong PIN. ${result.attemptsLeft} ${if (result.attemptsLeft == 1) "try" else "tries"} left"
                pin = ""
                round++
            }
            is PinResult.Locked -> {
                pin = ""
                round++
                lockedUntil = result.until
            }
        }
    }

    BackHandler(onBack = onDismiss)
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Palette.Scrim)
                .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close", onClick = onDismiss),
        )
        Column(
            Modifier
                .background(Palette.Scrim)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Palette.Surface)
                .navigationBarsPadding()
                .padding(horizontal = Space.lg)
                .padding(top = Space.xl, bottom = Space.sm),
            Arrangement.spacedBy(Space.md),
            Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Row(
                Modifier.padding(vertical = Space.sm).semantics {
                    contentDescription = "${pin.length} of ${Session.DEMO_PIN.length} digits entered"
                },
                Arrangement.spacedBy(Space.lg),
            ) {
                repeat(Session.DEMO_PIN.length) { i ->
                    Box(
                        Modifier
                            .size(16.dp)
                            .border(1.5.dp, Palette.Navy, CircleShape)
                            .background(if (i < pin.length) Palette.Navy else Palette.Surface, CircleShape),
                    )
                }
            }
            Text(
                message ?: "Demo PIN: ${Session.DEMO_PIN}. Never enter a real PIN here.",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = if (message != null) Palette.Debit else Palette.InkSoft,
                style = MaterialTheme.typography.bodyMedium,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                digits.take(9).chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        row.forEach { d -> Key(Modifier.weight(1f), { press(d) }) { KeyText(d.toString()) } }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onDismiss, Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Text("Cancel", color = Palette.Navy, style = MaterialTheme.typography.labelLarge)
                    }
                    Key(Modifier.weight(1f), { press(digits[9]) }) { KeyText(digits[9].toString()) }
                    Key(Modifier.weight(1f), { pin = pin.dropLast(1) }) {
                        Icon(Lucide.Delete, "Delete digit", tint = Palette.Ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun Key(modifier: Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Palette.PeachSoft)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp),
        Alignment.Center,
    ) { content() }
}

@Composable
private fun KeyText(text: String) = Text(text, style = MaterialTheme.typography.headlineSmall)
