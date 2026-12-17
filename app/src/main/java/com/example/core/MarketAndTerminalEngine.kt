package com.example.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.math.pow

data class CryptoTicker(
    val id: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val change24hPct: Double
)

data class MarketSnapshot(
    val fxBase: String = "USD",
    val fxRates: Map<String, Double> = emptyMap(),
    val cryptoTickers: List<CryptoTicker> = emptyList(),
    val fetchedAtMillis: Long = System.currentTimeMillis(),
    val statusNote: String = ""
)

object FinancialCalculators {
    fun calculateEmi(principal: Double, annualRatePct: Double, months: Int): Triple<Double, Double, Double> {
        if (principal <= 0.0 || months <= 0) return Triple(0.0, 0.0, 0.0)
        val r = (annualRatePct / 12.0) / 100.0
        val emi = if (r <= 0.0) {
            principal / months
        } else {
            val factor = (1.0 + r).pow(months)
            principal * r * factor / (factor - 1.0)
        }
        val totalPayment = emi * months
        val totalInterest = (totalPayment - principal).coerceAtLeast(0.0)
        return Triple(emi, totalInterest, totalPayment)
    }

    fun calculateSipFutureValue(monthlySip: Double, annualReturnPct: Double, years: Int): Triple<Double, Double, Double> {
        if (monthlySip <= 0.0 || years <= 0) return Triple(0.0, 0.0, 0.0)
        val n = years * 12
        val i = (annualReturnPct / 12.0) / 100.0
        val invested = monthlySip * n
        val futureValue = if (i <= 0.0) {
            invested
        } else {
            monthlySip * (((1.0 + i).pow(n) - 1.0) / i) * (1.0 + i)
        }
        val wealthGain = (futureValue - invested).coerceAtLeast(0.0)
        return Triple(futureValue, invested, wealthGain)
    }

    fun calculateCompoundInterest(principal: Double, annualRatePct: Double, years: Int, compoundsPerYear: Int = 4): Pair<Double, Double> {
        if (principal <= 0.0 || years <= 0) return 0.0 to 0.0
        val r = annualRatePct / 100.0
        val n = compoundsPerYear.coerceAtLeast(1)
        val total = principal * (1.0 + r / n).pow(n * years)
        return total to (total - principal).coerceAtLeast(0.0)
    }
}

object DevToolbox {
    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun encodeBase64(input: String): String {
        val bytes = input.toByteArray(Charsets.UTF_8)
        val out = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else -1
            out.append(B64_ALPHABET[b0 shr 2])
            out.append(B64_ALPHABET[((b0 and 0x03) shl 4) or (if (b1 >= 0) b1 shr 4 else 0)])
            out.append(if (b1 >= 0) B64_ALPHABET[((b1 and 0x0F) shl 2) or (if (b2 >= 0) b2 shr 6 else 0)] else '=')
            out.append(if (b2 >= 0) B64_ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    fun decodeBase64(input: String): Result<String> = runCatching {
        val clean = input.trim().replace("\n", "").replace("\r", "")
        require(clean.length % 4 == 0) { "Invalid Base64 length" }
        val bytes = ArrayList<Byte>((clean.length * 3) / 4)
        var i = 0
        while (i < clean.length) {
            val c0 = B64_ALPHABET.indexOf(clean[i])
            val c1 = B64_ALPHABET.indexOf(clean[i + 1])
            require(c0 >= 0 && c1 >= 0) { "Invalid Base64 character" }
            val pad2 = clean[i + 2] == '='
            val pad3 = clean[i + 3] == '='
            val c2 = if (pad2) 0 else B64_ALPHABET.indexOf(clean[i + 2]).also { require(it >= 0) }
            val c3 = if (pad3) 0 else B64_ALPHABET.indexOf(clean[i + 3]).also { require(it >= 0) }

            bytes.add(((c0 shl 2) or (c1 shr 4)).toByte())
            if (!pad2) bytes.add((((c1 and 0x0F) shl 4) or (c2 shr 2)).toByte())
            if (!pad3) bytes.add((((c2 and 0x03) shl 6) or c3).toByte())
            i += 4
        }
        String(bytes.toByteArray(), Charsets.UTF_8)
    }

    fun formatJson(raw: String, indentSpaces: Int = 2): Result<String> = runCatching {
        val s = raw.trim()
        require(s.startsWith("{") || s.startsWith("[")) { "JSON must start with { or [" }
        val out = StringBuilder(s.length * 2)
        var indent = 0
        var inString = false
        var escaped = false
        fun appendIndent() {
            out.append('\n')
            repeat(indent * indentSpaces) { out.append(' ') }
        }
        for (ch in s) {
            if (escaped) {
                out.append(ch)
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                out.append(ch)
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                out.append(ch)
                continue
            }
            if (inString) {
                out.append(ch)
                continue
            }
            when (ch) {
                '{', '[' -> {
                    out.append(ch)
                    indent++
                    appendIndent()
                }
                '}', ']' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    appendIndent()
                    out.append(ch)
                }
                ',' -> {
                    out.append(ch)
                    appendIndent()
                }
                ':' -> out.append(": ")
                ' ', '\n', '\r', '\t' -> Unit
                else -> out.append(ch)
            }
        }
        out.toString()
    }
}

class MarketAndTerminalEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLiveMarkets(): MarketSnapshot = withContext(Dispatchers.IO) {
        coroutineScope {
            val fxDeferred = async { fetchExchangeRates() }
            val cryptoDeferred = async { fetchCryptoPrices() }

            val fx = fxDeferred.await()
            val crypto = cryptoDeferred.await()
            val note = buildString {
                if (fx.isEmpty()) append("FX offline ")
                if (crypto.isEmpty()) append("Crypto offline ")
                if (fx.isNotEmpty() && crypto.isNotEmpty()) append("Live feeds synced (Open ER-API & CoinGecko)")
            }.trim()

            MarketSnapshot(
                fxBase = "USD",
                fxRates = fx,
                cryptoTickers = crypto,
                fetchedAtMillis = System.currentTimeMillis(),
                statusNote = note
            )
        }
    }

