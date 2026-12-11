package com.example.film_app_mobile.presentation

import com.example.film_app_mobile.R
import com.example.film_app_mobile.data.error.RequestFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

sealed interface RequestStatus {
    data object Idle : RequestStatus

    data object Loading : RequestStatus

    data object RetryingConnection : RequestStatus

    data object Success : RequestStatus

    data class Error(val message: Int, val text: String? = null, val autoRetry: Boolean = false) : RequestStatus

    val busy
        get() = this == Loading || this == RetryingConnection

    val error
        get() = (this as? Error)?.message
}

class ScreenRequest(
    private val scope: CoroutineScope,
    private val onStatusChanged: (RequestStatus) -> Unit = {},
) {
    var status: RequestStatus = RequestStatus.Idle
        private set(value) {
            field = value
            onStatusChanged(value)
        }

    private var job: Job? = null
    private var retryWork: (suspend () -> Unit)? = null

    fun reset() {
        job?.cancel()
        job = null
        retryWork = null
        status = RequestStatus.Idle
    }

    private var retryReads = false

    fun retry() {
        retryWork?.let { run(autoRetry = retryReads, work = it) }
    }

    suspend fun continueWith(work: suspend () -> Unit) {
        retryReads = true
        retryWork = work
        work()
    }

    fun clearError() {
        status = if (status is RequestStatus.Error) RequestStatus.Idle else status
    }

    fun run(minLoadingMillis: Long = 0L, autoRetry: Boolean = false, work: suspend () -> Unit) {
        if (status.busy) return
        retryReads = autoRetry
        retryWork = work
        status = if (autoRetry && status.error == R.string.connection_error)
            RequestStatus.RetryingConnection else RequestStatus.Loading
        job =
            scope.launch {
                val started = System.currentTimeMillis()
                try {
                    work()
                    ensureActive()
                    // Keep skeletons on screen long enough for the shimmer to read,
                    // even when the local backend answers in milliseconds.
                    val left = minLoadingMillis - (System.currentTimeMillis() - started)
                    if (left > 0) delay(left)
                    ensureActive()
                    retryWork = null
                    status = RequestStatus.Success
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    ensureActive()
                    val known = failure as? RequestFailure
                    status =
                        RequestStatus.Error(
                            known?.messageId ?: R.string.request_error,
                            known?.text,
                            autoRetry = retryReads,
                        )
                }
            }
    }
}
