package app.marigold.demo.data

import java.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface PinResult {
    data object Ok : PinResult
    data class Wrong(val attemptsLeft: Int) : PinResult
    data class Locked(val until: Long) : PinResult
}

/**
 * Login state. The PIN is fixed and shown on screen, so nobody is ever asked to type a real one.
 */
class Session(private val clock: Clock) {
    private val _loggedIn = MutableStateFlow(false)
    val loggedIn: StateFlow<Boolean> = _loggedIn.asStateFlow()

    private var failures = 0
    private var lockedUntil = 0L
    private var backgroundedAt: Long? = null

    fun tryPin(pin: String): PinResult {
        val now = clock.millis()
        if (now < lockedUntil) return PinResult.Locked(lockedUntil)
        if (pin == DEMO_PIN) {
            failures = 0
            return PinResult.Ok
        }
        failures++
        if (failures < MAX_ATTEMPTS) return PinResult.Wrong(MAX_ATTEMPTS - failures)
        failures = 0
        lockedUntil = now + LOCK_MS
        return PinResult.Locked(lockedUntil)
    }

    fun login() { _loggedIn.value = true }
    fun logout() { _loggedIn.value = false }

    fun onBackground() { backgroundedAt = clock.millis() }

    fun onForeground() {
        val since = backgroundedAt ?: return
        backgroundedAt = null
        if (clock.millis() - since >= TIMEOUT_MS) logout()
    }

    companion object {
        const val DEMO_PIN = "1234"
        const val MAX_ATTEMPTS = 3
        const val LOCK_MS = 30_000L
        const val TIMEOUT_MS = 120_000L
    }
}
