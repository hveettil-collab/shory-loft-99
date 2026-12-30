package app.marigold.demo.data

import java.time.Instant
import java.time.ZoneId

/** Pure banking rules. Nothing here touches Android, storage or the clock. */
object TransferRules {
    const val PER_TRANSFER_LIMIT = 1_00_000_00L
    const val DAILY_LIMIT = 2_00_000_00L

    /** Returns a message for the customer, or null when the transfer can go ahead. */
    fun check(state: BankState, request: TransferRequest, now: Long, zone: ZoneId): String? {
        val account = state.account(request.fromAccountId) ?: return "Choose an account to pay from"
        return when {
            request.amountPaise <= 0 -> "Enter an amount"
            request.toOwnAccountId == request.fromAccountId -> "Choose two different accounts"
            request.amountPaise > account.balancePaise ->
                "Not enough balance. You have ${Money.format(account.balancePaise)}"
            request.amountPaise > PER_TRANSFER_LIMIT ->
                "The limit is ${Money.format(PER_TRANSFER_LIMIT)} per transfer"
            // Moving money between your own accounts doesn't use up the daily limit.
            request.toOwnAccountId == null &&
                sentToday(state, now, zone) + request.amountPaise > DAILY_LIMIT ->
                "This goes over your daily limit of ${Money.format(DAILY_LIMIT)}"
            else -> null
        }
    }

    fun sentToday(state: BankState, now: Long, zone: ZoneId): Long {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return state.transactions
            .filter {
                it.isTransfer && it.direction == Direction.DEBIT && !it.detail.startsWith(OWN_ACCOUNT) &&
                    Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() == today
            }
            .sumOf { it.amountPaise }
    }

    /** Applies a checked transfer. Returns the new state and the debit's id. */
    fun apply(state: BankState, request: TransferRequest, at: Long, reference: String): Pair<BankState, String> {
        val from = requireNotNull(state.account(request.fromAccountId))
        val to = request.toOwnAccountId?.let { requireNotNull(state.account(it)) }
        require(request.amountPaise in 1..from.balancePaise)

        val fromAfter = from.balancePaise - request.amountPaise
        val debit = Transaction(
            id = reference,
            accountId = from.id,
            title = request.payeeName,
            detail = if (to != null) "$OWN_ACCOUNT ••${to.last4}" else "Transfer to ••${request.payeeAccount.takeLast(4)}",
            amountPaise = request.amountPaise,
            direction = Direction.DEBIT,
            timestamp = at,
            balanceAfterPaise = fromAfter,
            note = request.note,
            isTransfer = true,
        )
        val credit = to?.let {
            Transaction(
                id = "$reference-CR",
                accountId = it.id,
                title = from.name,
                detail = "$OWN_ACCOUNT ••${from.last4}",
                amountPaise = request.amountPaise,
                direction = Direction.CREDIT,
                timestamp = at,
                balanceAfterPaise = it.balancePaise + request.amountPaise,
                note = request.note,
                isTransfer = true,
            )
        }
        val accounts = state.accounts.map {
            when (it.id) {
                from.id -> it.copy(balancePaise = fromAfter)
                to?.id -> it.copy(balancePaise = it.balancePaise + request.amountPaise)
                else -> it
            }
        }
        return state.copy(
            accounts = accounts,
            transactions = state.transactions + listOfNotNull(debit, credit),
            updatedAt = at,
        ) to debit.id
    }

    /** Runs every scheduled transfer that has come due, oldest first. */
    fun runDue(state: BankState, now: Long, zone: ZoneId, newReference: () -> String): BankState =
        state.scheduled
            .filter { it.status == ScheduleStatus.PENDING && it.dueAt <= now }
            .sortedBy { it.dueAt }
            .fold(state) { current, item ->
                val problem = check(current, item.request, now, zone)
                val next = if (problem == null) apply(current, item.request, now, newReference()).first else current
                next.copy(
                    scheduled = next.scheduled.map {
                        if (it.id != item.id) it
                        else if (problem == null) it.copy(status = ScheduleStatus.DONE)
                        else it.copy(status = ScheduleStatus.FAILED, failure = problem)
                    },
                )
            }

    private const val OWN_ACCOUNT = "Own account"
}

object PayeeRules {
    private val ifscPattern = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")

    fun nameError(v: String) = if (v.trim().length < 2) "Enter the payee's name" else null
    fun accountError(v: String) =
        if (v.length !in 9..18 || !v.all(Char::isDigit)) "Account numbers have 9 to 18 digits" else null
    fun confirmError(a: String, b: String) = if (a != b) "Account numbers don't match" else null
    fun ifscError(v: String) =
        if (!ifscPattern.matches(v)) "IFSC is 4 letters, a zero, then 6 characters" else null
    fun mobileError(v: String) =
        if (v.length != 10 || v.first() !in '6'..'9' || !v.all(Char::isDigit)) "Enter a 10-digit mobile number" else null
}
