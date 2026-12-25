package com.yasin.muzikcalar.player

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

/**
 * Ayarlanan süre sonunda müzik çaları kapatan zamanlayıcı.
 * Ekran kapalıyken de çalışsın diye ekrana değil uygulamaya bağlıdır;
 * süre dolunca servis çalmayı durdurur, MainActivity de kendini kapatır.
 */
object SleepTimer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val finishedEvents = MutableSharedFlow<Unit>()
    private var job: Job? = null
    private var endsAtMs = 0L

    val finished: SharedFlow<Unit> = finishedEvents

    var isRunning by mutableStateOf(false)
        private set

    val remainingMs: Long
        get() = if (isRunning) (endsAtMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L) else 0L

    fun start(minutes: Int) {
        job?.cancel()
        endsAtMs = SystemClock.elapsedRealtime() + minutes * 60_000L
        isRunning = true
        job = scope.launch {
            // Telefon uykuya dalarsa sayaç şaşmasın diye kalan süre her saniye yeniden hesaplanır.
            while (remainingMs > 0) {
                delay(remainingMs.coerceAtMost(1_000L))
            }
            isRunning = false
            finishedEvents.emit(Unit)
        }
    }

    fun cancel() {
        job?.cancel()
        isRunning = false
    }
}
