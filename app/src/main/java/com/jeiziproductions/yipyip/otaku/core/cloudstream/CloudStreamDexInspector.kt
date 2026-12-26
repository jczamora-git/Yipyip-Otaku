package com.jeiziproductions.yipyip.otaku.core.cloudstream

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Lightweight, zero-dependency DEX string-table inspector for `.cs3` `classes.dex` files.
 * Reads only type descriptor strings referenced by the plugin bytecode (no code execution)
 * to report exact transitive host ABI & library dependencies.
 */
object CloudStreamDexInspector {

    private val trackedPrefixes = listOf(
        "Lcom/lagradost/cloudstream3/",
        "Lcom/lagradost/nicehttp/",
        "Lorg/jsoup/",
        "Lcom/fasterxml/jackson/",
        "Lokhttp3/",
        "Lkotlinx/serialization/",
        "Lorg/mozilla/javascript/"
    )

    private val keySymbols = listOf(
        "Lcom/lagradost/cloudstream3/MainAPI;" to "cloudstream3.MainAPI",
        "Lcom/lagradost/cloudstream3/plugins/Plugin;" to "cloudstream3.plugins.Plugin",
        "Lcom/lagradost/cloudstream3/plugins/CloudstreamPlugin;" to "cloudstream3.plugins.CloudstreamPlugin",
        "Lcom/lagradost/cloudstream3/utils/ExtractorLink;" to "cloudstream3.utils.ExtractorLink",
        "Lcom/lagradost/cloudstream3/utils/ExtractorApi;" to "cloudstream3.utils.ExtractorApi",
        "Lcom/lagradost/cloudstream3/MainActivityKt;" to "cloudstream3.app (NiceHttp)",
        "Lcom/lagradost/cloudstream3/network/CloudflareKiller;" to "cloudstream3.CloudflareKiller",
        "Lcom/lagradost/cloudstream3/utils/AppUtils;" to "cloudstream3.utils.AppUtils (Jackson)"
    )

    data class DexInspectionResult(
        val isValidDex: Boolean,
        val referencedRuntimeSymbols: List<String> = emptyList(),
        val referencedLibraries: List<String> = emptyList(),
        val error: String? = null
    )

    fun inspect(dexBytes: ByteArray): DexInspectionResult {
        if (dexBytes.size < 0x70) {
            return DexInspectionResult(isValidDex = false, error = "classes.dex too small (${dexBytes.size} bytes)")
        }
        val magic = dexBytes.copyOfRange(0, 4).toString(Charsets.US_ASCII)
        if (magic != "dex\n") {
            return DexInspectionResult(isValidDex = false, error = "Invalid DEX magic header")
        }

        return try {
            val buf = ByteBuffer.wrap(dexBytes).order(ByteOrder.LITTLE_ENDIAN)
            val stringIdsSize = buf.getInt(0x38)
            val stringIdsOff = buf.getInt(0x3C)
            if (stringIdsSize < 0 || stringIdsOff < 0 || stringIdsOff + stringIdsSize * 4 > dexBytes.size) {
                return DexInspectionResult(isValidDex = false, error = "Malformed DEX string table bounds")
            }

            val symbols = LinkedHashSet<String>()
            val libraries = LinkedHashSet<String>()

            for (i in 0 until stringIdsSize) {
                val dataOff = buf.getInt(stringIdsOff + i * 4)
                if (dataOff < 0 || dataOff >= dexBytes.size) continue
                val str = readMutf8String(dexBytes, dataOff) ?: continue

                if (trackedPrefixes.any { str.startsWith(it) }) {
                    when {
                        str.startsWith("Lcom/lagradost/nicehttp/") -> libraries += "com.github.Blatzar:NiceHttp"
                        str.startsWith("Lorg/jsoup/") -> libraries += "org.jsoup:jsoup"
                        str.startsWith("Lcom/fasterxml/jackson/") -> libraries += "com.fasterxml.jackson (<=2.13.1)"
                        str.startsWith("Lokhttp3/") -> libraries += "com.squareup.okhttp3:okhttp"
                        str.startsWith("Lkotlinx/serialization/") -> libraries += "kotlinx.serialization"
                        str.startsWith("Lorg/mozilla/javascript/") -> libraries += "org.mozilla:rhino"
                    }
                    for ((descriptor, label) in keySymbols) {
                        if (str == descriptor) {
                            symbols += label
                        }
                    }
                }
            }

            DexInspectionResult(
                isValidDex = true,
                referencedRuntimeSymbols = symbols.toList(),
                referencedLibraries = libraries.toList()
            )
        } catch (t: Throwable) {
            DexInspectionResult(
                isValidDex = false,
                error = "DEX inspection error: ${t.message ?: t::class.java.simpleName}"
            )
        }
    }

    private fun readMutf8String(bytes: ByteArray, startOffset: Int): String? {
        var pos = startOffset
        // Skip ULEB128 utf16_size (up to 5 bytes)
        var shift = 0
        while (pos < bytes.size && shift < 35) {
            val b = bytes[pos++].toInt() and 0xFF
            if ((b and 0x80) == 0) break
            shift += 7
        }
        val contentStart = pos
        while (pos < bytes.size && bytes[pos] != 0.toByte()) {
            pos++
        }
        if (pos <= contentStart || pos - contentStart > 256) return null
        return String(bytes, contentStart, pos - contentStart, Charsets.UTF_8)
    }
}
