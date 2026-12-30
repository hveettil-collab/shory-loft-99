package app.marigold.demo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.marigold.demo.data.BankState
import app.marigold.demo.data.Dates
import app.marigold.demo.data.Direction
import app.marigold.demo.data.Money
import app.marigold.demo.ui.components.Amount
import app.marigold.demo.ui.components.Avatar
import app.marigold.demo.ui.components.DetailLine
import app.marigold.demo.ui.components.DuoIcon
import app.marigold.demo.ui.components.ListRow
import app.marigold.demo.ui.components.Logo
import app.marigold.demo.ui.components.Page
import app.marigold.demo.ui.components.Panel
import app.marigold.demo.ui.components.PrimaryButton
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.TrendingUp
import java.time.ZoneId

/** Marked as a demo inside the card itself, so a cropped screenshot still says so. */
@Composable
fun ReceiptScreen(state: BankState, id: String, fresh: Boolean, zone: ZoneId, onBack: () -> Unit) {
    val t = state.transactions.firstOrNull { it.id == id } ?: return
    val account = state.account(t.accountId) ?: return
    val credit = t.direction == Direction.CREDIT
    Page(if (fresh) "Transfer complete" else "Transaction details", onBack) {
        Panel {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.sm), Alignment.CenterHorizontally) {
                Text(
                    "DEMO RECEIPT · NO MONEY MOVED",
                    Modifier.background(Palette.Navy, CircleShape).padding(horizontal = Space.md, vertical = Space.xs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(Modifier.height(Space.xs))
                if (fresh) {
                    Box(Modifier.size(56.dp).background(Palette.Credit, CircleShape), Alignment.Center) {
                        Icon(Lucide.Check, null, tint = Color.White)
                    }
                } else {
                    Avatar(t.title, 56.dp)
                }
                Text(
                    "${if (credit) "From" else "To"} ${t.title}",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Amount(t.amountPaise, prefix = if (credit) "+" else "", color = if (credit) Palette.Credit else Palette.Ink)
            }
            Spacer(Modifier.height(Space.lg))
            HorizontalDivider(color = Palette.Line)
            Spacer(Modifier.height(Space.sm))
            DetailLine("Type", t.detail)
            DetailLine("Date", Dates.stamp(t.timestamp, zone))
            DetailLine(if (credit) "Into" else "From", "${account.name} ••${account.last4}")
            DetailLine("Balance after", Money.format(t.balanceAfterPaise))
            DetailLine("Reference", t.id)
            if (t.note.isNotEmpty()) DetailLine("Note", t.note)
        }
        if (fresh) PrimaryButton("Done", onBack)
    }
}

@Composable
fun MoreScreen(state: BankState, onReset: () -> Unit, onLogout: () -> Unit, onPreview: (String) -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    Page("More", null) {
        Panel {
            ListRow(state.customerName, "Invented customer", null, { Avatar(state.customerName, 48.dp, Palette.Navy, Color.White) })
        }
        Panel {
            ListRow("Cards", "Preview", { onPreview("Cards") }, { DuoIcon(Lucide.CreditCard) })
            ListRow("Investments", "Preview", { onPreview("Investments") }, { DuoIcon(Lucide.TrendingUp) })
        }
        Panel {
            ListRow("Reset demo data", "Restore the starting balances and payees", { confirming = true }, { DuoIcon(Lucide.RefreshCw) })
            ListRow("Log out", null, onLogout, { DuoIcon(Lucide.LogOut) })
        }
        Text(
            "Marigold Bank is fictional. This portfolio app works offline and has no internet access. " +
                "It isn't connected to any bank.",
            color = Palette.InkSoft,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Reset demo data?") },
            text = { Text("Transfers and payees you added will be removed.") },
            confirmButton = { TextButton({ onReset(); confirming = false }) { Text("Reset") } },
            dismissButton = { TextButton({ confirming = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun PreviewScreen(feature: String, onBack: () -> Unit) {
    Page(feature, onBack) {
        Column(
            Modifier.fillMaxWidth().padding(top = Space.xxl),
            Arrangement.spacedBy(Space.lg),
            Alignment.CenterHorizontally,
        ) {
            Logo(88.dp)
            Text("Not part of this demo", style = MaterialTheme.typography.titleLarge)
            Text(
                "Accounts, statements and transfers all work. This screen is a placeholder.",
                color = Palette.InkSoft,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}
