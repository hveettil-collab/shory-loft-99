package app.marigold.demo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.BankState
import app.marigold.demo.data.Dates
import app.marigold.demo.ui.components.ActionTile
import app.marigold.demo.ui.components.Amount
import app.marigold.demo.ui.components.Avatar
import app.marigold.demo.ui.components.DuoIcon
import app.marigold.demo.ui.components.ListRow
import app.marigold.demo.ui.components.Logo
import app.marigold.demo.ui.components.Panel
import app.marigold.demo.ui.components.PillButton
import app.marigold.demo.ui.components.SectionTitle
import app.marigold.demo.ui.components.Segments
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.HandCoins
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.QrCode
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.Smartphone
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.UserRound
import com.composables.icons.lucide.UserRoundPlus
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Wallet
import com.composables.icons.lucide.Zap

@Composable
fun HomeScreen(
    state: BankState,
    repo: BankRepository,
    onAccounts: () -> Unit,
    onAccount: (String) -> Unit,
    onHub: () -> Unit,
    onAddPayee: () -> Unit,
    onProfile: () -> Unit,
    onTransfer: (String) -> Unit,
    onPreview: (String) -> Unit,
) {
    var hidden by rememberSaveable { mutableStateOf(true) }
    var segment by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().background(Palette.Page).verticalScroll(rememberScrollState())) {
        BalanceHeader(state, repo, hidden, { hidden = !hidden }, onAccounts, onAddPayee, onProfile)
        Column(Modifier.padding(Space.lg), Arrangement.spacedBy(Space.lg)) {
            // Sending money is the most common job, so it comes before any promotion.
            Panel {
                SectionTitle("Send money", "View all", onHub)
                Row(Modifier.fillMaxWidth()) {
                    ActionTile(Lucide.Smartphone, "To mobile", "₹") { onTransfer(MODE_MOBILE) }
                    ActionTile(Lucide.Wallet, "To bank account", "₹") { onTransfer(MODE_QUICK) }
                    ActionTile(Lucide.Users, "To payee", "₹") { onHub() }
                    ActionTile(Lucide.UserRound, "To self", "↓") { onTransfer(MODE_SELF) }
                }
            }
            Segments(listOf("Accounts", "Invest", "Borrow", "Shop"), segment) { segment = it }
            Panel {
                when (segment) {
                    0 -> state.accounts.forEachIndexed { i, a ->
                        if (i > 0) HorizontalDivider(color = Palette.Line)
                        ListRow(a.name, "••${a.last4}", { onAccount(a.id) }, { DuoIcon(Lucide.PiggyBank) }) {
                            Amount(a.balancePaise, style = MaterialTheme.typography.titleSmall, hidden = hidden)
                        }
                    }
                    1 -> Offer(Lucide.TrendingUp, "Investments", "Start a monthly plan from ₹500") { onPreview("Investments") }
                    2 -> Offer(Lucide.HandCoins, "Loans", "See what you could borrow") { onPreview("Loans") }
                    else -> Offer(Lucide.ShoppingBag, "Offers", "Rewards from partner shops") { onPreview("Offers") }
                }
            }
            Panel {
                SectionTitle("Pay and recharge")
                Row(Modifier.fillMaxWidth()) {
                    ActionTile(Lucide.QrCode, "Scan QR") { onPreview("Scan QR") }
                    ActionTile(Lucide.Smartphone, "Mobile recharge") { onPreview("Mobile recharge") }
                    ActionTile(Lucide.Zap, "Electricity") { onPreview("Electricity") }
                    ActionTile(Lucide.ReceiptText, "Other bills") { onPreview("Bills") }
                }
            }
        }
    }
}

@Composable
private fun Offer(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String, onClick: () -> Unit) =
    ListRow(title, text, onClick, { DuoIcon(icon) }) { Icon(Lucide.ChevronRight, null, tint = Palette.InkSoft) }

@Composable
private fun BalanceHeader(
    state: BankState,
    repo: BankRepository,
    hidden: Boolean,
    onToggle: () -> Unit,
    onAccounts: () -> Unit,
    onAddPayee: () -> Unit,
    onProfile: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                // The peach area steps up on the right to make room for the second button.
                val high = size.height - 68.dp.toPx()
                val mid = size.width * .47f
                val run = 40.dp.toPx()
                val edge = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(mid - run, size.height)
                    cubicTo(mid, size.height, mid - run * .3f, high, mid + run, high)
                    lineTo(size.width, high)
                }
                val area = Path().apply {
                    addPath(edge)
                    lineTo(size.width, 0f)
                    lineTo(0f, 0f)
                    close()
                }
                drawPath(area, Palette.Header)
                drawPath(edge, Palette.Coral, style = Stroke(1.5.dp.toPx()))
            }
            .padding(horizontal = Space.lg)
            .padding(top = Space.md, bottom = Space.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(40.dp)
            Text(
                "Hello, ${state.customerName.substringBefore(' ')}",
                Modifier.weight(1f).padding(start = Space.md),
                style = MaterialTheme.typography.titleMedium,
            )
            Box(Modifier.clip(CircleShape).clickable(onClickLabel = "Open profile", role = Role.Button, onClick = onProfile)) {
                Avatar(state.customerName, 48.dp, Palette.Navy, Color.White)
            }
        }
        Spacer(Modifier.height(Space.lg))
        Text("Total balance", color = Palette.InkSoft, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Amount(state.totalPaise, Modifier.weight(1f), hidden = hidden)
            IconButton(onToggle) {
                Icon(if (hidden) Lucide.Eye else Lucide.EyeOff, if (hidden) "Show balance" else "Hide balance", tint = Palette.Navy)
            }
        }
        UpdatedAt(state, repo)
        Spacer(Modifier.height(Space.sm))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            PillButton("Accounts", onAccounts)
            PillButton("Add payee", onAddPayee, icon = Lucide.UserRoundPlus)
        }
    }
}

@Composable
fun UpdatedAt(state: BankState, repo: BankRepository) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "As of ${Dates.stamp(state.updatedAt, repo.zone)}",
            color = Palette.InkSoft,
            style = MaterialTheme.typography.bodyMedium,
        )
        IconButton(repo::refresh) {
            Icon(Lucide.RotateCw, "Refresh balance", Modifier.size(18.dp), tint = Palette.Navy)
        }
    }
}

private val tabs = listOf(
    Lucide.House to "Home",
    Lucide.Wallet to "Accounts",
    Lucide.ArrowLeftRight to "Transfer",
    Lucide.CreditCard to "Cards",
    Lucide.Ellipsis to "More",
)

/** Transfer is raised, but its bar is solid, so it never covers page content. */
@Composable
fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.background(Palette.Surface)) {
        HorizontalDivider(color = Palette.Line)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup(), verticalAlignment = Alignment.Bottom) {
            tabs.forEachIndexed { i, (icon, label) ->
                val on = i == selected
                val raised = i == 2
                Column(
                    Modifier
                        .weight(1f)
                        .selectable(on, role = Role.Tab) { onSelect(i) }
                        .padding(top = Space.sm, bottom = Space.sm),
                    Arrangement.spacedBy(Space.xs),
                    Alignment.CenterHorizontally,
                ) {
                    if (raised) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(Palette.Brand), Alignment.Center) {
                            Icon(icon, null, tint = Color.White)
                        }
                    } else {
                        Icon(icon, null, tint = if (on) Palette.Ember else Palette.InkSoft)
                    }
                    Text(
                        label,
                        color = if (on) Palette.Ember else Palette.InkSoft,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
