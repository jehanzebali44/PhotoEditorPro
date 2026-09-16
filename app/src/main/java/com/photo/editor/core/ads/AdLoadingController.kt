package com.photo.editor.core.ads

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

class AdLoadingController {
    private var loadingJob: Job? = null

    fun show(
        scope: CoroutineScope,
        delayMillis: Long = 1000L,
        callback: () -> Unit
    ) {
        loadingJob?.cancel()
        AdLoadingState.show()
        loadingJob = scope.launch {
            try {
                delay(delayMillis.milliseconds)
            } finally {
                // withContext(NonCancellable) ensures this runs even if the job was cancelled
                withContext(NonCancellable) {
                    AdLoadingState.hide()
                    // Only execute callback if it wasn't a cancellation that brought us here
                    if (coroutineContext[Job]?.isCancelled == false) {
                        callback()
                    }
                }
            }
        }
    }

    fun hide() {
        loadingJob?.cancel()
        AdLoadingState.hide()
    }
}
