package com.susobhandash.utilities.link

/**
 * Minimal RFC-8259 JSON parser and serializer with zero Android/third-party runtime dependencies,
 * guaranteeing identical execution on Android devices and JVM unit tests.
 */
object MiniJson {

    fun parseObject(raw: String): Map<String, Any?> {
        val parser = Parser(raw)
        val value = parser.readValue()
        parser.skipWhitespace()
        require(parser.isAtEnd) { "Unexpected trailing characters in JSON" }
        @Suppress("UNCHECKED_CAST")
        return value as? Map<String, Any?> ?: error("Expected JSON object")
    }

    fun encodeObject(map: Map<String, Any?>): String {
        val sb = StringBuilder(256)
        writeValue(sb, map)
        return sb.toString()
    }

    fun encodeArray(list: List<Any?>): String {
        val sb = StringBuilder(256)
        writeValue(sb, list)
        return sb.toString()
    }

    fun parseArray(raw: String): List<Any?> {
        val parser = Parser(raw)
        val value = parser.readValue()
        parser.skipWhitespace()
        require(parser.isAtEnd) { "Unexpected trailing characters in JSON" }
        @Suppress("UNCHECKED_CAST")
        return value as? List<Any?> ?: error("Expected JSON array")
    }

    private fun writeValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Int -> sb.append(value)
            is Long -> sb.append(value)
            is Double -> {
                require(value.isFinite()) { "Non-finite JSON number" }
                sb.append(value)
            }
            is Float -> {
                require(value.isFinite()) { "Non-finite JSON number" }
                sb.append(value)
            }
            is String -> writeString(sb, value)
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (k !is String) continue
                    if (!first) sb.append(',')
                    first = false
                    writeString(sb, k)
                    sb.append(':')
                    writeValue(sb, v)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (item in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeValue(sb, item)
                }
                sb.append(']')
            }
            else -> writeString(sb, value.toString())
        }
    }

    private fun writeString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
    }

    private class Parser(private val src: String) {
        private var pos = 0

        val isAtEnd: Boolean
            get() = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }

        fun readValue(depth: Int = 0): Any? {
            require(depth <= 32) { "JSON nesting exceeds max depth" }
            skipWhitespace()
            require(pos < src.length) { "Unexpected end of JSON" }
            return when (val ch = src[pos]) {
                '{' -> readObject(depth + 1)
                '[' -> readArray(depth + 1)
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                '-', in '0'..'9' -> readNumber()
                else -> error("Unexpected token '$ch' at $pos")
            }
        }

        private fun readObject(depth: Int): Map<String, Any?> {
            pos++ // '{'
            skipWhitespace()
            val out = LinkedHashMap<String, Any?>()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return out
            }
            while (true) {
                skipWhitespace()
                require(pos < src.length && src[pos] == '"') { "Expected JSON object key at $pos" }
                val key = readString()
                skipWhitespace()
                require(pos < src.length && src[pos] == ':') { "Expected ':' at $pos" }
                pos++
                val value = readValue(depth)
                out[key] = value
                skipWhitespace()
                require(pos < src.length) { "Unterminated JSON object" }
                when (src[pos++]) {
                    ',' -> continue
                    '}' -> return out
                    else -> error("Expected ',' or '}' at ${pos - 1}")
                }
            }
        }

        private fun readArray(depth: Int): List<Any?> {
            pos++ // '['
            skipWhitespace()
            val out = ArrayList<Any?>()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return out
            }
            while (true) {
                out.add(readValue(depth))
                skipWhitespace()
                require(pos < src.length) { "Unterminated JSON array" }
                when (src[pos++]) {
                    ',' -> continue
                    ']' -> return out
                    else -> error("Expected ',' or ']' at ${pos - 1}")
                }
            }
        }

        private fun readString(): String {
            require(src[pos] == '"') { "Expected '\"' at $pos" }
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    require(pos < src.length) { "Unterminated escape sequence" }
                    when (val esc = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            require(pos + 4 <= src.length) { "Invalid unicode escape" }
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> error("Unsupported escape '\\$esc'")
                    }
                } else {
                    sb.append(ch)
                }
            }
            error("Unterminated JSON string")
        }

        private fun readLiteral(expected: String, value: Any?): Any? {
            require(src.startsWith(expected, pos)) { "Invalid literal at $pos" }
            pos += expected.length
            return value
        }

        private fun readNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            require(pos < src.length && src[pos] in '0'..'9') { "Invalid number at $start" }
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                require(pos < src.length && src[pos] in '0'..'9') { "Invalid fraction at $pos" }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                require(pos < src.length && src[pos] in '0'..'9') { "Invalid exponent at $pos" }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }
    }
}
