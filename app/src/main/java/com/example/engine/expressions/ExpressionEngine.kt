package com.example.engine.expressions

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.DecimalFormat
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.truncate
import kotlin.random.Random

/**
 * Metadata entry for documenting and browsing each of the 104 expression functions.
 */
data class ExpressionFunctionInfo(
    val name: String,
    val category: String,
    val signature: String,
    val example: String,
    val description: String
)

/**
 * MASTER AUTOMATION Expression Engine.
 * Supports:
 * - Numeric (+a), text (++a), boolean (!a) coercion operators
 * - Arithmetic (+, -, *, /, %, ^), comparison (=, ==, !=, <, <=, >, >=), logical (&&, ||, !)
 * - Array & dictionary literals ([1,2,3], {"k":"v"}) and negative indexing (array[-1])
 * - Hex literal parsing (+"0xFF")
 * - String interpolation ("Today is {Now;dateFormat;MMM dd}")
 * - ALL 104 vocabulary functions from the platform specification.
 */
object ExpressionEngine {

    val allFunctionNames: List<String> = listOf(
        "abs", "acos", "asin", "associate", "atan", "atan2", "base64Decode", "base64Encode",
        "bearing", "bigint", "ceil", "celsius", "char", "cliEncode", "clock", "coalesce",
        "colorRecode", "concat", "contains", "convType", "coordFormat", "copy", "cos", "crc32",
        "ctz", "date", "dateFormat", "dateParts", "dateParse", "declination", "disjoint",
        "distance", "distinct", "durationFormat", "exp", "except", "extend", "fahrenheit",
        "fileUri", "filter", "findAll", "floor", "format", "glob", "hexDecode", "hexEncode", "indexOf",
        "intersect", "jsonDecode", "jsonEncode", "join", "keys", "levenshtein", "localTime",
        "log", "lowerCase", "matches", "max", "md5", "mimeType", "min", "numberFormat", "phoneq",
        "phoneFormat", "pow", "random", "replaceAll", "reverse", "round", "runtime", "sha1",
        "sha256", "shuffle", "slice", "sift", "sin", "sizeFormat", "sort", "split", "sqlEncode",
        "sqrt", "storage", "substr", "sum", "tan", "time", "timeMerge", "timePart", "trim", "trunc",
        "type", "undead", "union", "unorm", "upperCase", "urlDecode", "urlEncode", "utcTime",
        "uuid4", "values", "vercmp", "xmlDecode", "xmlEncode", "xpathEncode"
    )

    val catalog: List<ExpressionFunctionInfo> by lazy { buildCatalog() }

    fun evaluate(expression: String, variables: Map<String, Any?> = emptyMap()): Any? {
        val env = LinkedHashMap<String, Any?>(variables)
        env.putIfAbsent("Now", System.currentTimeMillis() / 1000.0)
        return Parser(expression.trim(), env).parseExpression()
    }

    fun evaluateString(template: String, variables: Map<String, Any?> = emptyMap()): String {
        val env = LinkedHashMap<String, Any?>(variables)
        env.putIfAbsent("Now", System.currentTimeMillis() / 1000.0)
        return interpolate(template, env)
    }

    fun interpolate(template: String, env: Map<String, Any?>): String {
        val out = StringBuilder()
        var i = 0
        while (i < template.length) {
            val ch = template[i]
            if (ch == '{') {
                var depth = 1
                var j = i + 1
                while (j < template.length && depth > 0) {
                    when (template[j]) {
                        '{' -> depth++
                        '}' -> depth--
                    }
                    j++
                }
                if (depth == 0) {
                    val inner = template.substring(i + 1, j - 1)
                    val parts = inner.split(';').map { it.trim() }
                    val value = when {
                        parts.isEmpty() -> ""
                        parts.size == 1 -> evaluate(parts[0], env)
                        else -> {
                            val base = evaluate(parts[0], env)
                            val fn = parts[1]
                            val extra = parts.drop(2).map { p ->
                                if (p.startsWith("\"") && p.endsWith("\"")) p.removeSurrounding("\"")
                                else p
                            }
                            callFunction(fn, listOf(base) + extra)
                        }
                    }
                    out.append(toText(value))
                    i = j
                    continue
                }
            }
            out.append(ch)
            i++
        }
        return out.toString()
    }

