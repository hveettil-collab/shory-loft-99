package app.marigold.demo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.marigold.demo.data.Account
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.BankState
import app.marigold.demo.data.Dates
import app.marigold.demo.data.Direction
import app.marigold.demo.data.Money
import app.marigold.demo.data.PayeeRules
import app.marigold.demo.data.ScheduleStatus
import app.marigold.demo.data.Session
import app.marigold.demo.data.TransferRequest
import app.marigold.demo.data.TransferResult
import app.marigold.demo.ui.components.ActionTile
import app.marigold.demo.ui.components.Amount
import app.marigold.demo.ui.components.Avatar
import app.marigold.demo.ui.components.DetailLine
import app.marigold.demo.ui.components.ErrorNote
import app.marigold.demo.ui.components.ListRow
import app.marigold.demo.ui.components.Page
import app.marigold.demo.ui.components.Panel
import app.marigold.demo.ui.components.PinSheet
import app.marigold.demo.ui.components.PrimaryButton
import app.marigold.demo.ui.components.SectionTitle
import app.marigold.demo.ui.components.Segments
import app.marigold.demo.ui.components.TransactionRow
import app.marigold.demo.ui.theme.Palette
import app.marigold.demo.ui.theme.Space
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Smartphone
import com.composables.icons.lucide.UserRound
import com.composables.icons.lucide.UserRoundPlus
import com.composables.icons.lucide.Wallet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

const val MODE_QUICK = "quick"
const val MODE_PAYEE = "payee"
const val MODE_SELF = "self"
const val MODE_MOBILE = "mobile"

