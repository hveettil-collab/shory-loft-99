package app.marigold.demo.data

import java.util.concurrent.TimeUnit

/** Invented data. Dates are relative to first launch, so the statement never looks stale. */
object Seed {
    private class Row(
        val account: String, val title: String, val detail: String,
        val paise: Long, val credit: Boolean, val hoursAgo: Long, val transfer: Boolean = false,
    )

    private val rows = listOf(
        Row("sav", "Button Corner", "UPI payment", 85_00, false, 27),
        Row("sav", "Meera Pillai", "Transfer to ••4410", 2_500_00, false, 50, true),
        Row("sav", "Thread House", "UPI payment", 500_00, false, 76),
        Row("sav", "Ravi Shah", "Blouse stitching", 1_200_00, true, 101),
        Row("sav", "Cotton Lane Fabrics", "Card payment", 1_846_50, false, 125),
        Row("sav", "City Power", "Bill payment", 1_310_00, false, 172),
        Row("sav", "Hillview School", "Uniform order", 6_400_00, true, 220),
        Row("sav", "Swift Machine Repair", "Card payment", 749_00, false, 269),
        Row("sav", "Arjun Nair", "Transfer to ••7025", 5_000_00, false, 316, true),
        Row("sav", "Parcel Point", "UPI payment", 420_00, false, 340),
        Row("sav", "Refund: Lining Store", "Card refund", 1_099_00, true, 410),
        Row("hol", "Counter sales", "Cash deposit", 200_00, true, 700),
        Row("hol", "Opening deposit", "Cash deposit", 1_000_00, true, 2100),
    )

    fun create(now: Long): BankState {
        val accounts = listOf(
            Account("sav", "Business Current", "500100024821", 5_000_00),
            Account("hol", "Reserve Current", "500100037706", 1_200_00),
        )
        // Walk back from today's balance so every "balance after" adds up.
        val running = accounts.associate { it.id to it.balancePaise }.toMutableMap()
        val transactions = rows.mapIndexed { i, r ->
            val after = running.getValue(r.account)
            running[r.account] = if (r.credit) after - r.paise else after + r.paise
            Transaction(
                id = "DEMO${100200 + i}",
                accountId = r.account,
                title = r.title,
                detail = r.detail,
                amountPaise = r.paise,
                direction = if (r.credit) Direction.CREDIT else Direction.DEBIT,
                timestamp = now - TimeUnit.HOURS.toMillis(r.hoursAgo) - i * 397_000L,
                balanceAfterPaise = after,
                isTransfer = r.transfer,
            )
        }
        return BankState(
            customerName = "Needle & Bloom Tailors",
            accounts = accounts,
            transactions = transactions,
            beneficiaries = listOf(
                Beneficiary("b1", "Meera Pillai", "300200104410", "DEMO0001001"),
                Beneficiary("b2", "Arjun Nair", "300200107025", "DEMO0001002"),
                Beneficiary("b3", "Leela Rao", "300200109318", "DEMO0001003"),
            ),
            updatedAt = now,
        )
    }
}
