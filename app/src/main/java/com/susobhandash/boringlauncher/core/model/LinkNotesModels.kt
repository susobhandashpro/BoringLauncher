package com.susobhandash.boringlauncher.core.model

import java.util.UUID

/**
 * Single captured web link or pinned browser shortcut stored in the Link Notes widget.
 */
data class LinkNoteItem(
    val id: String,
    val title: String,
    val url: String? = null,
    val packageName: String? = null,
    val shortcutId: String? = null,
    val userSerial: Long = 0L,
    val sourceLabel: String? = null,
    val note: String? = null,
    val createdAtEpochMs: Long = 0L
) {
    val hasDirectUrl: Boolean
        get() = !url.isNullOrBlank()

    val hasShortcutReference: Boolean
        get() = !packageName.isNullOrBlank() && !shortcutId.isNullOrBlank()
}

/**
 * Pure-Kotlin JSON codec, URL extractor, and plain-text manual backup formatter for Link Notes.
 * Persisted inside `scribble_notes` under [LINK_NOTES_PLACEMENT_ID] so Room v8 schema and
 * `LauncherBackupManager` JSON export/import remain automatically compatible.
 */
object LinkNotesCodec {

    const val LINK_NOTES_PLACEMENT_ID = -200L

    private val HTTP_URL_REGEX = Regex("""https?://[^\s<>"'\)\]]+""", RegexOption.IGNORE_CASE)

