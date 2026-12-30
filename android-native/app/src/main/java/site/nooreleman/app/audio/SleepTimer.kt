package site.nooreleman.app.audio

import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

internal object SleepTimer {
    private var pause: (() -> Unit)? = null
    private var job: Job? = null
    val seconds = MutableStateFlow(0)
    fun attach(action: () -> Unit) { pause = action }
    fun detach() { stop(); pause = null }
    fun stop() { job?.cancel(); job = null; seconds.value = 0 }
    fun remaining(end: Long, now: Long) = ((end - now + 999) / 1000).coerceAtLeast(0).toInt()
    fun start(minutes: Int) {
        require(minutes in 1..120)
        stop()
        val end = SystemClock.elapsedRealtime() + minutes * 60000L
        job = CoroutineScope(Dispatchers.Main.immediate).launch {
            while (true) {
                val left = remaining(end, SystemClock.elapsedRealtime())
                seconds.value = left
                if (left == 0) break
                delay(1000)
            }
            pause?.invoke()
        }
    }
}