@Composable
fun TransferHubScreen(
    state: BankState,
    repo: BankRepository,
    showScheduled: Boolean,
    onTransfer: (String, String?) -> Unit,
    onAddPayee: () -> Unit,
    onReceipt: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(if (showScheduled) 1 else 0) }
    Page("Transfer money", null) {
        Panel {
            Row(Modifier.fillMaxWidth()) {
                ActionTile(Lucide.Wallet, "Bank account", "₹") { onTransfer(MODE_QUICK, null) }
                ActionTile(Lucide.Smartphone, "Mobile number", "₹") { onTransfer(MODE_MOBILE, null) }
                ActionTile(Lucide.UserRound, "My accounts", "↓") { onTransfer(MODE_SELF, null) }
                ActionTile(Lucide.UserRoundPlus, "Add payee") { onAddPayee() }
            }
        }
        Panel {
            SectionTitle("My payees")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                state.beneficiaries.forEach { b ->
                    Column(
                        Modifier
                            .width(92.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(role = Role.Button) { onTransfer(MODE_PAYEE, b.id) }
                            .padding(vertical = Space.sm),
                        Arrangement.spacedBy(Space.xs),
                        Alignment.CenterHorizontally,
                    ) {
                        Avatar(b.name, 52.dp)
                        Text(b.name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                        Text("••${b.last4}", color = Palette.InkSoft, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Segments(listOf("Recent", "Scheduled"), tab) { tab = it }
        Panel {
            if (tab == 0) {
                val recent = state.transactions
                    .filter { it.isTransfer && it.direction == Direction.DEBIT }
                    .sortedByDescending { it.timestamp }
                    .take(10)
                if (recent.isEmpty()) Empty("Transfers you make will show here.")
                recent.forEach { t ->
                    TransactionRow(t, Dates.day(t.timestamp, repo.now(), repo.zone)) { onReceipt(t.id) }
                }
            } else {
                if (state.scheduled.isEmpty()) Empty("Nothing scheduled. Pick a later date when you make a transfer.")
                state.scheduled.sortedByDescending { it.dueAt }.forEach { s ->
                    val status = when (s.status) {
                        ScheduleStatus.PENDING -> "Due ${Dates.stamp(s.dueAt, repo.zone)}"
                        ScheduleStatus.DONE -> "Sent"
                        ScheduleStatus.FAILED -> "Not sent. ${s.failure.orEmpty()}"
                    }
                    ListRow(s.request.payeeName, status, null, { Avatar(s.request.payeeName) }) {
                        Column(horizontalAlignment = Alignment.End) {
                            Amount(s.request.amountPaise, style = MaterialTheme.typography.titleSmall)
                            if (s.status == ScheduleStatus.PENDING) {
                                TextButton({ repo.cancelScheduled(s.id) }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Empty(text: String) = Text(
    text,
    Modifier.padding(vertical = Space.lg),
    color = Palette.InkSoft,
    style = MaterialTheme.typography.bodyMedium,
)

@Composable
fun AddPayeeScreen(onBack: () -> Unit, onAdd: (String, String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var number by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var ifsc by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val errors = listOf(
        PayeeRules.nameError(name),
        PayeeRules.accountError(number),
        PayeeRules.confirmError(number, confirm),
        PayeeRules.ifscError(ifsc),
    )
    fun shown(i: Int) = errors[i].takeIf { tried }

    Page("Add payee", onBack) {
        Panel {
            Field("Payee name", name, { name = it.take(40) }, shown(0), capitals = KeyboardCapitalization.Words)
            Field("Account number", number, { number = it.digits(18) }, shown(1), KeyboardType.Number)
            Field("Confirm account number", confirm, { confirm = it.digits(18) }, shown(2), KeyboardType.Number)
            Field(
                "IFSC", ifsc, { v -> ifsc = v.uppercase().filter(Char::isLetterOrDigit).take(11) }, shown(3),
                capitals = KeyboardCapitalization.Characters, hint = "For example DEMO0001234",
            )
        }
        PrimaryButton("Save payee", {
            tried = true
            if (errors.all { it == null }) onAdd(name, number, ifsc)
        })
    }
}

private fun String.digits(max: Int) = filter { it in '0'..'9' }.take(max)

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    error: String?,
    keyboard: KeyboardType = KeyboardType.Text,
    capitals: KeyboardCapitalization = KeyboardCapitalization.None,
    hint: String? = null,
    prefix: String? = null,
) {
    OutlinedTextField(
        value, onChange,
        Modifier.fillMaxWidth().padding(bottom = Space.sm),
        label = { Text(label) },
        prefix = prefix?.let { { Text(it) } },
        supportingText = (error ?: hint)?.let { { Text(it) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, capitalization = capitals),
        shape = MaterialTheme.shapes.small,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferFormScreen(
    state: BankState,
    repo: BankRepository,
    session: Session,
    mode: String,
    payeeId: String?,
    onBack: () -> Unit,
    onDone: (TransferResult) -> Unit,
) {
    val payee = state.beneficiaries.firstOrNull { it.id == payeeId }
    var fromId by rememberSaveable { mutableStateOf(state.accounts.first().id) }
    var name by rememberSaveable { mutableStateOf("") }
    var number by rememberSaveable { mutableStateOf("") }
    var ifsc by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var timing by rememberSaveable { mutableIntStateOf(0) } // 0 now, 1 in a minute, 2 on a date
    var pickedDate by rememberSaveable { mutableStateOf<Long?>(null) } // epoch day
    var picking by rememberSaveable { mutableStateOf(false) }
    var step by rememberSaveable { mutableIntStateOf(0) } // 0 form, 1 review, 2 PIN
    var tried by rememberSaveable { mutableStateOf(false) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current

    val from = state.account(fromId) ?: state.accounts.first()
    val ownTarget = if (mode == MODE_SELF) state.accounts.first { it.id != from.id } else null
    val request = TransferRequest(
        fromAccountId = from.id,
        payeeName = when (mode) {
            MODE_PAYEE -> payee?.name.orEmpty()
            MODE_SELF -> ownTarget?.name.orEmpty()
            else -> name.trim()
        },
        payeeAccount = payee?.accountNumber ?: ownTarget?.number ?: number,
        amountPaise = Money.parse(amountText) ?: 0,
        note = note.trim(),
        toOwnAccountId = ownTarget?.id,
    )
    val typesPayee = mode == MODE_QUICK || mode == MODE_MOBILE
    val nameError = if (typesPayee) PayeeRules.nameError(name) else null
    val numberError = when (mode) {
        MODE_QUICK -> PayeeRules.accountError(number)
        MODE_MOBILE -> PayeeRules.mobileError(number)
        else -> null
    }
    val ifscError = if (mode == MODE_QUICK) PayeeRules.ifscError(ifsc) else null
    val amountError = repo.check(request)
    val whenText = when (timing) {
        0 -> "Now"
        1 -> "In 1 minute"
        else -> pickedDate?.let { Dates.day(it.dueAt(repo), repo.now(), repo.zone) + ", 9:00 AM" }.orEmpty()
    }

    BackHandler(enabled = step == 1) { step = 0 }
    Box(Modifier.fillMaxSize()) {
        if (step == 0) {
            Page(
                when (mode) {
                    MODE_MOBILE -> "To mobile number"
                    MODE_SELF -> "To my account"
                    MODE_PAYEE -> "To payee"
                    else -> "To bank account"
                },
                onBack,
            ) {
                Panel {
                    Text("From", style = MaterialTheme.typography.titleSmall)
                    state.accounts.forEach { a -> AccountChoice(a, a.id == from.id) { fromId = a.id } }
                }
                Panel {
                    Text("To", style = MaterialTheme.typography.titleSmall)
                    if (typesPayee) {
                        Spacer(Modifier.height(Space.sm))
                        Field("Payee name", name, { name = it.take(40) }, nameError.takeIf { tried }, capitals = KeyboardCapitalization.Words)
                        if (mode == MODE_MOBILE) {
                            Field("Mobile number", number, { number = it.digits(10) }, numberError.takeIf { tried }, KeyboardType.Phone, prefix = "+91 ")
                        } else {
                            Field("Account number", number, { number = it.digits(18) }, numberError.takeIf { tried }, KeyboardType.Number)
                            Field(
                                "IFSC", ifsc, { v -> ifsc = v.uppercase().filter(Char::isLetterOrDigit).take(11) },
                                ifscError.takeIf { tried }, capitals = KeyboardCapitalization.Characters, hint = "For example DEMO0001234",
                            )
                        }
                    } else {
                        ListRow(request.payeeName, "••${request.payeeAccount.takeLast(4)}", null, { Avatar(request.payeeName) })
                    }
                }
                Panel {
                    Field(
                        "Amount", amountText,
                        { v -> if (v.isEmpty() || Money.parse(v) != null) amountText = v },
                        amountError.takeIf { tried || request.amountPaise > 0 }, KeyboardType.Decimal, prefix = "₹ ",
                    )
                    Field("Note (optional)", note, { note = it.take(40) }, null, capitals = KeyboardCapitalization.Sentences)
                    Text("When", Modifier.padding(bottom = Space.sm), style = MaterialTheme.typography.titleSmall)
                    Segments(listOf("Now", "In 1 min", "Pick date"), timing) {
                        if (it == 2) picking = true else timing = it
                    }
                    if (timing == 2) {
                        Text(whenText, Modifier.padding(top = Space.sm), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                PrimaryButton("Review transfer", {
                    tried = true
                    problem = null
                    if (listOf(nameError, numberError, ifscError, amountError).all { it == null }) {
                        focus.clearFocus()
                        step = 1
                    }
                })
            }
        } else {
            Page("Review transfer", { step = 0 }) {
                Panel {
                    Column(Modifier.fillMaxWidth().padding(vertical = Space.md), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("You're sending", color = Palette.InkSoft, style = MaterialTheme.typography.bodyMedium)
                        Amount(request.amountPaise)
                    }
                    HorizontalDivider(color = Palette.Line)
                    DetailLine("To", request.payeeName)
                    DetailLine(if (mode == MODE_MOBILE) "Mobile" else "Account", "••${request.payeeAccount.takeLast(4)}")
                    DetailLine("From", "${from.name} ••${from.last4}")
                    DetailLine("When", whenText)
                    if (request.note.isNotEmpty()) DetailLine("Note", request.note)
                }
                problem?.let { ErrorNote(it) }
                PrimaryButton(if (timing == 0) "Send ${Money.format(request.amountPaise)}" else "Schedule transfer", { step = 2 })
            }
        }
        if (step == 2) {
            PinSheet("Confirm with PIN", session, repo::now, { step = 1 }) {
                val dueAt = when (timing) {
                    0 -> null
                    1 -> repo.now() + 60_000
                    else -> pickedDate?.dueAt(repo)
                }
                val result = repo.transfer(request, dueAt)
                if (result is TransferResult.Rejected) {
                    problem = result.reason
                    step = 1
                } else {
                    onDone(result)
                }
            }
        }
        if (picking) {
            val tomorrow = Instant.ofEpochMilli(repo.now()).atZone(repo.zone).toLocalDate().plusDays(1)
            val picker = rememberDatePickerState(
                initialSelectedDateMillis = tomorrow.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                yearRange = tomorrow.year..tomorrow.year + 1,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) = !utcTimeMillis.utcDate().isBefore(tomorrow)
                },
            )
            DatePickerDialog(
                onDismissRequest = { picking = false },
                confirmButton = {
                    TextButton({
                        picker.selectedDateMillis?.let {
                            pickedDate = it.utcDate().toEpochDay()
                            timing = 2
                        }
                        picking = false
                    }) { Text("Choose") }
                },
                dismissButton = { TextButton({ picking = false }) { Text("Cancel") } },
            ) { DatePicker(picker) }
        }
    }
}

private fun Long.utcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Epoch day to 9 am that day on the phone's clock. */
private fun Long.dueAt(repo: BankRepository) =
    LocalDate.ofEpochDay(this).atTime(9, 0).atZone(repo.zone).toInstant().toEpochMilli()

@Composable
private fun AccountChoice(account: Account, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, null, Modifier.padding(end = Space.md))
        Text("${account.name} ••${account.last4}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Amount(account.balancePaise, style = MaterialTheme.typography.titleSmall)
    }
}
