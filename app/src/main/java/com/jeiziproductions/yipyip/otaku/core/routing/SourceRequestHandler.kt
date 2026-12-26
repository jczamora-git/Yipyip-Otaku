package com.jeiziproductions.yipyip.otaku.core.routing

import com.jeiziproductions.yipyip.otaku.core.error.SourceError
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorMapper
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.model.DiagnosticRecord
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Executes isolated source operations with timeouts, cancellation safety, error mapping,
 * and structured diagnostic recording.
 */
class SourceRequestHandler(
    private val defaultTimeoutMs: Long = 20_000L,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clockMs: () -> Long = System::currentTimeMillis
) {
    suspend fun <T> execute(
        descriptor: SourceDescriptor,
        operation: String,
        timeoutMs: Long = defaultTimeoutMs,
        resultCountOf: (T) -> Int? = { null },
        onDiagnostic: (DiagnosticRecord) -> Unit = {},
        block: suspend () -> T
    ): SourceResult<T> {
        val startedAt = clockMs()
        return try {
            val value = withContext(ioDispatcher) {
                withTimeout(timeoutMs) {
                    block()
                }
            }
            val duration = (clockMs() - startedAt).coerceAtLeast(0L)
            onDiagnostic(
                DiagnosticRecord(
                    timestampMs = startedAt,
                    sourceId = descriptor.id,
                    sourceName = descriptor.name,
                    extensionPackage = descriptor.extensionPackage,
                    apiVersion = descriptor.apiVersion,
                    operation = operation,
                    durationMs = duration,
                    resultCount = resultCountOf(value),
                    succeeded = true
                )
            )
            SourceResult.Success(value)
        } catch (t: TimeoutCancellationException) {
            val error = SourceErrorMapper.map(t)
            val duration = (clockMs() - startedAt).coerceAtLeast(0L)
            onDiagnostic(
                DiagnosticRecord(
                    timestampMs = startedAt,
                    sourceId = descriptor.id,
                    sourceName = descriptor.name,
                    extensionPackage = descriptor.extensionPackage,
                    apiVersion = descriptor.apiVersion,
                    operation = operation,
                    durationMs = duration,
                    errorCategory = error.category.name,
                    httpStatus = error.httpStatus,
                    failureReason = error.message,
                    succeeded = false
                )
            )
            SourceResult.Failure(error)
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            val error = SourceErrorMapper.map(t)
            val duration = (clockMs() - startedAt).coerceAtLeast(0L)
            onDiagnostic(
                DiagnosticRecord(
                    timestampMs = startedAt,
                    sourceId = descriptor.id,
                    sourceName = descriptor.name,
                    extensionPackage = descriptor.extensionPackage,
                    apiVersion = descriptor.apiVersion,
                    operation = operation,
                    durationMs = duration,
                    errorCategory = error.category.name,
                    httpStatus = error.httpStatus,
                    failureReason = error.message,
                    succeeded = false
                )
            )
            SourceResult.Failure(error)
        }
    }

    fun missingSourceFailure(
        sourceId: String,
        operation: String,
        onDiagnostic: (DiagnosticRecord) -> Unit
    ): SourceResult.Failure {
        val error = SourceError(
            category = SourceErrorCategory.NOT_FOUND,
            message = "No registered provider found for source id '$sourceId'"
        )
        onDiagnostic(
            DiagnosticRecord(
                timestampMs = clockMs(),
                sourceId = sourceId,
                sourceName = null,
                extensionPackage = null,
                apiVersion = null,
                operation = operation,
                durationMs = 0L,
                errorCategory = error.category.name,
                failureReason = error.message,
                succeeded = false
            )
        )
        return SourceResult.Failure(error)
    }
}
