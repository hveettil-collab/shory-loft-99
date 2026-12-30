package app.marigold.demo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.marigold.demo.BuildConfig
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.Session
import app.marigold.demo.ui.components.ActionTile
import app.marigold.demo.ui.components.Amount
import app.marigold.demo.ui.components.Logo
import app.marigold.demo.ui.components.PinSheet
import app.marigold.demo.ui.components.PrimaryButton
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.CirclePlay
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Languages
import com.composables.icons.lucide.LockKeyhole
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.QrCode
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.ScanFace
import com.composables.icons.lucide.ShieldAlert
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.Smartphone
import com.composables.icons.lucide.Umbrella
import com.composables.icons.lucide.Zap
import kotlinx.coroutines.delay

private enum class Method(val label: String, val action: String, val icon: ImageVector) {
    BIOMETRICS("Biometrics", "Log in with biometrics", Lucide.ScanFace),
    PIN("PIN", "Log in with PIN", Lucide.LockKeyhole),

    /** Lets a reviewer straight in. There is deliberately no password field to type into. */
    EXPLORE("Explore", "Explore without a PIN", Lucide.CirclePlay),
}

private enum class PinPurpose { LOGIN, BALANCE }

@Composable
fun LoginScreen(repo: BankRepository, session: Session, onBiometric: (() -> Unit)?) {
    val state by repo.state.collectAsStateWithLifecycle()
    val methods = Method.entries.filter { it != Method.BIOMETRICS || onBiometric != null }
    var method by rememberSaveable { mutableStateOf(methods.first()) }
    var asking by rememberSaveable { mutableStateOf<PinPurpose?>(null) }
    var showBalance by remember { mutableStateOf(false) }
    var preview by rememberSaveable { mutableStateOf<String?>(null) }
    var aboutOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(showBalance) {
        if (showBalance) {
            delay(10_000)
            showBalance = false
        }
    }

    preview?.let { feature ->
        BackHandler { preview = null }
        PreviewScreen(feature) { preview = null }
        return
    }

    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Palette.Page)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .drawBehind { drawRays() },
                Arrangement.SpaceBetween,
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = Space.lg, top = Space.md),
                        Arrangement.SpaceBetween,
                        Alignment.CenterVertically,
                    ) {
                        Logo(48.dp)
                        LanguagePill()
                    }
                    Text("Welcome back", color = Palette.InkSoft, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        state.customerName.uppercase(),
                        Modifier.padding(horizontal = Space.lg, vertical = Space.xs),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    QuickBalance(state.totalPaise, showBalance) { asking = PinPurpose.BALANCE }
                }
                Banners(Modifier.padding(vertical = Space.md))
                LoginCard(
                    methods, method,
                    onSelect = {
                        method = it
                        if (it == Method.PIN) asking = PinPurpose.LOGIN
                    },
                    onScan = { preview = "Scan QR" },
                    onAbout = { aboutOpen = true },
                    onLogin = {
                        when (method) {
                            Method.BIOMETRICS -> onBiometric?.invoke()
                            Method.PIN -> asking = PinPurpose.LOGIN
                            Method.EXPLORE -> session.login()
                        }
                    },
                )
                Shortcuts { preview = it }
            }
        }
        asking?.let { purpose ->
            PinSheet(
                if (purpose == PinPurpose.LOGIN) "Enter login PIN" else "Enter PIN to see balance",
                session, repo::now, { asking = null },
            ) {
                asking = null
                if (purpose == PinPurpose.LOGIN) session.login() else showBalance = true
            }
        }
    }
    if (aboutOpen) {
        AlertDialog(
            onDismissRequest = { aboutOpen = false },
            title = { Text("About this demo") },
            text = { Text("Marigold is a fictional bank, and all the data is invented. The demo PIN is ${Session.DEMO_PIN}.") },
            confirmButton = { TextButton({ aboutOpen = false }) { Text("Got it") } },
        )
    }
}

/** Peach backdrop with soft diagonal light, fading into the page colour below the banner. */
private fun DrawScope.drawRays() {
    val h = 300.dp.toPx()
    drawRect(Palette.Header, size = Size(size.width, h))
    val ray = Color.White.copy(alpha = .28f)
    listOf(.05f to .16f, .42f to .10f, .78f to .2f).forEach { (x, w) ->
        drawPath(
            Path().apply {
                moveTo(size.width * (x + .3f), 0f)
                lineTo(size.width * (x + .3f + w), 0f)
                lineTo(size.width * (x - .3f + w), h)
                lineTo(size.width * (x - .3f), h)
                close()
            },
            ray,
        )
    }
    drawRect(Brush.verticalGradient(.45f to Palette.Page.copy(alpha = 0f), 1f to Palette.Page, endY = h), size = Size(size.width, h))
}

