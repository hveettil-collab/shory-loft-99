package app.marigold.demo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marigold.demo.data.Direction
import app.marigold.demo.data.Money
import app.marigold.demo.data.Transaction
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Lucide

/** Always on screen, above every page and overlay. */
@Composable
fun DemoStrip() {
    Text(
        "DEMO · Not a real bank",
        Modifier
            .fillMaxWidth()
            .background(Palette.Navy)
            .statusBarsPadding()
            .padding(vertical = Space.xs),
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        textAlign = TextAlign.Center,
    )
}

/** One upright petal of a flower with radius [r] centred on [c]. */
fun petalPath(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y - r * .3f)
    cubicTo(c.x - r * .3f, c.y - r * .5f, c.x - r * .3f, c.y - r * .85f, c.x, c.y - r)
    cubicTo(c.x + r * .3f, c.y - r * .85f, c.x + r * .3f, c.y - r * .5f, c.x, c.y - r * .3f)
    close()
}

/** The brand mark: a white marigold on an orange tile, the same as the app icon. */
@Composable
fun Logo(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        drawRoundRect(Brush.verticalGradient(Palette.TileColors), cornerRadius = CornerRadius(this.size.width * .24f))
        val petal = petalPath(center, this.size.width * .36f)
        repeat(8) { i -> rotate(i * 45f, center) { drawPath(petal, Color.White) } }
    }
}

/** A page below the home level: back button, centred title, scrolling content. */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)?,
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Palette.Page).imePadding()) {
        Box(
            Modifier.fillMaxWidth().background(Palette.Header).heightIn(min = 60.dp).padding(horizontal = Space.xs),
            Alignment.CenterStart,
        ) {
            if (onBack != null) {
                IconButton(onBack) { Icon(Lucide.ArrowLeft, "Back", tint = Palette.Navy) }
            }
            Text(
                title,
                Modifier.fillMaxWidth().padding(horizontal = 48.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .then(if (scroll) Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding() else Modifier)
                .padding(horizontal = Space.lg)
                .padding(top = Space.lg, bottom = if (scroll) Space.lg else 0.dp),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
            content = content,
        )
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = Palette.Surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body = @Composable { Column(Modifier.padding(Space.lg), content = content) }
    val shape = MaterialTheme.shapes.medium
    val border = if (color == Palette.Surface) BorderStroke(1.dp, Palette.Line) else null
    val fill = modifier.fillMaxWidth()
    if (onClick == null) Surface(fill, shape, color, border = border, content = body)
    else Surface(onClick, fill, shape = shape, color = color, border = border, content = body)
}

@Composable
fun SectionTitle(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        if (action != null) LinkButton(action, onAction)
    }
}

@Composable
fun LinkButton(text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(start = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = Palette.Navy, style = MaterialTheme.typography.labelLarge)
        Icon(Lucide.ChevronRight, null, Modifier.size(18.dp), tint = Palette.Navy)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Palette.Brand)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = Space.lg),
        Alignment.Center,
    ) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = false,
) {
    val ink = if (filled) Color.White else Palette.Ink
    Surface(
        onClick,
        modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (filled) Palette.Navy else Palette.Surface,
        border = if (filled) null else BorderStroke(1.dp, Palette.Line),
    ) {
        Row(
            Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
            Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally),
            Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, Modifier.size(20.dp), tint = if (filled) Color.White else Palette.Ember)
            }
            Text(text, color = ink, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Navy line icon with a small orange rupee or badge, the app's icon style. */
@Composable
fun DuoIcon(icon: ImageVector, badge: String? = null) {
    Box(Modifier.size(40.dp), Alignment.Center) {
        Icon(icon, null, Modifier.size(28.dp), tint = Palette.Navy)
        if (badge != null) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape).background(Palette.Ember),
                Alignment.Center,
            ) {
                Text(badge, color = Color.White, style = TextStyle(fontSize = 11.sp, lineHeight = 12.sp))
            }
        }
    }
}

@Composable
fun RowScope.ActionTile(icon: ImageVector, label: String, badge: String? = null, onClick: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Space.sm, horizontal = 2.dp),
        Arrangement.spacedBy(Space.sm),
        Alignment.CenterHorizontally,
    ) {
        DuoIcon(icon, badge)
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

/** Pill-shaped tabs. */
@Composable
fun Segments(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(Palette.PeachSoft).selectableGroup(),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (on) Palette.Brand else SolidColor(Color.Transparent))
                    .selectable(on, role = Role.Tab) { onSelect(i) }
                    .heightIn(min = 48.dp),
                Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (on) Color.White else Palette.Ink,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** Large rupees, small paise. Hidden amounts show dots of a fixed length, so they leak nothing. */
@Composable
fun Amount(
    paise: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displaySmall,
    hidden: Boolean = false,
    prefix: String = "",
    color: Color = Palette.Ink,
) {
    val (rupees, rest) = Money.parts(paise)
    Text(
        buildAnnotatedString {
            append(prefix)
            append("₹")
            if (hidden) append(" ••••••") else {
                append(rupees)
                withStyle(SpanStyle(fontSize = style.fontSize * .65f)) { append(".$rest") }
            }
        },
        modifier,
        color = color,
        style = style,
        maxLines = 1,
    )
}

@Composable
fun Avatar(name: String, size: Dp = 44.dp, color: Color = Palette.PeachSoft, ink: Color = Palette.Ember) {
    val initials = name.split(" ").filter { it.firstOrNull()?.isLetter() == true }.take(2).joinToString("") { it.take(1) }.uppercase()
    Box(Modifier.size(size).clip(CircleShape).background(color), Alignment.Center) {
        Text(initials, color = ink, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun TransactionRow(t: Transaction, subtitle: String, onClick: () -> Unit) {
    val credit = t.direction == Direction.CREDIT
    val color = if (credit) Palette.Credit else Palette.Ink
    ListRow(t.title, subtitle, onClick, leading = { Avatar(t.title) }) {
        Amount(t.amountPaise, style = MaterialTheme.typography.titleSmall, prefix = if (credit) "+" else "−", color = color)
        Icon(
            if (credit) Lucide.ArrowDownLeft else Lucide.ArrowUpRight,
            if (credit) "Credit" else "Debit",
            Modifier.padding(start = Space.xs).size(16.dp),
            tint = if (credit) Palette.Credit else Palette.Debit,
        )
    }
}

@Composable
fun ListRow(
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    leading: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 60.dp)
            .padding(vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Column(Modifier.weight(1f).padding(horizontal = Space.md)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) {
                Text(subtitle, color = Palette.InkSoft, style = MaterialTheme.typography.bodySmall)
            }
        }
        trailing()
    }
}

@Composable
fun ErrorNote(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.CircleAlert, null, Modifier.size(18.dp), tint = Palette.Debit)
        Spacer(Modifier.size(Space.sm))
        Text(text, color = Palette.Debit, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = Space.sm), Arrangement.spacedBy(Space.lg)) {
        Text(label, Modifier.weight(.8f), color = Palette.InkSoft, style = MaterialTheme.typography.bodyMedium)
        Text(value, Modifier.weight(1.2f), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End)
    }
}
