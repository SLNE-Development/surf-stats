package dev.slne.surf.stats.core.client.json

/**
 * The stats file is empty or ends in the middle of the document.
 *
 * Either the server is still writing it, or a crash cut the write off. It says
 * nothing about the player's statistics and must not be read as "no stats".
 */
class IncompleteStatsFileException(cause: Throwable) :
    Exception("Stats file is empty or only partly written", cause)

/**
 * Whether this text is empty or a JSON object that stops before its closing brace.
 *
 * Only meaningful for text that failed to parse. Text that does not start as an
 * object, or whose object is closed, is malformed rather than cut off.
 */
internal fun String.isCutOffJsonObject(): Boolean {
    if (isBlank()) return true
    if (!trimStart().startsWith('{')) return false

    var depth = 0
    var inString = false
    var escaped = false

    for (char in this) {
        when {
            escaped -> escaped = false
            inString -> when (char) {
                '\\' -> escaped = true
                '"' -> inString = false
            }

            char == '"' -> inString = true
            char == '{' || char == '[' -> depth++
            char == '}' || char == ']' -> depth--
        }
    }

    return inString || depth > 0
}