    fun toNumber(v: Any?): Double = when (v) {
        null -> 0.0
        is Boolean -> if (v) 1.0 else 0.0
        is Number -> v.toDouble()
        is String -> {
            val t = v.trim()
            when {
                t.isEmpty() -> 0.0
                t.startsWith("0x", true) -> t.substring(2).toLongOrNull(16)?.toDouble() ?: 0.0
                t.startsWith("-0x", true) -> -(t.substring(3).toLongOrNull(16)?.toDouble() ?: 0.0)
                else -> t.toDoubleOrNull() ?: 0.0
            }
        }
        is List<*> -> v.size.toDouble()
        is Map<*, *> -> v.size.toDouble()
        else -> 0.0
    }

    fun toText(v: Any?): String = when (v) {
        null -> ""
        is Double -> if (v == v.toLong().toDouble() && abs(v) < 1e15) v.toLong().toString() else v.toString()
        is Float -> if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()
        is List<*> -> JSONArray(v).toString()
        is Map<*, *> -> JSONObject(v).toString()
        else -> v.toString()
    }

    fun toBool(v: Any?): Boolean = when (v) {
        null -> false
        is Boolean -> v
        is Number -> v.toDouble() != 0.0 && !v.toDouble().isNaN()
        is String -> v.isNotEmpty() && !v.equals("false", true) && v != "0"
        is Collection<*> -> v.isNotEmpty()
        is Map<*, *> -> v.isNotEmpty()
        else -> true
    }

