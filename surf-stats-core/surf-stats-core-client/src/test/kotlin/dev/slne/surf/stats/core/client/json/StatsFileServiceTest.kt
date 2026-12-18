package dev.slne.surf.stats.core.client.json

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.*
import java.util.concurrent.CopyOnWriteArrayList
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger
import kotlin.io.path.writeText

class StatsFileServiceTest {

    private val player: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")

    private val complete =
        """{"stats":{"minecraft:mined":{"minecraft:stone":100,"minecraft:dirt":50}},"DataVersion":4189}"""

    private val logged = CopyOnWriteArrayList<LogRecord>()
    private val handler = object : Handler() {
        override fun publish(record: LogRecord) {
            logged += record
        }

        override fun flush() = Unit
        override fun close() = Unit
    }

    @BeforeEach
    fun captureLogs() {
        Logger.getLogger("").addHandler(handler)
    }

    @AfterEach
    fun releaseLogs() {
        Logger.getLogger("").removeHandler(handler)
    }

    private fun errorLogged() = logged.any { it.level == Level.SEVERE }
    private fun warningLogged() = logged.any { it.level == Level.WARNING }

    private suspend fun loadFile(directory: Path, content: String) = run {
        StatsFileService.initialize(directory)
        directory.resolve("$player.json").writeText(content)
        StatsFileService.loadStatistics(player)
    }

    @Test
    fun `an empty file is a failure but no error report`(@TempDir directory: Path) = runTest {
        val result = loadFile(directory, "")

        assertInstanceOf(IncompleteStatsFileException::class.java, result.exceptionOrNull())
        assertFalse(errorLogged())
        assertTrue(warningLogged())
    }

    @Test
    fun `a half-written file is a failure but no error report`(@TempDir directory: Path) = runTest {
        val result = loadFile(directory, complete.dropLast(40))

        assertInstanceOf(IncompleteStatsFileException::class.java, result.exceptionOrNull())
        assertFalse(errorLogged())
    }

    @Test
    fun `malformed content is still reported`(@TempDir directory: Path) = runTest {
        listOf("this is not json", """{"stats":{"minecraft:mined":5}}""").forEach { content ->
            logged.clear()

            val result = loadFile(directory, content)

            assertInstanceOf(SerializationException::class.java, result.exceptionOrNull())
            assertTrue(errorLogged(), content)
        }
    }

    @Test
    fun `reads again until the server has finished writing`() = runTest {
        val reads = ArrayDeque(listOf("", complete.dropLast(40), complete))

        val model = StatsFileServiceImpl.decodeWhenComplete { reads.removeFirst() }

        assertEquals(listOf(100L, 50L), model.toStatEntries().map { it.value })
        assertTrue(reads.isEmpty())
    }

    @Test
    fun `every cut-off prefix counts as incomplete`() = runTest {
        // The last prefix still lacks the closing brace of the root object.
        complete.indices.forEach { length ->
            assertThrows<IncompleteStatsFileException>("prefix of $length characters") {
                StatsFileServiceImpl.decodeWhenComplete { complete.take(length) }
            }
        }
    }

    @Test
    fun `braces and quotes inside strings do not hide malformed content`() = runTest {
        val content = """{"a\"{[": 1, "stats": 5}"""

        val error = runCatching { StatsFileServiceImpl.decodeWhenComplete { content } }.exceptionOrNull()

        assertInstanceOf(SerializationException::class.java, error)
    }
}
