package dev.slne.surf.stats.core.client.json

import dev.slne.surf.api.core.util.logger
import dev.slne.surf.core.api.SurfCoreApi
import dev.slne.surf.stats.api.model.PlayerStats
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.util.*
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.time.Duration.Companion.milliseconds

/**
 * Implementation of StatsFileService that reads player statistics from JSON files.
 */
object StatsFileServiceImpl : StatsFileService {
    private val log = logger()

    private const val READ_ATTEMPTS = 4
    private val READ_RETRY_DELAY = 250.milliseconds

    private lateinit var statsDirectory: Path

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    override suspend fun initialize(statsDirectory: Path) {
        this.statsDirectory = statsDirectory
        withContext(Dispatchers.IO) {
            if (!Files.exists(statsDirectory)) {
                log.atWarning().log("Stats directory does not exist: $statsDirectory")
            } else if (!Files.isDirectory(statsDirectory)) {
                throw IllegalArgumentException("Stats path is not a directory: $statsDirectory")
            }
        }
    }

    override suspend fun loadStatistics(playerUuid: UUID): Result<PlayerStats> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val filePath = getStatsFilePath(playerUuid)

                if (!filePath.exists()) {
                    return@withContext Result.success(
                        PlayerStats(
                            playerUuid = playerUuid,
                            serverName = SurfCoreApi.getCurrentServerName()
                        )
                    )
                }

                val statsModel = decodeWhenComplete { filePath.readText() }

                val playerStats = PlayerStats(
                    playerUuid = playerUuid,
                    serverName = SurfCoreApi.getCurrentServerName(),
                    stats = statsModel.toStatEntries()
                )

                playerStats
            }.onFailure { error ->
                when (error) {
                    is CancellationException -> throw error

                    is IncompleteStatsFileException -> log.atWarning()
                        .log("Skipping stats for player $playerUuid: file is empty or only partly written")

                    else -> log.atSevere().withCause(error)
                        .log("Failed to load stats for player $playerUuid")
                }
            }
        }
    }

    /**
     * Decodes the text from [read], reading again while it is empty or cut off.
     *
     * Minecraft truncates the stats file and writes it in place, so a read during
     * a save sees an unfinished document for a moment.
     *
     * @throws IncompleteStatsFileException if the text is still unfinished after the last attempt
     */
    internal suspend fun decodeWhenComplete(read: () -> String): StatsJsonModel {
        var attempt = 1

        while (true) {
            val content = read()

            try {
                return json.decodeFromString<StatsJsonModel>(content)
            } catch (error: IllegalArgumentException) {
                // Not just SerializationException: a map cut off after a key fails with the plain type.
                if (!content.isCutOffJsonObject()) throw error
                if (attempt == READ_ATTEMPTS) throw IncompleteStatsFileException(error)
            }

            attempt++
            delay(READ_RETRY_DELAY)
        }
    }

    override suspend fun loadAllStatistics(playerUuids: Set<UUID>): Map<UUID, Result<PlayerStats>> {
        return coroutineScope {
            playerUuids.map { uuid ->
                async {
                    uuid to loadStatistics(uuid)
                }
            }.awaitAll().toMap()
        }
    }

    override fun getStatsFilePath(playerUuid: UUID): Path {
        return statsDirectory.resolve("$playerUuid.json")
    }

    override suspend fun statsExist(playerUuid: UUID): Boolean {
        return withContext(Dispatchers.IO) {
            getStatsFilePath(playerUuid).exists()
        }
    }
}