@Composable
private fun LanguagePill() {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(
            { open = true },
            Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
            color = Palette.Surface,
        ) {
            Row(
                Modifier.padding(horizontal = Space.lg, vertical = Space.md),
                Arrangement.spacedBy(Space.sm),
                Alignment.CenterVertically,
            ) {
                Icon(Lucide.Languages, "Language", Modifier.size(22.dp), tint = Palette.Navy)
                Text("En", style = MaterialTheme.typography.labelLarge)
                Icon(Lucide.ChevronDown, null, Modifier.size(18.dp), tint = Palette.InkSoft)
            }
        }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem({ Text("English") }, { open = false })
            DropdownMenuItem({ Text("Hindi (not in demo)") }, {}, enabled = false)
        }
    }
}

@Composable
private fun QuickBalance(totalPaise: Long, shown: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(top = Space.sm)
            .clip(CircleShape)
            .border(1.5.dp, Palette.Navy, CircleShape)
            .clickable(enabled = !shown, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = Space.xl),
        Arrangement.spacedBy(Space.sm),
        Alignment.CenterVertically,
    ) {
        if (shown) {
            Amount(totalPaise, style = MaterialTheme.typography.titleMedium)
        } else {
            Text("Quick view balance", color = Palette.Navy, style = MaterialTheme.typography.labelLarge)
            Icon(Lucide.ChevronRight, null, Modifier.size(20.dp), tint = Palette.Navy)
        }
    }
}

private class Banner(val icon: ImageVector, val title: String, val text: String, val color: Color)

private val banners = listOf(
    Banner(Lucide.ShieldAlert, "Dial 1930", "India's helpline for online financial fraud", Palette.Sky),
    Banner(Lucide.ShieldCheck, "Keep your PIN private", "A real bank never asks for it by phone", Palette.Lilac),
    Banner(Lucide.PiggyBank, "Keep something in reserve", "Move money to your Reserve Current", Palette.Coral),
)

