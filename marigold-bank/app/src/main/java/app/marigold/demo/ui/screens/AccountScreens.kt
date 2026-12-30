package app.marigold.demo.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.BankState
import app.marigold.demo.data.Dates
import app.marigold.demo.data.Direction
import app.marigold.demo.data.Money
import app.marigold.demo.data.Transaction
import app.marigold.demo.ui.components.Amount
import app.marigold.demo.ui.components.DuoIcon
import app.marigold.demo.ui.components.ListRow
import app.marigold.demo.ui.components.Page
import app.marigold.demo.ui.components.Panel
import app.marigold.demo.ui.components.PillButton
import app.marigold.demo.ui.components.SectionTitle
import app.marigold.demo.ui.components.Segments
import app.marigold.demo.ui.components.TransactionRow
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.Send

@Composable
fun AccountsScreen(state: BankState, repo: BankRepository, onAccount: (String) -> Unit, onPreview: (String) -> Unit) {
    Page("My accounts", null) {
        Panel {
            Text("Total savings", color = Palette.InkSoft, style = MaterialTheme.typography.bodyLarge)
            Amount(state.totalPaise)
            UpdatedAt(state, repo)
        }
        Panel(color = Palette.Coral) {
            Text("${state.accounts.size} savings accounts", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(Space.md))
            state.accounts.forEachIndexed { i, a ->
                if (i > 0) Spacer(Modifier.height(Space.sm))
                Panel(onClick = { onAccount(a.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${a.name}\n••${a.last4}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Amount(a.balancePaise, style = MaterialTheme.typography.titleMedium)
                        Icon(Lucide.ChevronRight, null, tint = Palette.InkSoft)
                    }
                }
            }
        }
        Panel(color = Palette.Lilac, onClick = { onPreview("Fixed deposit") }) {
            ListRow("Fixed deposit", "Lock in a rate for 1 to 5 years", null, { DuoIcon(Lucide.PiggyBank, "₹") }) {
                Icon(Lucide.ChevronRight, null, tint = Palette.Navy)
            }
        }
    }
}

@Composable
fun AccountScreen(
    state: BankState,
    id: String,
    repo: BankRepository,
    onBack: () -> Unit,
    onStatement: () -> Unit,
    onTransfer: () -> Unit,
    onReceipt: (String) -> Unit,
) {
    val account = state.account(id) ?: return
    Page(account.name, onBack) {
        Panel {
            Text("Savings account ••${account.last4}", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(Space.sm))
            Text("Available balance", color = Palette.InkSoft, style = MaterialTheme.typography.bodyMedium)
            Amount(account.balancePaise)
            UpdatedAt(state, repo)
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PillButton("Statement", onStatement, Modifier.weight(1f), Lucide.ReceiptText)
                PillButton("Transfer", onTransfer, Modifier.weight(1f), Lucide.Send, filled = true)
            }
        }
        Panel {
            SectionTitle("Latest activity", "See all", onStatement)
            state.statement(id).take(4).forEach { t ->
                TransactionRow(t, Dates.day(t.timestamp, repo.now(), repo.zone)) { onReceipt(t.id) }
            }
        }
    }
}

@Composable
fun StatementScreen(state: BankState, id: String, repo: BankRepository, onBack: () -> Unit, onReceipt: (String) -> Unit) {
    val account = state.account(id) ?: return
    var hidden by rememberSaveable { mutableStateOf(true) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val all = state.statement(id)
    val lastTen = all.take(10)
    val shown = when (filter) {
        1 -> all.filter { it.direction == Direction.CREDIT }
        2 -> all.filter { it.direction == Direction.DEBIT }
        else -> all
    }.groupBy { Dates.day(it.timestamp, repo.now(), repo.zone) }

    Page("Mini statement", onBack, scroll = false) {
        LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            item {
                Panel {
                    Text("${account.name} ••${account.last4}", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Amount(account.balancePaise, Modifier.weight(1f), hidden = hidden)
                        IconButton({ hidden = !hidden }) {
                            Icon(if (hidden) Lucide.Eye else Lucide.EyeOff, if (hidden) "Show balance" else "Hide balance", tint = Palette.Navy)
                        }
                    }
                }
            }
            item { FlowChart(lastTen) }
            item { Segments(listOf("All", "Money in", "Money out"), filter) { filter = it } }
            if (shown.isEmpty()) {
                item {
                    Text(
                        "Nothing here yet.",
                        Modifier.padding(vertical = Space.xl),
                        color = Palette.InkSoft,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            shown.forEach { (day, rows) ->
                item(day) {
                    Text(
                        day,
                        Modifier.padding(top = Space.sm),
                        color = Palette.InkSoft,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                items(rows, { it.id }) { t ->
                    TransactionRow(t, "${t.detail} · ${Dates.time(t.timestamp, repo.zone)}") { onReceipt(t.id) }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(Space.lg)) }
        }
    }
}

/** One bar per transaction, newest on top: money out to the left, money in to the right. */
@Composable
private fun FlowChart(rows: List<Transaction>) {
    val credit = rows.filter { it.direction == Direction.CREDIT }.sumOf { it.amountPaise }
    val debit = rows.filter { it.direction == Direction.DEBIT }.sumOf { it.amountPaise }
    Panel {
        Text("Last ${rows.size} transactions", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Space.md))
        Canvas(
            Modifier.fillMaxWidth().height((rows.size * 12).dp).semantics {
                contentDescription = "Money out ${Money.format(debit)}, money in ${Money.format(credit)}"
            },
        ) {
            val largest = rows.maxOfOrNull { it.amountPaise } ?: return@Canvas
            val step = size.height / rows.size
            val bar = 6.dp.toPx()
            val mid = size.width / 2
            rows.forEachIndexed { i, t ->
                val length = (mid * t.amountPaise / largest).coerceAtLeast(2.dp.toPx())
                val isCredit = t.direction == Direction.CREDIT
                drawRoundRect(
                    if (isCredit) Palette.Credit else Palette.Debit,
                    Offset(if (isCredit) mid + 1.dp.toPx() else mid - 1.dp.toPx() - length, step * i + (step - bar) / 2),
                    Size(length, bar),
                    CornerRadius(2.dp.toPx()),
                )
            }
            drawLine(Palette.InkSoft, Offset(mid, 0f), Offset(mid, size.height), 1.dp.toPx())
        }
        Spacer(Modifier.height(Space.md))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text("Out ${Money.format(debit)}", color = Palette.Debit, style = MaterialTheme.typography.labelLarge)
            Text("In ${Money.format(credit)}", color = Palette.Credit, style = MaterialTheme.typography.labelLarge)
        }
    }
}
