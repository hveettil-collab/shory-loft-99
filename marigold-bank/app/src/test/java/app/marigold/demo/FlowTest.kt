package app.marigold.demo

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.Session
import app.marigold.demo.ui.MarigoldApp
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.TestName
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Drives the real UI from splash to receipt. Screenshots land in app/build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h850dp-xhdpi")
class FlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val testName = TestName()
    @get:Rule val folder = TemporaryFolder()
    private val clock = TestClock(START)
    private lateinit var repo: BankRepository

    @Before fun launch() {
        repo = BankRepository(File(folder.root, "bank.json"), clock) { IST }
        val session = Session(clock)
        compose.mainClock.autoAdvance = false
        compose.setContent { MarigoldApp(repo, session, onBiometric = {}) }
        if (testName.methodName.startsWith("splash")) return
        compose.mainClock.advanceTimeBy(6_500)
        compose.mainClock.autoAdvance = true
    }

    @Test fun `splash plays through, then slides to login`() {
        var at = 0L
        listOf(150, 500, 700, 850, 1000, 1250, 1500, 1900, 2300, 2650, 3300, 5100, 5500).forEach { ms ->
            compose.mainClock.advanceTimeBy(ms - at)
            at = ms.toLong()
            shot("splash-%04d".format(ms))
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Welcome back").assertIsDisplayed()
    }

    @Test fun `splash can be skipped with a tap`() {
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithContentDescription("Marigold Bank, portfolio demo").performClick()
        compose.mainClock.advanceTimeBy(700)
        compose.onNodeWithText("Welcome back").assertIsDisplayed()
    }

    private fun shot(name: String) {
        val out = File("build/screens").apply { mkdirs() }
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun tap(text: String) = compose.onAllNodesWithText(text).onLast().performClick()
    private fun pin(digits: String) = digits.forEach { tap(it.toString()) }
    private fun type(label: String, text: String) =
        compose.onNode(hasText(label) and hasSetTextAction()).performScrollTo().performTextInput(text)
    private fun login() {
        tap("PIN")
        pin("1234")
    }

    @Test fun `wrong PIN shows tries left`() {
        shot("01-login")
        tap("PIN")
        pin("9")
        shot("02-pin")
        pin("999")
        compose.onNodeWithText("Wrong PIN. 2 tries left").assertIsDisplayed()
    }

    @Test fun `login, send money, see it in the statement`() {
        login()
        compose.onNodeWithText("As of 30 Dec 2026, 8:05 PM").assertIsDisplayed()
        compose.onNodeWithContentDescription("Show balance").performClick()
        compose.onNodeWithText("₹6,200.00").assertIsDisplayed()
        shot("03-home")

        tap("Transfer")
        shot("04-transfer")
        compose.onAllNodesWithText("Leela Rao").onFirst().performClick()
        type("Amount", "999999")
        compose.onNodeWithText("Not enough balance", substring = true).assertIsDisplayed()
        shot("05-form-error")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onAllNodesWithText("Leela Rao").onFirst().performClick()
        type("Amount", "1250.5")
        type("Note (optional)", "Lunch")
        compose.onNodeWithText("Review transfer").performScrollTo().performClick()
        shot("06-review")
        tap("Send ₹1,250.50")
        pin("1234")
        compose.onNodeWithText("DEMO RECEIPT · NO MONEY MOVED").assertIsDisplayed()
        shot("07-receipt")
        assertEquals(5_000_00L - 1_250_50L, repo.state.value.account("sav")!!.balancePaise)

        compose.onNodeWithText("Done").performScrollTo().performClick()
        tap("Accounts")
        shot("08-accounts")
        compose.onNodeWithText("Business Current", substring = true).performClick()
        shot("09-account")
        tap("Statement")
        compose.onNodeWithText("Leela Rao").assertIsDisplayed()
        shot("10-statement")
    }

    @Test fun `scheduled transfer appears, then completes on time`() {
        login()
        tap("Transfer")
        compose.onNodeWithText("My accounts").performClick()
        type("Amount", "100")
        compose.onNodeWithText("In 1 min").performScrollTo().performClick()
        compose.onNodeWithText("Review transfer").performScrollTo().performClick()
        tap("Schedule transfer")
        pin("1234")
        compose.onNodeWithText("Due 30 Dec 2026, 8:06 PM").performScrollTo().assertIsDisplayed()
        shot("11-scheduled")
        clock.ms += 61_000
        compose.mainClock.advanceTimeBy(6_000)
        compose.onNodeWithText("Sent").performScrollTo().assertIsDisplayed()
        assertEquals(1_300_00L, repo.state.value.account("hol")!!.balancePaise)
    }

    @Test fun `quick balance needs the PIN, hides again, and does not log in`() {
        tap("Quick view balance")
        pin("1234")
        compose.onNodeWithText("₹6,200.00").assertIsDisplayed()
        shot("14-quick-balance")
        compose.mainClock.advanceTimeBy(11_000)
        compose.onNodeWithText("Quick view balance").assertIsDisplayed()
    }

    @Test fun `explore opens the app without a PIN`() {
        tap("Explore")
        tap("Explore without a PIN")
        compose.onNodeWithText("Needle & Bloom Tailors").assertIsDisplayed()
    }

    @Test fun `login shortcuts open and come back`() {
        tap("Scan QR")
        compose.onNodeWithText("Not part of this demo").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Show more shortcuts").performScrollTo().performClick()
        compose.onNodeWithText("Electricity").performScrollTo().assertIsDisplayed()
        shot("15-shortcuts")
    }

    @Test @Config(qualifiers = "w340dp-h600dp-xhdpi") fun `login fits a small phone by scrolling`() {
        shot("16-login-small")
        compose.onNodeWithText("Mobile recharge").performScrollTo().assertIsDisplayed()
        login()
        compose.onNodeWithText("Needle & Bloom Tailors").assertIsDisplayed()
    }

    @Test fun `new payee is checked, then saved`() {
        login()
        tap("Add payee")
        tap("Save payee")
        compose.onNodeWithText("Account numbers have 9 to 18 digits").assertIsDisplayed()
        shot("12-add-payee")
        type("Payee name", "Kiran Das")
        type("Account number", "300200105555")
        type("Confirm account number", "300200105555")
        type("IFSC", "demo0001234")
        compose.onNodeWithText("Save payee").performScrollTo().performClick()
        assertEquals("Kiran Das", repo.state.value.beneficiaries.last().name)
    }

    @Test fun `more screen resets and logs out`() {
        login()
        tap("More")
        shot("13-more")
        tap("Log out")
        compose.onNodeWithText("Welcome back").assertIsDisplayed()
    }
}