    fun extractHttpUrl(vararg candidates: String?): String? {
        for (candidate in candidates) {
            if (candidate.isNullOrBlank()) continue
            val match = HTTP_URL_REGEX.find(candidate) ?: continue
            val cleaned = match.value.trimEnd('.', ',', ';', ')', ']', '>', '"', '\'')
            if (cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true)
            ) {
                return cleaned
            }
        }
        return null
    }

    fun normalizeUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val extracted = extractHttpUrl(trimmed)
        if (extracted != null) return extracted
        if (!trimmed.contains("://") && trimmed.contains('.') && !trimmed.contains(' ')) {
            return "https://$trimmed"
        }
        return trimmed
    }

    fun upsertLink(
        existing: List<LinkNoteItem>,
        title: String,
        url: String?,
        packageName: String? = null,
        shortcutId: String? = null,
        userSerial: Long = 0L,
        sourceLabel: String? = null,
        note: String? = null,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<LinkNoteItem> {
        val normalizedUrl = normalizeUrl(url)
        val cleanTitle = title.trim().ifBlank {
            normalizedUrl ?: sourceLabel?.takeIf { it.isNotBlank() } ?: "Saved Link"
        }
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPkg = packageName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanShortcutId = shortcutId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanSource = sourceLabel?.trim()?.takeIf { it.isNotEmpty() }

        val matchIndex = existing.indexOfFirst { item ->
            when {
                normalizedUrl != null && !item.url.isNullOrBlank() ->
                    item.url.equals(normalizedUrl, ignoreCase = true)
                cleanPkg != null && cleanShortcutId != null &&
                    item.packageName == cleanPkg &&
                    item.shortcutId == cleanShortcutId &&
                    item.userSerial == userSerial -> true
                else -> false
            }
        }

        if (matchIndex >= 0) {
            val prev = existing[matchIndex]
            val merged = prev.copy(
                title = cleanTitle.ifBlank { prev.title },
                url = normalizedUrl ?: prev.url,
                packageName = cleanPkg ?: prev.packageName,
                shortcutId = cleanShortcutId ?: prev.shortcutId,
                userSerial = if (cleanShortcutId != null) userSerial else prev.userSerial,
                sourceLabel = cleanSource ?: prev.sourceLabel,
                note = cleanNote ?: prev.note,
                createdAtEpochMs = nowEpochMs
            )
            return listOf(merged) + existing.filterIndexed { idx, _ -> idx != matchIndex }
        }

        val created = LinkNoteItem(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            url = normalizedUrl,
            packageName = cleanPkg,
            shortcutId = cleanShortcutId,
            userSerial = userSerial,
            sourceLabel = cleanSource,
            note = cleanNote,
            createdAtEpochMs = nowEpochMs
        )
        return listOf(created) + existing
    }

    fun updateLink(
        existing: List<LinkNoteItem>,
        id: String,
        title: String,
        url: String?,
        note: String?
    ): List<LinkNoteItem> {
        val normalizedUrl = normalizeUrl(url)
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
        return existing.map { item ->
            if (item.id == id) {
                val cleanTitle = title.trim().ifBlank {
                    normalizedUrl ?: item.title
                }
                item.copy(
                    title = cleanTitle,
                    url = normalizedUrl,
                    note = cleanNote
                )
            } else {
                item
            }
        }
    }

    fun removeLink(existing: List<LinkNoteItem>, id: String): List<LinkNoteItem> =
        existing.filterNot { it.id == id }

    fun formatForManualBackupText(items: List<LinkNoteItem>): String {
        if (items.isEmpty()) return ""
        return items.joinToString("\n\n") { item ->
            buildString {
                append(item.title)
                if (!item.url.isNullOrBlank()) {
                    append('\n')
                    append(item.url)
                } else if (item.hasShortcutReference) {
                    append('\n')
                    append("[Shortcut: ")
                    append(item.sourceLabel?.takeIf { it.isNotBlank() } ?: item.packageName)
                    append(" — open or attach URL]")
                }
                if (!item.note.isNullOrBlank()) {
                    append('\n')
                    append(item.note)
                }
            }
        }
    }

    fun encode(items: List<LinkNoteItem>): String {
        val sb = StringBuilder("[")
        items.forEachIndexed { index, item ->
            if (index > 0) sb.append(',')
            sb.append('{')
            appendJsonField(sb, "id", item.id, first = true)
            appendJsonField(sb, "title", item.title, first = false)
            if (item.url != null) appendJsonField(sb, "url", item.url, first = false)
            if (item.packageName != null) appendJsonField(sb, "packageName", item.packageName, first = false)
            if (item.shortcutId != null) appendJsonField(sb, "shortcutId", item.shortcutId, first = false)
            sb.append(",\"userSerial\":").append(item.userSerial)
            if (item.sourceLabel != null) appendJsonField(sb, "sourceLabel", item.sourceLabel, first = false)
            if (item.note != null) appendJsonField(sb, "note", item.note, first = false)
            sb.append(",\"createdAtEpochMs\":").append(item.createdAtEpochMs)
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun parse(raw: String?): List<LinkNoteItem> {
        if (raw.isNullOrBlank()) return emptyList()
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()
        val objects = splitTopLevelJsonObjects(trimmed)
        return objects.mapNotNull { obj -> parseSingleObject(obj) }
    }

    private fun appendJsonField(sb: StringBuilder, key: String, value: String, first: Boolean) {
        if (!first) sb.append(',')
        sb.append('"').append(escapeJson(key)).append("\":\"").append(escapeJson(value)).append('"')
    }

    private fun escapeJson(value: String): String {
        val out = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> out.append("\\\\")
                '"' -> out.append("\\\"")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (ch.code < 0x20) {
                    out.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    out.append(ch)
                }
            }
        }
        return out.toString()
    }

    private fun splitTopLevelJsonObjects(arrayText: String): List<String> {
        val result = mutableListOf<String>()
        var depth = 0
        var inString = false
        var escaped = false
        var start = -1
        for (i in arrayText.indices) {
            val ch = arrayText[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) start = i
                    depth++
                }
                '}' -> {
                    depth--
                    if (depth == 0 && start >= 0) {
                        result.add(arrayText.substring(start, i + 1))
                        start = -1
                    }
                }
            }
        }
        return result
    }

    private fun parseSingleObject(obj: String): LinkNoteItem? {
        val fields = HashMap<String, String?>()
        var i = 1
        val n = obj.length - 1
        while (i < n) {
            while (i < n && (obj[i] == ',' || obj[i].isWhitespace())) i++
            if (i >= n || obj[i] != '"') break
            val keyEnd = findStringEnd(obj, i + 1) ?: break
            val key = unescapeJson(obj.substring(i + 1, keyEnd))
            i = keyEnd + 1
            while (i < n && (obj[i] == ':' || obj[i].isWhitespace())) i++
            if (i >= n) break
            if (obj[i] == '"') {
                val valEnd = findStringEnd(obj, i + 1) ?: break
                fields[key] = unescapeJson(obj.substring(i + 1, valEnd))
                i = valEnd + 1
            } else {
                val valStart = i
                while (i < n && obj[i] != ',' && obj[i] != '}') i++
                val token = obj.substring(valStart, i).trim()
                fields[key] = if (token == "null") null else token
            }
        }
        val title = fields["title"]?.takeIf { it.isNotBlank() } ?: return null
        val id = fields["id"]?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        return LinkNoteItem(
            id = id,
            title = title,
            url = fields["url"]?.takeIf { it.isNotBlank() },
            packageName = fields["packageName"]?.takeIf { it.isNotBlank() },
            shortcutId = fields["shortcutId"]?.takeIf { it.isNotBlank() },
            userSerial = fields["userSerial"]?.toLongOrNull() ?: 0L,
            sourceLabel = fields["sourceLabel"]?.takeIf { it.isNotBlank() },
            note = fields["note"]?.takeIf { it.isNotBlank() },
            createdAtEpochMs = fields["createdAtEpochMs"]?.toLongOrNull() ?: 0L
        )
    }

    private fun findStringEnd(text: String, startAfterQuote: Int): Int? {
        var i = startAfterQuote
        while (i < text.length) {
            val ch = text[i]
            if (ch == '\\') {
                i += 2
                continue
            }
            if (ch == '"') return i
            i++
        }
        return null
    }

    private fun unescapeJson(raw: String): String {
        val out = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    '\\' -> out.append('\\')
                    '"' -> out.append('"')
                    'n' -> out.append('\n')
                    'r' -> out.append('\r')
                    't' -> out.append('\t')
                    'u' -> if (i + 5 < raw.length) {
                        val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
                        if (code != null) {
                            out.append(code.toChar())
                            i += 4
                        } else {
                            out.append(next)
                        }
                    } else {
                        out.append(next)
                    }
                    else -> out.append(next)
                }
                i += 2
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }
}
