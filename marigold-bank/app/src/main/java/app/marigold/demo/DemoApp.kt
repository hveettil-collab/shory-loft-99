package app.marigold.demo

import android.app.Application
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.Session
import java.io.File
import java.time.Clock

class DemoApp : Application() {
    // The file name changes with the seed data, so an update starts from the new accounts.
    val repository by lazy { BankRepository(File(filesDir, "bank-v4.json"), Clock.systemUTC()) }
    val session by lazy { Session(Clock.systemUTC()) }
}
