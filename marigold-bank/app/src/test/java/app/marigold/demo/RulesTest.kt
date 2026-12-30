package app.marigold.demo

import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.Dates
import app.marigold.demo.data.Direction
import app.marigold.demo.data.Money
import app.marigold.demo.data.PayeeRules
import app.marigold.demo.data.PinResult
import app.marigold.demo.data.ScheduleStatus
import app.marigold.demo.data.Seed
import app.marigold.demo.data.Session
import app.marigold.demo.data.TransferRequest
import app.marigold.demo.data.TransferResult
import app.marigold.demo.data.TransferRules
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

class TestClock(var ms: Long) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId) = this
    override fun instant(): Instant = Instant.ofEpochMilli(ms)
}

val IST: ZoneId = ZoneId.of("Asia/Kolkata")
val START: Long = Instant.parse("2026-12-30T14:35:00Z").toEpochMilli() // 8:05 pm in India

@RunWith(RobolectricTestRunner::class)
class RulesTest {
    @get:Rule val folder = TemporaryFolder()
    private val clock = TestClock(START)
    private lateinit var file: File
    private lateinit var repo: BankRepository

    @Before fun setUp() {
        file = File(folder.root, "bank.json")
        repo = open()
    }

    private fun open() = BankRepository(file, clock) { IST }
    private fun pay(paise: Long, from: String = "sav", own: String? = null) =
        TransferRequest(from, "Leela Rao", "300200109318", paise, toOwnAccountId = own)
    private fun balance(id: String = "sav") = repo.state.value.account(id)!!.balancePaise

    @Test fun `money uses Indian grouping and exact paise`() {
        assertEquals("₹0.00", Money.format(0))
        assertEquals("₹999.05", Money.format(999_05))
        assertEquals("₹1,000.00", Money.format(1_000_00))
        assertEquals("₹1,00,000.00", Money.format(1_00_000_00))
        assertEquals("₹1,23,45,678.90", Money.format(1_23_45_678_90))
        assertEquals(12_50L, Money.parse("12.5"))
        assertEquals(12_00L, Money.parse("12."))
        assertEquals(7L, Money.parse("0.07"))
        listOf("", ".", "1.234", "-5", "1e3", "1234567890").forEach { assertNull(it, Money.parse(it)) }
    }

    @Test fun `dates follow the phone clock and zone`() {
        assertEquals("30 Dec 2026, 8:05 PM", Dates.stamp(START, IST))
        assertEquals("Good evening", Dates.greeting(START, IST))
        assertEquals("Today", Dates.day(START, START, IST))
        assertEquals("Yesterday", Dates.day(START - 21 * 3_600_000L, START, IST))
    }

    @Test fun `seed balances add up`() {
        val state = Seed.create(START)
        state.accounts.forEach { account ->
            val rows = state.statement(account.id)
            assertEquals(account.balancePaise, rows.first().balanceAfterPaise)
            assertTrue(rows.all { it.balanceAfterPaise >= 0 })
            rows.zipWithNext { newer, older ->
                val signed = if (newer.direction == Direction.CREDIT) newer.amountPaise else -newer.amountPaise
                assertEquals(newer.balanceAfterPaise, older.balanceAfterPaise + signed)
            }
        }
    }

    @Test fun `transfer debits, records and survives a restart`() {
        val before = balance()
        val sent = repo.transfer(pay(250_00)) as TransferResult.Sent
        repo = open()
        assertEquals(before - 250_00, balance())
        val row = repo.state.value.statement("sav").first()
        assertEquals(sent.transactionId, row.id)
        assertEquals(START, row.timestamp)
        assertEquals(balance(), row.balanceAfterPaise)
        assertTrue(row.id.startsWith("DEMO"))
    }

    @Test fun `own transfer moves money without changing the total`() {
        val total = repo.state.value.totalPaise
        repo.transfer(pay(1_000_00, own = "hol"))
        assertEquals(total, repo.state.value.totalPaise)
        assertEquals(2_200_00L, balance("hol"))
        assertEquals(0, TransferRules.sentToday(repo.state.value, START, IST))
    }

    @Test fun `bad transfers are rejected and change nothing`() {
        val before = repo.state.value
        listOf(pay(0), pay(before.account("sav")!!.balancePaise + 1), pay(100, own = "sav")).forEach {
            assertTrue(repo.transfer(it) is TransferResult.Rejected)
        }
        assertEquals(before, repo.state.value)
    }

    @Test fun `limits apply per transfer and per day, and reset at midnight`() {
        val rich = Seed.create(START).let { s ->
            s.copy(accounts = s.accounts.map { it.copy(balancePaise = 10_00_000_00) })
        }
        fun check(s: app.marigold.demo.data.BankState, paise: Long, now: Long = START) =
            TransferRules.check(s, pay(paise), now, IST)
        assertNull(check(rich, 1_00_000_00))
        assertNotNull(check(rich, 1_00_000_01))
        val once = TransferRules.apply(rich, pay(1_00_000_00), START, "A").first
        val twice = TransferRules.apply(once, pay(1_00_000_00), START, "B").first
        assertNotNull(check(twice, 1))
        assertNull(check(twice, 1, START + 4 * 3_600_000L))
    }

    @Test fun `scheduled transfer runs once when due`() {
        val before = balance()
        repo.transfer(pay(500_00), START + 60_000)
        clock.ms += 59_000
        repo.runDueTransfers()
        assertEquals(before, balance())
        clock.ms += 1_000
        repeat(2) { repo.runDueTransfers() }
        assertEquals(before - 500_00, balance())
        assertEquals(ScheduleStatus.DONE, repo.state.value.scheduled.single().status)
    }

    @Test fun `scheduled transfer fails cleanly without funds`() {
        repo.transfer(pay(4_000_00), START + 1)
        repo.transfer(pay(2_000_00))
        clock.ms += 10
        repo.runDueTransfers()
        assertEquals(ScheduleStatus.FAILED, repo.state.value.scheduled.single().status)
        assertEquals(3_000_00L, balance())
    }

    @Test fun `unreadable file falls back to seed data`() {
        file.writeText("{ nope")
        assertEquals(5_000_00L, open().state.value.account("sav")!!.balancePaise)
    }

    @Test fun `PIN locks after three misses, then recovers`() {
        val session = Session(clock)
        assertEquals(PinResult.Wrong(2), session.tryPin("0000"))
        assertEquals(PinResult.Wrong(1), session.tryPin("0000"))
        assertTrue(session.tryPin("0000") is PinResult.Locked)
        assertTrue(session.tryPin("1234") is PinResult.Locked)
        clock.ms += Session.LOCK_MS
        assertEquals(PinResult.Ok, session.tryPin("1234"))
    }

    @Test fun `session ends after two minutes in the background`() {
        val session = Session(clock).apply { login() }
        session.onBackground(); clock.ms += 119_000; session.onForeground()
        assertTrue(session.loggedIn.value)
        session.onBackground(); clock.ms += 120_000; session.onForeground()
        assertTrue(!session.loggedIn.value)
    }

    @Test fun `payee details are checked`() {
        assertNull(PayeeRules.ifscError("DEMO0001234"))
        assertNotNull(PayeeRules.ifscError("DEMO1001234"))
        assertNotNull(PayeeRules.mobileError("1234567890"))
        assertNull(PayeeRules.mobileError("9000000000"))
        assertNotNull(PayeeRules.confirmError("123456789", "123456780"))
    }
}
