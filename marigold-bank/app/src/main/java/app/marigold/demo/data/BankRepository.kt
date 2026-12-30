package app.marigold.demo.data

import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed interface TransferResult {
    data class Sent(val transactionId: String) : TransferResult
    data class Scheduled(val dueAt: Long) : TransferResult
    data class Rejected(val reason: String) : TransferResult
}

/** The single source of truth. The whole state is a few KB, so it is saved as one small file. */
class BankRepository(
    file: File,
    private val clock: Clock,
    private val zoneProvider: () -> ZoneId = ZoneId::systemDefault,
) {
    private val store = AtomicFile(file)
    private val json = Json { ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(load() ?: Seed.create(clock.millis()))
    val state: StateFlow<BankState> = _state.asStateFlow()

    /** Read each time, so changing the phone's time zone takes effect at once. */
    val zone: ZoneId get() = zoneProvider()

    init { save(_state.value) }

    fun now(): Long = clock.millis()

    fun check(request: TransferRequest) = TransferRules.check(_state.value, request, now(), zone)

    @Synchronized
    fun transfer(request: TransferRequest, dueAt: Long? = null): TransferResult {
        if (dueAt != null) {
            update(
                _state.value.copy(
                    scheduled = _state.value.scheduled +
                        ScheduledTransfer(UUID.randomUUID().toString(), request, dueAt),
                ),
            )
            return TransferResult.Scheduled(dueAt)
        }
        check(request)?.let { return TransferResult.Rejected(it) }
        val (next, id) = TransferRules.apply(_state.value, request, now(), newReference())
        update(next)
        return TransferResult.Sent(id)
    }

    @Synchronized
    fun runDueTransfers() {
        val next = TransferRules.runDue(_state.value, now(), zone, ::newReference)
        if (next != _state.value) update(next)
    }

    @Synchronized
    fun cancelScheduled(id: String) =
        update(_state.value.copy(scheduled = _state.value.scheduled.filterNot { it.id == id }))

    @Synchronized
    fun addBeneficiary(name: String, accountNumber: String, ifsc: String) = update(
        _state.value.copy(
            beneficiaries = _state.value.beneficiaries +
                Beneficiary(UUID.randomUUID().toString(), name.trim(), accountNumber, ifsc),
        ),
    )

    @Synchronized
    fun refresh() {
        runDueTransfers()
        update(_state.value.copy(updatedAt = now()))
    }

    @Synchronized
    fun reset() = update(Seed.create(now()))

    /** Prefixed so a reference can never pass for a real bank's. */
    private fun newReference() = "DEMO" + UUID.randomUUID().toString().filter(Char::isLetterOrDigit).take(8).uppercase()

    private fun update(next: BankState) {
        _state.value = next
        save(next)
    }

    private fun load(): BankState? = try {
        json.decodeFromString<BankState>(store.readFully().decodeToString())
    } catch (_: IOException) {
        null // First launch.
    } catch (_: SerializationException) {
        null // Unreadable file: start again from the seed data.
    }

    private fun save(state: BankState) {
        val out = store.startWrite()
        try {
            out.write(json.encodeToString(BankState.serializer(), state).encodeToByteArray())
            store.finishWrite(out)
        } catch (e: IOException) {
            store.failWrite(out)
            throw e
        }
    }
}
