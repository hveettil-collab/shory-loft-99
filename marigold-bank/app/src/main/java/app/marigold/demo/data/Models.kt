package app.marigold.demo.data

import kotlinx.serialization.Serializable

/** All amounts are whole paise, so no rounding can creep in. All times are epoch milliseconds. */
@Serializable
data class Account(
    val id: String,
    val name: String,
    val number: String,
    val balancePaise: Long,
) {
    val last4 get() = number.takeLast(4)
}

@Serializable
data class Beneficiary(
    val id: String,
    val name: String,
    val accountNumber: String,
    val ifsc: String,
) {
    val last4 get() = accountNumber.takeLast(4)
}

@Serializable
enum class Direction { CREDIT, DEBIT }

@Serializable
data class Transaction(
    val id: String,
    val accountId: String,
    val title: String,
    val detail: String,
    val amountPaise: Long,
    val direction: Direction,
    val timestamp: Long,
    val balanceAfterPaise: Long,
    val note: String = "",
    val isTransfer: Boolean = false,
)

@Serializable
enum class ScheduleStatus { PENDING, DONE, FAILED }

@Serializable
data class ScheduledTransfer(
    val id: String,
    val request: TransferRequest,
    val dueAt: Long,
    val status: ScheduleStatus = ScheduleStatus.PENDING,
    val failure: String? = null,
)

@Serializable
data class TransferRequest(
    val fromAccountId: String,
    val payeeName: String,
    /** Account number, or mobile number for a transfer to mobile. */
    val payeeAccount: String,
    val amountPaise: Long,
    val note: String = "",
    /** Set when the money goes to another of the customer's own accounts. */
    val toOwnAccountId: String? = null,
)

@Serializable
data class BankState(
    val customerName: String,
    val accounts: List<Account>,
    val transactions: List<Transaction>,
    val beneficiaries: List<Beneficiary>,
    val scheduled: List<ScheduledTransfer> = emptyList(),
    val updatedAt: Long,
) {
    val totalPaise get() = accounts.sumOf { it.balancePaise }

    fun account(id: String) = accounts.firstOrNull { it.id == id }

    fun statement(accountId: String) =
        transactions.filter { it.accountId == accountId }.sortedByDescending { it.timestamp }
}