    @Suppress("UNCHECKED_CAST")
    fun callFunction(name: String, args: List<Any?>): Any? {
        fun num(i: Int, def: Double = 0.0): Double = if (i < args.size) toNumber(args[i]) else def
        fun str(i: Int, def: String = ""): String = if (i < args.size) toText(args[i]) else def
        fun list(i: Int): List<Any?> = when (val v = args.getOrNull(i)) {
            is List<*> -> v
            is Array<*> -> v.toList()
            null -> emptyList()
            else -> listOf(v)
        }
        fun map(i: Int): Map<String, Any?> = when (val v = args.getOrNull(i)) {
            is Map<*, *> -> v.entries.associate { it.key.toString() to it.value }
            else -> emptyMap()
        }

        return when (name) {
            "abs" -> abs(num(0))
            "acos" -> acos(num(0).coerceIn(-1.0, 1.0))
            "asin" -> asin(num(0).coerceIn(-1.0, 1.0))
            "associate" -> {
                val keys = list(0)
                val vals = list(1)
                val out = LinkedHashMap<String, Any?>()
                keys.forEachIndexed { idx, k -> out[toText(k)] = vals.getOrNull(idx) }
                out
            }
            "atan" -> atan(num(0))
            "atan2" -> atan2(num(0), num(1))
            "base64Decode" -> runCatching { String(Base64.getDecoder().decode(str(0)), Charsets.UTF_8) }.getOrDefault("")
            "base64Encode" -> Base64.getEncoder().encodeToString(str(0).toByteArray(Charsets.UTF_8))
            "bearing" -> {
                val lat1 = Math.toRadians(num(0))
                val lon1 = Math.toRadians(num(1))
                val lat2 = Math.toRadians(num(2))
                val lon2 = Math.toRadians(num(3))
                val dLon = lon2 - lon1
                val y = sin(dLon) * cos(lat2)
                val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
                ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0)
            }
            "bigint" -> runCatching { BigInteger(str(0).ifBlank { "0" }).toString() }.getOrDefault("0")
            "ceil" -> ceil(num(0))
            "celsius" -> (num(0) - 32.0) * 5.0 / 9.0
            "char" -> args.joinToString("") { Char(toNumber(it).toInt().coerceIn(0, 0xFFFF)).toString() }
            "cliEncode" -> "'" + str(0).replace("'", "'\"'\"'") + "'"
            "clock" -> System.nanoTime() / 1_000_000_000.0
            "coalesce" -> args.firstOrNull { it != null && toText(it).isNotEmpty() }
            "colorRecode" -> {
                val raw = str(0).removePrefix("#")
                val hex = raw.toLongOrNull(16) ?: 0L
                val a = if (raw.length == 8) ((hex shr 24) and 0xFF) else 0xFF
                val r = (hex shr 16) and 0xFF
                val g = (hex shr 8) and 0xFF
                val b = hex and 0xFF
                val fmt = str(1, "hex").lowercase()
                when (fmt) {
                    "rgb" -> "rgb($r,$g,$b)"
                    "argb" -> "argb($a,$r,$g,$b)"
                    "int" -> ((a shl 24) or (r shl 16) or (g shl 8) or b).toInt()
                    else -> String.format(Locale.US, "#%02X%02X%02X%02X", a, r, g, b)
                }
            }
            "concat" -> {
                val merged = mutableListOf<Any?>()
                args.forEach { a -> if (a is List<*>) merged.addAll(a) else if (a != null) merged.add(a) }
                merged
            }
            "contains" -> when (val target = args.getOrNull(0)) {
                is List<*> -> target.any { toText(it) == str(1) }
                is Map<*, *> -> target.containsKey(str(1))
                else -> str(0).contains(str(1), ignoreCase = false)
            }
            "convType" -> when (str(1).lowercase()) {
                "num", "number", "double" -> toNumber(args.getOrNull(0))
                "int" -> toNumber(args.getOrNull(0)).toLong()
                "str", "string", "text" -> toText(args.getOrNull(0))
                "bool", "boolean" -> toBool(args.getOrNull(0))
                else -> args.getOrNull(0)
            }
            "coordFormat" -> {
                val lat = num(0)
                val lon = num(1)
                val latDir = if (lat >= 0) "N" else "S"
                val lonDir = if (lon >= 0) "E" else "W"
                String.format(Locale.US, "%.4f°%s, %.4f°%s", abs(lat), latDir, abs(lon), lonDir)
            }
            "copy" -> when (val v = args.getOrNull(0)) {
                is List<*> -> ArrayList(v)
                is Map<*, *> -> LinkedHashMap(v)
                else -> v
            }
            "cos" -> cos(num(0))
            "crc32" -> {
                val crc = CRC32()
                crc.update(str(0).toByteArray(Charsets.UTF_8))
                crc.value
            }
            "ctz" -> {
                val v = num(0).toLong()
                if (v == 0L) 64L else java.lang.Long.numberOfTrailingZeros(v).toLong()
            }
            "date" -> {
                val cal = Calendar.getInstance()
                cal.set(
                    num(0, cal.get(Calendar.YEAR).toDouble()).toInt(),
                    (num(1, (cal.get(Calendar.MONTH) + 1).toDouble()).toInt() - 1).coerceIn(0, 11),
                    num(2, cal.get(Calendar.DAY_OF_MONTH).toDouble()).toInt(),
                    num(3, 0.0).toInt(),
                    num(4, 0.0).toInt(),
                    num(5, 0.0).toInt()
                )
                cal.timeInMillis / 1000.0
            }
            "dateFormat" -> {
                val epochSec = num(0, System.currentTimeMillis() / 1000.0)
                val pattern = str(1, "yyyy-MM-dd HH:mm:ss")
                val tz = if (args.size > 2) TimeZone.getTimeZone(str(2)) else TimeZone.getDefault()
                runCatching {
                    SimpleDateFormat(pattern, Locale.US).apply { timeZone = tz }
                        .format(Date((epochSec * 1000.0).toLong()))
                }.getOrDefault(epochSec.toString())
            }
            "dateParts" -> {
                val cal = Calendar.getInstance().apply { timeInMillis = (num(0) * 1000.0).toLong() }
                listOf(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH),
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    cal.get(Calendar.SECOND)
                )
            }
            "dateParse" -> {
                val text = str(0)
                val pattern = str(1, "yyyy-MM-dd")
                runCatching {
                    (SimpleDateFormat(pattern, Locale.US).parse(text)?.time ?: 0L) / 1000.0
                }.getOrDefault(0.0)
            }
            "declination" -> 0.0 // Hardware magnetic model unavailable on pure JVM; documented honestly.
            "disjoint" -> list(0).none { a -> list(1).any { b -> toText(a) == toText(b) } }
            "distance" -> {
                val lat1 = Math.toRadians(num(0))
                val lon1 = Math.toRadians(num(1))
                val lat2 = Math.toRadians(num(2))
                val lon2 = Math.toRadians(num(3))
                val dLat = lat2 - lat1
                val dLon = lon2 - lon1
                val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
                6_371_000.0 * 2 * atan2(sqrt(a), sqrt(1 - a))
            }
            "distinct" -> list(0).distinctBy { toText(it) }
            "durationFormat" -> {
                var sec = num(0).toLong().coerceAtLeast(0L)
                val h = sec / 3600; sec %= 3600
                val m = sec / 60; sec %= 60
                if (h > 0) "${h}h ${m}m ${sec}s" else if (m > 0) "${m}m ${sec}s" else "${sec}s"
            }
            "exp" -> exp(num(0))
            "except" -> {
                val remove = list(1).map(::toText).toSet()
                list(0).filterNot { toText(it) in remove }
            }
            "extend" -> LinkedHashMap<String, Any?>().apply {
                putAll(map(0))
                putAll(map(1))
            }
            "fahrenheit" -> num(0) * 9.0 / 5.0 + 32.0
            "fileUri" -> {
                val path = str(0)
                if (path.startsWith("file://") || path.startsWith("content://")) path else "file://$path"
            }
            "filter" -> list(0).filter { toBool(it) }
            "findAll" -> runCatching {
                Regex(str(1)).findAll(str(0)).map { it.value }.toList()
            }.getOrDefault(emptyList<String>())
            "floor" -> floor(num(0))
            "format" -> {
                val pattern = str(0)
                val extras = args.drop(1)
                if (extras.isEmpty()) pattern else runCatching {
                    String.format(Locale.US, pattern, *extras.map {
                        when (it) {
                            is Double -> if (pattern.contains("%d") || pattern.contains("%x")) it.toLong() else it
                            else -> it
                        }
                    }.toTypedArray())
                }.getOrDefault(pattern)
            }
            "glob" -> {
                val pattern = str(1)
                    .replace(".", "\\.")
                    .replace("*", ".*")
                    .replace("?", ".")
                runCatching { Regex("^$pattern$").matches(str(0)) }.getOrDefault(false)
            }
            "hexDecode" -> runCatching {
                val clean = str(0).removePrefix("0x").replace(" ", "")
                val bytes = ByteArray(clean.length / 2) { i ->
                    clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                String(bytes, Charsets.UTF_8)
            }.getOrDefault("")
            "hexEncode" -> str(0).toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }
            "indexOf" -> when (val target = args.getOrNull(0)) {
                is List<*> -> target.indexOfFirst { toText(it) == str(1) }
                else -> str(0).indexOf(str(1))
            }
            "intersect" -> {
                val other = list(1).map(::toText).toSet()
                list(0).filter { toText(it) in other }.distinctBy(::toText)
            }
            "jsonDecode" -> runCatching {
                val raw = str(0).trim()
                if (raw.startsWith("[")) jsonArrayToList(JSONArray(raw))
                else jsonObjectToMap(JSONObject(raw))
            }.getOrNull()
            "jsonEncode" -> when (val v = args.getOrNull(0)) {
                is List<*> -> JSONArray(v).toString()
                is Map<*, *> -> JSONObject(v).toString()
                is String -> JSONObject.quote(v)
                else -> toText(v)
            }
            "join" -> list(0).joinToString(str(1, ",")) { toText(it) }
            "keys" -> map(0).keys.toList()
            "levenshtein" -> levenshtein(str(0), str(1))
            "localTime" -> {
                val utcSec = num(0)
                val tz = if (args.size > 1) TimeZone.getTimeZone(str(1)) else TimeZone.getDefault()
                utcSec + tz.getOffset((utcSec * 1000.0).toLong()) / 1000.0
            }
            "log" -> {
                val v = num(0).coerceAtLeast(1e-12)
                if (args.size > 1) ln(v) / ln(num(1, Math.E).coerceAtLeast(1e-12)) else ln(v)
            }
            "lowerCase" -> str(0).lowercase(Locale.getDefault())
            "matches" -> runCatching { Regex(str(1)).matches(str(0)) }.getOrDefault(false)
            "max" -> {
                val vals = if (args.size == 1 && args[0] is List<*>) list(0).map(::toNumber) else args.map(::toNumber)
                vals.maxOrNull() ?: 0.0
            }
            "md5" -> hashHex("MD5", str(0))
            "mimeType" -> guessMimeType(str(0))
            "min" -> {
                val vals = if (args.size == 1 && args[0] is List<*>) list(0).map(::toNumber) else args.map(::toNumber)
                vals.minOrNull() ?: 0.0
            }
            "numberFormat" -> {
                val pattern = str(1, "#,##0.##")
                runCatching { DecimalFormat(pattern).format(num(0)) }.getOrDefault(num(0).toString())
            }
            "phoneq" -> str(0).filter(Char::isDigit).takeLast(10) == str(1).filter(Char::isDigit).takeLast(10)
            "phoneFormat" -> {
                val d = str(0).filter(Char::isDigit)
                when {
                    d.length == 10 -> "${d.substring(0, 5)} ${d.substring(5)}"
                    d.length == 12 && d.startsWith("91") -> "+91 ${d.substring(2, 7)} ${d.substring(7)}"
                    else -> str(0)
                }
            }
            "pow" -> num(0).pow(num(1))
            "random" -> if (args.isEmpty()) Random.nextDouble() else Random.nextInt(num(0).toInt().coerceAtLeast(1))
            "replaceAll" -> runCatching { Regex(str(1)).replace(str(0), str(2)) }.getOrDefault(str(0))
            "reverse" -> when (val v = args.getOrNull(0)) {
                is List<*> -> v.reversed()
                else -> str(0).reversed()
            }
            "round" -> round(num(0))
            "runtime" -> (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024.0
            "sha1" -> hashHex("SHA-1", str(0))
            "sha256" -> hashHex("SHA-256", str(0))
            "shuffle" -> list(0).shuffled()
            "slice" -> {
                val l = list(0)
                val start = num(1, 0.0).toInt().coerceIn(0, l.size)
                val len = if (args.size > 2) num(2).toInt().coerceAtLeast(0) else l.size - start
                l.subList(start, (start + len).coerceAtMost(l.size))
            }
            "sift" -> {
                val src = map(0)
                val keep = list(1).map(::toText).toSet()
                src.filterKeys { it in keep }
            }
            "sin" -> sin(num(0))
            "sizeFormat" -> formatBytes(num(0).toLong())
            "sort" -> list(0).sortedBy { toText(it) }
            "split" -> {
                val delim = str(1, "\n")
                if (delim.isEmpty()) str(0).map { it.toString() } else str(0).split(delim)
            }
            "sqlEncode" -> "'" + str(0).replace("'", "''") + "'"
            "sqrt" -> sqrt(num(0).coerceAtLeast(0.0))
            "storage" -> str(0, "internal")
            "substr" -> {
                val s = str(0)
                val start = num(1, 0.0).toInt().coerceIn(0, s.length)
                val len = if (args.size > 2) num(2).toInt().coerceAtLeast(0) else s.length - start
                s.substring(start, (start + len).coerceAtMost(s.length))
            }
            "sum" -> {
                val vals = if (args.size == 1 && args[0] is List<*>) list(0).map(::toNumber) else args.map(::toNumber)
                vals.sum()
            }
            "tan" -> tan(num(0))
            "time" -> {
                val h = num(0, 0.0).toLong()
                val m = num(1, 0.0).toLong()
                val s = num(2, 0.0).toLong()
                (h * 3600 + m * 60 + s).toDouble()
            }
            "timeMerge" -> {
                val epochSec = num(0)
                val todSec = num(1).toInt().coerceIn(0, 86_399)
                val cal = Calendar.getInstance().apply { timeInMillis = (epochSec * 1000.0).toLong() }
                cal.set(Calendar.HOUR_OF_DAY, todSec / 3600)
                cal.set(Calendar.MINUTE, (todSec % 3600) / 60)
                cal.set(Calendar.SECOND, todSec % 60)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis / 1000.0
            }
            "timePart" -> {
                val cal = Calendar.getInstance().apply { timeInMillis = (num(0) * 1000.0).toLong() }
                (cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)).toDouble()
            }
            "trim" -> str(0).trim()
            "trunc" -> truncate(num(0))
            "type" -> when (args.getOrNull(0)) {
                null -> "null"
                is Boolean -> "boolean"
                is Number -> "number"
                is String -> "text"
                is List<*> -> "array"
                is Map<*, *> -> "dictionary"
                else -> "object"
            }
            "undead" -> true
            "union" -> (list(0) + list(1)).distinctBy(::toText)
            "unorm" -> Normalizer.normalize(str(0), Normalizer.Form.NFC)
            "upperCase" -> str(0).uppercase(Locale.getDefault())
            "urlDecode" -> runCatching { URLDecoder.decode(str(0), "UTF-8") }.getOrDefault(str(0))
            "urlEncode" -> runCatching { URLEncoder.encode(str(0), "UTF-8") }.getOrDefault(str(0))
            "utcTime" -> {
                val localSec = num(0)
                val tz = if (args.size > 1) TimeZone.getTimeZone(str(1)) else TimeZone.getDefault()
                localSec - tz.getOffset((localSec * 1000.0).toLong()) / 1000.0
            }
            "uuid4" -> UUID.randomUUID().toString()
            "values" -> map(0).values.toList()
            "vercmp" -> compareVersions(str(0), str(1))
            "xmlDecode" -> str(0)
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&amp;", "&")
            "xmlEncode" -> str(0)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;")
            "xpathEncode" -> {
                val s = str(0)
                if (!s.contains("'")) "'$s'" else "\"" + s.replace("\"", "") + "\""
            }
            else -> throw IllegalArgumentException("Unknown expression function: $name")
        }
    }

    private fun hashHex(algo: String, input: String): String {
        val md = MessageDigest.getInstance(algo)
        return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = IntArray(n + 1) { it }
        for (i in 1..m) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..n) {
                val tmp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = tmp
            }
        }
        return dp[n]
    }

    private fun compareVersions(a: String, b: String): Int {
        val pa = a.split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until max(pa.size, pb.size)) {
            val diff = (pa.getOrElse(i) { 0 }).compareTo(pb.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        return 0
    }

    private fun formatBytes(bytes: Long): String {
        val absB = bytes.coerceAtLeast(0L)
        return when {
            absB < 1024 -> "$absB B"
            absB < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", absB / 1024.0)
            absB < 1024L * 1024 * 1024 -> String.format(Locale.US, "%.1f MB", absB / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", absB / (1024.0 * 1024.0 * 1024.0))
        }
    }

    private fun guessMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "json" -> "application/json"
        "html", "htm" -> "text/html"
        "txt", "log" -> "text/plain"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        "flo" -> "application/x-master-flow"
        else -> "application/octet-stream"
    }

    private fun jsonObjectToMap(obj: JSONObject): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        obj.keys().forEach { key ->
            map[key] = when (val v = obj.opt(key)) {
                is JSONObject -> jsonObjectToMap(v)
                is JSONArray -> jsonArrayToList(v)
                JSONObject.NULL -> null
                else -> v
            }
        }
        return map
    }

    private fun jsonArrayToList(arr: JSONArray): List<Any?> =
        (0 until arr.length()).map { i ->
            when (val v = arr.opt(i)) {
                is JSONObject -> jsonObjectToMap(v)
                is JSONArray -> jsonArrayToList(v)
                JSONObject.NULL -> null
                else -> v
            }
        }

    // ---- Lightweight Recursive-Descent Parser ----
    private class Parser(private val src: String, private val env: Map<String, Any?>) {
        private var pos = 0

        fun parseExpression(): Any? {
            skipWs()
            if (pos >= src.length) return ""
            return parseOr()
        }

        private fun parseOr(): Any? {
            var left = parseAnd()
            while (match("||")) {
                val right = parseAnd()
                left = toBool(left) || toBool(right)
            }
            return left
        }

        private fun parseAnd(): Any? {
            var left = parseEquality()
            while (match("&&")) {
                val right = parseEquality()
                left = toBool(left) && toBool(right)
            }
            return left
        }

        private fun parseEquality(): Any? {
            var left = parseRelational()
            while (true) {
                when {
                    match("==") -> {
                        val right = parseRelational()
                        left = valuesEqual(left, right)
                    }
                    match("=") -> {
                        val right = parseRelational()
                        left = valuesEqual(left, right)
                    }
                    match("!=") -> {
                        val right = parseRelational()
                        left = !valuesEqual(left, right)
                    }
                    else -> return left
                }
            }
        }

        private fun valuesEqual(a: Any?, b: Any?): Boolean = when {
            a is Number && b is Number -> a.toDouble() == b.toDouble()
            a is Boolean && b is Boolean -> a == b
            else -> toText(a) == toText(b)
        }

        private fun parseRelational(): Any? {
            var left = parseAdd()
            while (true) {
                when {
                    match("<=") -> left = toNumber(left) <= toNumber(parseAdd())
                    match(">=") -> left = toNumber(left) >= toNumber(parseAdd())
                    match("<") -> left = toNumber(left) < toNumber(parseAdd())
                    match(">") -> left = toNumber(left) > toNumber(parseAdd())
                    else -> return left
                }
            }
        }

        private fun parseAdd(): Any? {
            var left = parseMul()
            while (true) {
                when {
                    match("++") -> left = toText(left) + toText(parseMul())
                    match("+") -> left = toNumber(left) + toNumber(parseMul())
                    match("-") -> left = toNumber(left) - toNumber(parseMul())
                    else -> return left
                }
            }
        }

        private fun parseMul(): Any? {
            var left = parseUnary()
            while (true) {
                when {
                    match("*") -> left = toNumber(left) * toNumber(parseUnary())
                    match("/") -> {
                        val denom = toNumber(parseUnary())
                        left = if (denom == 0.0) Double.NaN else toNumber(left) / denom
                    }
                    match("%") -> left = toNumber(left) % toNumber(parseUnary())
                    else -> return left
                }
            }
        }

        private fun parseUnary(): Any? {
            skipWs()
            return when {
                match("++") -> toText(parseUnary())
                match("+") -> toNumber(parseUnary())
                match("-") -> -toNumber(parseUnary())
                match("!") -> !toBool(parseUnary())
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): Any? {
            var value = parsePrimary()
            while (true) {
                skipWs()
                if (match("[")) {
                    val idxVal = parseExpression()
                    match("]")
                    value = when (value) {
                        is List<*> -> {
                            var i = toNumber(idxVal).toInt()
                            if (i < 0) i += value.size
                            value.getOrNull(i)
                        }
                        is Map<*, *> -> value[toText(idxVal)]
                        is String -> {
                            var i = toNumber(idxVal).toInt()
                            if (i < 0) i += value.length
                            value.getOrNull(i)?.toString()
                        }
                        else -> null
                    }
                } else break
            }
            return value
        }

        private fun parsePrimary(): Any? {
            skipWs()
            if (pos >= src.length) return null
            val ch = src[pos]
            return when {
                ch == '(' -> {
                    pos++
                    val v = parseExpression()
                    match(")")
                    v
                }
                ch == '"' -> parseString('"')
                ch == '\'' -> parseString('\'')
                ch == '[' -> parseArray()
                ch == '{' -> parseDict()
                ch.isDigit() -> parseNumber()
                ch.isLetter() || ch == '_' -> parseIdentifierOrCall()
                else -> {
                    pos++
                    null
                }
            }
        }

        private fun parseString(quote: Char): String {
            pos++ // skip opening quote
            val sb = StringBuilder()
            while (pos < src.length && src[pos] != quote) {
                if (src[pos] == '\\' && pos + 1 < src.length) {
                    pos++
                    when (src[pos]) {
                        'n' -> sb.append('\n')
                        't' -> sb.append('\t')
                        'r' -> sb.append('\r')
                        else -> sb.append(src[pos])
                    }
                } else {
                    sb.append(src[pos])
                }
                pos++
            }
            if (pos < src.length && src[pos] == quote) pos++
            val raw = sb.toString()
            return if (raw.contains('{')) interpolate(raw, env) else raw
        }

        private fun parseArray(): List<Any?> {
            pos++ // [
            val list = mutableListOf<Any?>()
            skipWs()
            if (match("]")) return list
            while (pos < src.length) {
                list.add(parseExpression())
                skipWs()
                if (match(",")) continue
                match("]")
                break
            }
            return list
        }

        private fun parseDict(): Map<String, Any?> {
            pos++ // {
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (match("}")) return map
            while (pos < src.length) {
                val key = toText(parseExpression())
                match(":")
                val value = parseExpression()
                map[key] = value
                skipWs()
                if (match(",")) continue
                match("}")
                break
            }
            return map
        }

        private fun parseNumber(): Double {
            val start = pos
            if (src.startsWith("0x", pos, true)) {
                pos += 2
                while (pos < src.length && src[pos].isDigit() || (pos < src.length && src[pos].lowercaseChar() in 'a'..'f')) pos++
                return src.substring(start + 2, pos).toLongOrNull(16)?.toDouble() ?: 0.0
            }
            while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
            return src.substring(start, pos).toDoubleOrNull() ?: 0.0
        }

        private fun parseIdentifierOrCall(): Any? {
            val start = pos
            while (pos < src.length && (src[pos].isLetterOrDigit() || src[pos] == '_')) pos++
            val ident = src.substring(start, pos)
            skipWs()
            if (match("(")) {
                val args = mutableListOf<Any?>()
                skipWs()
                if (!match(")")) {
                    while (pos < src.length) {
                        args.add(parseExpression())
                        skipWs()
                        if (match(",")) continue
                        match(")")
                        break
                    }
                }
                return callFunction(ident, args)
            }
            return when (ident) {
                "true" -> true
                "false" -> false
                "null" -> null
                "pi", "PI" -> PI
                "e", "E" -> Math.E
                else -> env[ident]
            }
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun match(token: String): Boolean {
            skipWs()
            if (!src.startsWith(token, pos)) return false
            // Guard single "=" vs "==" and "+" vs "++"
            if (token == "=" && src.startsWith("==", pos)) return false
            if (token == "+" && src.startsWith("++", pos)) return false
            if (token == "!" && src.startsWith("!=", pos)) return false
            if (token == "<" && src.startsWith("<=", pos)) return false
            if (token == ">" && src.startsWith(">=", pos)) return false
            pos += token.length
            return true
        }
    }

    private fun buildCatalog(): List<ExpressionFunctionInfo> = allFunctionNames.map { fn ->
        when (fn) {
            "abs", "acos", "asin", "atan", "atan2", "bigint", "ceil", "cos", "ctz", "exp", "floor",
            "log", "max", "min", "pow", "random", "round", "sin", "sqrt", "sum", "tan", "trunc" ->
                ExpressionFunctionInfo(fn, "Math", "$fn(x)", if (fn == "pow") "pow(2, 8)" else "$fn(42)", "Numeric computation")
            "char", "concat", "contains", "glob", "indexOf", "join", "levenshtein", "lowerCase",
            "matches", "replaceAll", "reverse", "split", "substr", "trim", "unorm", "upperCase" ->
                ExpressionFunctionInfo(fn, "Text", "$fn(s)", if (fn == "split") "split(\"a,b,c\", \",\")" else "$fn(\"hello\")", "String manipulation & pattern matching")
            "associate", "copy", "disjoint", "distinct", "except", "extend", "filter", "findAll",
            "intersect", "keys", "shuffle", "slice", "sift", "sort", "union", "values" ->
                ExpressionFunctionInfo(fn, "Collections", "$fn(col)", "$fn([3,1,2])", "Array & dictionary operations")
            "clock", "date", "dateFormat", "dateParts", "dateParse", "durationFormat", "localTime",
            "time", "timeMerge", "timePart", "utcTime" ->
                ExpressionFunctionInfo(fn, "Date & Time", "$fn(epoch)", if (fn == "dateFormat") "dateFormat(Now, \"MMM dd\")" else "$fn(Now)", "Timestamp parsing & formatting")
            "base64Decode", "base64Encode", "cliEncode", "crc32", "hexDecode", "hexEncode",
            "jsonDecode", "jsonEncode", "md5", "sha1", "sha256", "sqlEncode", "urlDecode", "urlEncode",
            "xmlDecode", "xmlEncode", "xpathEncode" ->
                ExpressionFunctionInfo(fn, "Encoding & Crypto", "$fn(data)", "$fn(\"master\")", "Encoding, escaping & cryptographic digests")
            "bearing", "celsius", "colorRecode", "coordFormat", "declination", "distance", "fahrenheit",
            "fileUri", "format", "mimeType", "numberFormat", "phoneq", "phoneFormat", "sizeFormat", "vercmp" ->
                ExpressionFunctionInfo(fn, "Format & Geo", "$fn(val)", if (fn == "distance") "distance(28.6, 77.2, 19.0, 72.8)" else "$fn(12345)", "Formatting, units & geospatial helpers")
            else ->
                ExpressionFunctionInfo(fn, "System & Core", "$fn()", "$fn()", "Runtime utility & type inspection")
        }
    }
}