    private fun fetchExchangeRates(): Map<String, Double> = runCatching {
        val req = Request.Builder()
            .url("https://open.er-api.com/v6/latest/USD")
            .header("User-Agent", "ARFIN-AI/2.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyMap()
            val root = JSONObject(resp.body?.string().orEmpty())
            val ratesObj = root.optJSONObject("rates") ?: return emptyMap()
            val targets = listOf("USD", "BDT", "INR", "EUR", "GBP", "JPY", "AUD", "CAD", "AED", "SAR", "SGD", "MYR")
            buildMap {
                targets.forEach { code ->
                    val v = ratesObj.optDouble(code, -1.0)
                    if (v > 0.0) put(code, v)
                }
            }
        }
    }.getOrDefault(emptyMap())

    private fun fetchCryptoPrices(): List<CryptoTicker> = runCatching {
        val req = Request.Builder()
            .url("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana,binancecoin,ripple,dogecoin&vs_currencies=usd&include_24hr_change=true")
            .header("User-Agent", "ARFIN-AI/2.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val root = JSONObject(resp.body?.string().orEmpty())
            val meta = listOf(
                Triple("bitcoin", "BTC", "Bitcoin"),
                Triple("ethereum", "ETH", "Ethereum"),
                Triple("solana", "SOL", "Solana"),
                Triple("binancecoin", "BNB", "BNB"),
                Triple("ripple", "XRP", "XRP"),
                Triple("dogecoin", "DOGE", "Dogecoin")
            )
            meta.mapNotNull { (id, sym, name) ->
                val obj = root.optJSONObject(id) ?: return@mapNotNull null
                CryptoTicker(
                    id = id,
                    symbol = sym,
                    name = name,
                    priceUsd = obj.optDouble("usd", 0.0),
                    change24hPct = obj.optDouble("usd_24h_change", 0.0)
                )
            }
        }
    }.getOrDefault(emptyList())

    suspend fun runSafeShellCommand(rawCommand: String, workingDir: File): String = withContext(Dispatchers.IO) {
        val trimmed = rawCommand.trim()
        if (trimmed.isBlank()) return@withContext ""
        if (trimmed.equals("help", ignoreCase = true)) {
            return@withContext """
                Available Safe Android Shell Commands:
                • uname -a        (Kernel & architecture)
                • getprop         (Android system properties)
                • df -h           (Storage partition usage)
                • uptime          (Device uptime & load)
                • date            (Current system timestamp)
                • id              (App UID / sandbox identity)
                • ls -la          (List workspace files)
                • pwd             (Current directory)
                • echo <text>     (Print text)
                • ping -c 2 <host>(Network latency test)
                • clear           (Clear terminal buffer)
            """.trimIndent()
        }

        // Tokenize and run inside app sandbox with strict blocked dangerous patterns
        val blocked = listOf("rm -rf", "mkfs", "dd if=", ":(){", "reboot", "su ", "chmod 777 /")
        if (blocked.any { trimmed.lowercase().contains(it) }) {
            return@withContext "Blocked for device safety: destructive system command."
        }

        runCatching {
            val pb = ProcessBuilder("/system/bin/sh", "-c", trimmed)
                .directory(workingDir)
                .redirectErrorStream(true)
            val proc = pb.start()
            val finished = proc.waitFor(8, TimeUnit.SECONDS)
            val output = proc.inputStream.bufferedReader().readText().take(8000)
            if (!finished) {
                proc.destroyForcibly()
                "$output\n[Timed out after 8s]"
            } else {
                output.ifBlank { "(exit code ${proc.exitValue()}, no output)" }
            }
        }.getOrElse { err ->
            "Shell error: ${err.localizedMessage ?: err.javaClass.simpleName}"
        }
    }
}
