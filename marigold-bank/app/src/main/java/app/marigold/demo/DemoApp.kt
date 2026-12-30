package app.marigold.demo

import android.app.Application
import app.marigold.demo.data.BankRepository
import app.marigold.demo.data.Session
import java.io.File
import java.time.Clock

class DemoApp : Application() {
    val repository by lazy { BankRepository(File(filesDir, "bank.json"), Clock.systemUTC()) }
    val session by lazy { Session(Clock.systemUTC()) }
}