@Composable
private fun Banners(modifier: Modifier) {
    val pager = rememberPagerState { banners.size }
    LaunchedEffect(pager.settledPage) {
        delay(4_000)
        pager.animateScrollToPage((pager.settledPage + 1) % banners.size)
    }
    Column(modifier, Arrangement.spacedBy(Space.md), Alignment.CenterHorizontally) {
        HorizontalPager(pager, pageSpacing = Space.lg) { i ->
            val b = banners[i]
            Row(
                Modifier
                    .padding(horizontal = Space.lg)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(b.color)
                    .heightIn(min = 88.dp)
                    .padding(horizontal = Space.lg, vertical = Space.md),
                Arrangement.spacedBy(Space.lg),
                Alignment.CenterVertically,
            ) {
                Box(Modifier.size(56.dp).background(Palette.Surface, CircleShape), Alignment.Center) {
                    Icon(b.icon, null, Modifier.size(30.dp), tint = Palette.Navy)
                }
                Column {
                    Text(b.title, style = MaterialTheme.typography.titleMedium)
                    Text(b.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            banners.indices.forEach { i ->
                val on = i == pager.currentPage
                Box(
                    Modifier
                        .height(6.dp)
                        .width(if (on) 28.dp else 10.dp)
                        .background(if (on) Palette.Navy else Palette.Coral, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun AboutTab(modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
            .background(Palette.Brand)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.md, vertical = Space.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Lucide.Info, null, Modifier.size(20.dp), tint = Color.White)
        Text("About", color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

private val cardTop = 68.dp // How far the QR button rises above the card.
private val dipDepth = 32.dp
private val dipHalf = 72.dp

/** Appends the dip that cradles the QR button. Assumes the path is at the dip's left edge. */
private fun Path.dip(mid: Float, d: Density) = with(d) {
    val half = dipHalf.toPx()
    val depth = dipDepth.toPx()
    cubicTo(mid - half * .55f, 0f, mid - half * .6f, depth, mid, depth)
    cubicTo(mid + half * .6f, depth, mid + half * .55f, 0f, mid + half, 0f)
}

private object NotchedCard : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { 24.dp.toPx() }
        val half = with(density) { dipHalf.toPx() }
        val mid = size.width / 2
        return Outline.Generic(
            Path().apply {
                moveTo(0f, r)
                quadraticTo(0f, 0f, r, 0f)
                lineTo(mid - half, 0f)
                dip(mid, density)
                lineTo(size.width - r, 0f)
                quadraticTo(size.width, 0f, size.width, r)
                lineTo(size.width, size.height - r)
                quadraticTo(size.width, size.height, size.width - r, size.height)
                lineTo(r, size.height)
                quadraticTo(0f, size.height, 0f, size.height - r)
                close()
            },
        )
    }
}

@Composable
private fun LoginCard(
    methods: List<Method>,
    selected: Method,
    onSelect: (Method) -> Unit,
    onScan: () -> Unit,
    onAbout: () -> Unit,
    onLogin: () -> Unit,
) {
    Box(Modifier.fillMaxWidth(), Alignment.TopCenter) {
        AboutTab(Modifier.align(Alignment.TopEnd), onAbout)
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = Space.lg).padding(top = cardTop),
            shape = NotchedCard,
            color = Palette.Surface,
            shadowElevation = 6.dp,
        ) {
            Column(
                Modifier
                    .drawBehind {
                        val mid = size.width / 2
                        val half = dipHalf.toPx()
                        val tail = 16.dp.toPx()
                        val line = Path().apply {
                            moveTo(mid - half - tail, 0f)
                            lineTo(mid - half, 0f)
                            dip(mid, this@drawBehind)
                            lineTo(mid + half + tail, 0f)
                        }
                        drawPath(line, Palette.Ember, style = Stroke(3.dp.toPx()))
                    }
                    .padding(horizontal = Space.lg)
                    .padding(top = dipDepth + Space.md, bottom = Space.lg),
                Arrangement.spacedBy(Space.md),
            ) {
                Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                    methods.forEachIndexed { i, m ->
                        if (i > 0) VerticalDivider(Modifier.height(40.dp), color = Palette.Line)
                        MethodTab(m, m == selected) { onSelect(m) }
                    }
                }
                PrimaryButton(selected.action, onLogin)
            }
        }
        Surface(
            onScan,
            Modifier.size(88.dp),
            shape = CircleShape,
            color = Palette.Surface,
            shadowElevation = 6.dp,
        ) {
            Column(Modifier, Arrangement.spacedBy(Space.xs, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Icon(Lucide.QrCode, null, Modifier.size(32.dp), tint = Palette.Ember)
                Text("Scan QR", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun RowScope.MethodTab(method: Method, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.medium)
            .selectable(on, role = Role.Tab, onClick = onClick)
            .padding(vertical = Space.sm),
        Arrangement.spacedBy(Space.sm),
        Alignment.CenterHorizontally,
    ) {
        Icon(method.icon, null, Modifier.size(34.dp), tint = if (on) Palette.Ember else Palette.InkSoft)
        Text(
            method.label,
            color = if (on) Palette.Ink else Palette.InkSoft,
            style = if (on) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun Shortcuts(onOpen: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton({ expanded = !expanded }) {
            Icon(
                if (expanded) Lucide.ChevronDown else Lucide.ChevronUp,
                if (expanded) "Show fewer shortcuts" else "Show more shortcuts",
                tint = Palette.InkSoft,
            )
        }
        Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Palette.Surface,
            shadowElevation = 6.dp,
        ) {
            Column(
                Modifier.navigationBarsPadding().padding(horizontal = Space.lg).padding(top = Space.md, bottom = Space.sm),
                Arrangement.spacedBy(Space.xs),
                Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth()) {
                    ActionTile(Lucide.Umbrella, "Accident cover", "✓") { onOpen("Accident cover") }
                    ActionTile(Lucide.HeartPulse, "Life cover", "✓") { onOpen("Life cover") }
                    ActionTile(Lucide.Smartphone, "Mobile recharge", "₹") { onOpen("Mobile recharge") }
                }
                if (expanded) {
                    Row(Modifier.fillMaxWidth()) {
                        ActionTile(Lucide.Zap, "Electricity") { onOpen("Electricity") }
                        ActionTile(Lucide.ReceiptText, "Other bills") { onOpen("Bills") }
                        ActionTile(Lucide.ShoppingBag, "Offers") { onOpen("Offers") }
                    }
                }
                Text(
                    "v${BuildConfig.VERSION_NAME} · Marigold Bank is fictional",
                    color = Palette.InkSoft,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
