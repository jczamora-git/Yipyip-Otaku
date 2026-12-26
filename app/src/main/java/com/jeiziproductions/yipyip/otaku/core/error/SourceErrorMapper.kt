package com.jeiziproductions.yipyip.otaku.core.error

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.lang.reflect.InvocationTargetException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Maps any thrown [Throwable] (including JVM linkage [Error]s from isolated extension APKs)
 * into a safe, typed [SourceError]. Strips tokens, cookies, and authorization headers from messages.
 */
object SourceErrorMapper {

    private val secretPatterns = listOf(
        // Match full "Authorization: Bearer <token>" or standalone "Bearer <token>" BEFORE
        // generic key[:=]value so the header prefix doesn't strip "Bearer" and leak the token.
        Regex("(?i)(?:authorization\\s*:\\s*)?Bearer\\s+[A-Za-z0-9\\-._~+/]+=*"),
        Regex("(?i)(authorization|cookie|set-cookie|token|api[_-]?key|password|secret)\\s*[:=]\\s*[^\\s,;]+")
    )

    fun map(throwable: Throwable): SourceError {
        val chain = mutableListOf<Throwable>()
        var current: Throwable? = throwable
        while (current != null && chain.size < 6) {
            chain += current
            current = when (current) {
                is InvocationTargetException -> current.targetException
                is ExceptionInInitializerError -> current.exception
                else -> current.cause
            }?.takeIf { next -> chain.none { it === next } }
        }

        val unwrapped = chain.firstOrNull {
            it !is InvocationTargetException && it !is ExceptionInInitializerError
        } ?: throwable

        val baseMessage = unwrapped.message ?: unwrapped::class.java.simpleName
        val chainSummary = if (chain.size > 1) {
            " | chain: " + chain.joinToString(" -> ") {
                "${it::class.java.simpleName}(${it.message?.take(80) ?: "no msg"})"
            }
        } else {
            ""
        }
        val topFrames = unwrapped.stackTrace.take(4).joinToString(" | ") {
            "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}"
        }
        val frameSuffix = if (topFrames.isNotEmpty()) " | at: $topFrames" else ""
        val safeMessage = sanitize("$baseMessage$chainSummary$frameSuffix")
        val causeClass = unwrapped::class.java.name

        return when (unwrapped) {
            is TimeoutCancellationException, is SocketTimeoutException -> SourceError(
                category = SourceErrorCategory.TIMEOUT,
                message = safeMessage.ifBlank { "Source request timed out" },
                causeClass = causeClass
            )
            is CancellationException -> SourceError(
                category = SourceErrorCategory.CANCELLED,
                message = "Request cancelled",
                causeClass = causeClass
            )
            is UnsupportedOperationException, is NotImplementedError -> SourceError(
                category = SourceErrorCategory.UNSUPPORTED_OPERATION,
                message = safeMessage,
                causeClass = causeClass
            )
            is NoClassDefFoundError,
            is ClassNotFoundException,
            is NoSuchMethodError,
            is IncompatibleClassChangeError,
            is VerifyError,
            is UnsatisfiedLinkError,
            is LinkageError -> SourceError(
                category = SourceErrorCategory.RUNTIME_LINKAGE,
                message = safeMessage,
                causeClass = causeClass
            )
            is UnknownHostException -> SourceError(
                category = SourceErrorCategory.NETWORK,
                message = "Network host unresolved: $safeMessage",
                causeClass = causeClass
            )
            is IOException -> SourceError(
                category = SourceErrorCategory.NETWORK,
                message = safeMessage,
                httpStatus = extractHttpStatus(baseMessage),
                causeClass = causeClass
            )
            else -> {
                val httpStatus = extractHttpStatus(baseMessage)
                SourceError(
                    category = if (httpStatus != null) SourceErrorCategory.HTTP else SourceErrorCategory.PROVIDER_CRASH,
                    message = safeMessage,
                    httpStatus = httpStatus,
                    causeClass = causeClass
                )
            }
        }
    }

    fun sanitize(raw: String): String {
        var cleaned = raw
        for (pattern in secretPatterns) {
            cleaned = pattern.replace(cleaned, "[REDACTED]")
        }
        return cleaned.take(400)
    }

    private fun extractHttpStatus(message: String): Int? {
        // Match only explicit HTTP status phrasing so stack trace line numbers (e.g. :413, :580)
        // are never misclassified as HTTP 4xx/5xx errors.
        val match = Regex("\\bHTTP(?:/\\d(?:\\.\\d)?)?\\s+(\\d{3})\\b", RegexOption.IGNORE_CASE).find(message)
            ?: Regex("\\b(?:status|code)\\s*[:=]\\s*([45]\\d{2})\\b", RegexOption.IGNORE_CASE).find(message)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 100..599 }
    }
}
