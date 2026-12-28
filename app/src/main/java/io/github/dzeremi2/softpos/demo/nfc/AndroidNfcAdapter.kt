package io.github.dzeremi2.softpos.demo.nfc

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag
import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.error.CommunicationError
import io.github.dzeremi2.softpos.core.error.Timeout
import io.github.dzeremi2.softpos.core.port.CardData
import io.github.dzeremi2.softpos.core.port.NfcPort
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class AndroidNfcAdapter(
    private val pinRequired: () -> Boolean,
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
) : NfcPort {
    private val lock = Any()
    private var pending: PendingRead? = null
    private var preloadedToken: String? = null

    fun enable(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        adapter.enableReaderMode(
            activity,
            { tag -> deliverTag(tag) },
            NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V,
            null,
        )
    }

    fun disable(activity: Activity) {
        NfcAdapter.getDefaultAdapter(activity)?.disableReaderMode(activity)
    }

    fun simulateTag() {
        deliverToken(DEFAULT_SIMULATED_TOKEN)
    }

    fun cancelPendingRead() {
        val current = synchronized(lock) {
            pending.also { pending = null }
        }
        current?.token = null
        current?.latch?.countDown()
    }

    override fun readCard(): Outcome<CardData> {
        val read = PendingRead()
        val immediate = synchronized(lock) {
            val previous = preloadedToken
            if (previous != null) {
                preloadedToken = null
                previous
            } else {
                pending = read
                null
            }
        }
        val token = if (immediate != null) {
            immediate
        } else {
            val arrived = try {
                read.latch.await(timeoutMs, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                false
            }
            synchronized(lock) {
                if (pending === read) pending = null
            }
            if (!arrived) return Outcome.Failure(Timeout)
            read.token ?: return Outcome.Failure(CommunicationError)
        }
        return Outcome.Success(CardData(token = token, pinRequired = pinRequired()))
    }

    private fun deliverTag(tag: Tag) {
        val uid = tag.id.joinToString(separator = "") { byte -> "%02X".format(byte) }
        if (uid.isNotBlank()) {
            deliverToken(uid)
        }
    }

    private fun deliverToken(token: String) {
        val waiting = synchronized(lock) {
            val current = pending
            if (current != null) {
                current.token = token
                current
            } else {
                preloadedToken = token
                null
            }
        }
        waiting?.latch?.countDown()
    }

    private class PendingRead {
        val latch = CountDownLatch(1)
        @Volatile
        var token: String? = null
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 30_000L
        private const val DEFAULT_SIMULATED_TOKEN = "04A1B2C3D4E5F6"
    }
}
