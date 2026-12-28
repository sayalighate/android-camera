package com.sayalighate.camera.camera

import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal suspend fun <T> ListenableFuture<T>.await(executor: Executor): T =
    suspendCancellableCoroutine { continuation ->
        addListener(
            {
                try {
                    continuation.resume(get())
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    continuation.resumeWithException(e)
                }
            },
            executor,
        )
        continuation.invokeOnCancellation { cancel(false) }
    }
