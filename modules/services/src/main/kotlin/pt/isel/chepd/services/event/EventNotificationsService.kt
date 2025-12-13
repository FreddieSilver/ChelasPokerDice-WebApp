package pt.isel.chepd.services.event

import jakarta.annotation.PreDestroy
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

data class Event(
    val type: EventType,
    val id: Int,
    val message: String,
    val data: Map<String, Any?> = emptyMap(),
)

enum class EventType {
    PLAYER_JOINED, // User that joined the lobby
    PLAYER_LEFT, // User that left the lobby
    LOBBY_DELETED, // Null
    MATCH_STARTED, // Match
    ROUND_STARTED, // Round that is Currently starting
    PLAYER_ROLLED, // DiceRoll
    PLAYER_FINISHED_TURN, // User that is next to play || null if last player finished
    ROUND_ENDED, // Round with winner
    MATCH_ENDED, // MatchResults
}

@Service
class EventNotificationsService {
    private val lock = ReentrantLock()

    // Key: "userId-lobbyId", Value: Pair<LobbyId, Emitter>
    private val userLobbyEmitters = ConcurrentHashMap<String, Pair<Int, SseEmitter>>()

    // Map of lobbyId -> set of user IDs
    private val lobbyUsers = ConcurrentHashMap<Int, MutableSet<Int>>()

    private val executor =
        Executors.newScheduledThreadPool(1) { r ->
            Thread(r, "event-notifications-keepalive").apply { isDaemon = true }
        }.also { scheduled ->
            scheduled.scheduleAtFixedRate({
                try {
                    keepAlive()
                } catch (t: Throwable) {
                    logger.error("Unexpected error in keep-alive scheduler", t)
                }
            }, 2, 2, TimeUnit.SECONDS)
        }

    fun subscribe(
        userId: Int,
        lobbyId: Int,
        emitter: SseEmitter,
    ) {
        lock.withLock {
            val key = "$userId-$lobbyId"

            userLobbyEmitters[key]?.let { (_, oldEmitter) ->
                try {
                    oldEmitter.complete()
                } catch (_: Exception) {
                }
            }

            logger.info("User {} subscribing to lobby {}", userId, lobbyId)
            userLobbyEmitters[key] = Pair(lobbyId, emitter)
            lobbyUsers.computeIfAbsent(lobbyId) { mutableSetOf() }.add(userId)

            emitter.onCompletion {
                unsubscribe(userId, lobbyId, emitter)
            }

            emitter.onTimeout {
                emitter.complete()
            }

            emitter.onError {
                unsubscribe(userId, lobbyId, emitter)
            }
        }
    }

    private fun unsubscribe(
        userId: Int,
        lobbyId: Int,
        emitter: SseEmitter?,
    ) {
        lock.withLock {
            val key = "$userId-$lobbyId"
            val currentPair = userLobbyEmitters[key]

            if (currentPair != null && (emitter == null || currentPair.second === emitter)) {
                userLobbyEmitters.remove(key)
                lobbyUsers[lobbyId]?.remove(userId)
                if (lobbyUsers[lobbyId]?.isEmpty() == true) {
                    lobbyUsers.remove(lobbyId)
                }
                logger.info("Unsubscribed user {} from lobby {}", userId, lobbyId)
            }
        }
    }

    fun removeUserConnection(
        userId: Int,
        lobbyId: Int,
    ) {
        lock.withLock {
            val key = "$userId-$lobbyId"
            userLobbyEmitters[key]?.let { (_, emitter) ->
                try {
                    emitter.complete()
                } catch (ex: Exception) {
                    logger.debug("Error completing connection for user {}: {}", userId, ex.message)
                }
            }
            unsubscribe(userId, lobbyId, null)
        }
    }

    fun notifyLobby(
        lobbyId: Int,
        event: Event,
    ) {
        val userIds = lobbyUsers[lobbyId]?.toList() ?: return

        val payload =
            mapOf(
                "type" to event.type.name,
                "id" to event.id,
                "message" to event.message,
                "data" to event.data,
                "timestamp" to System.currentTimeMillis(),
            )

        userIds.forEach { userId ->
            val key = "$userId-$lobbyId"
            val (_, emitter) = userLobbyEmitters[key] ?: return@forEach

            safeSend(emitter, event.type.name, payload)
        }
    }

    private fun keepAlive() {
        val lobbies = lobbyUsers.keys.toList()

        lobbies.forEach { lobbyId ->
            val userIds = lobbyUsers[lobbyId]?.toList() ?: return@forEach

            userIds.forEach { userId ->
                val key = "$userId-$lobbyId"
                val pair = userLobbyEmitters[key] ?: return@forEach
                val emitter = pair.second

                safeSend(emitter, "keep-alive", "ping")
            }
        }
    }

    fun closeMatchConnections(lobbyId: Int) {
        lock.withLock {
            val userIds = lobbyUsers[lobbyId]?.toList() ?: return
            logger.info("Closing {} connections for lobby {}", userIds.size, lobbyId)

            userIds.forEach { userId ->
                val key = "$userId-$lobbyId"
                userLobbyEmitters.remove(key)?.let { (_, emitter) ->
                    try {
                        emitter.complete()
                    } catch (_: Exception) {
                    }
                }
            }
            lobbyUsers.remove(lobbyId)
        }
    }

    @PreDestroy
    fun destroy() {
        logger.info("Shutting down EventNotificationsService")
        executor.shutdownNow()
        lock.withLock {
            userLobbyEmitters.values.forEach { (_, emitter) ->
                try {
                    emitter.complete()
                } catch (_: Exception) {
                }
            }
            userLobbyEmitters.clear()
            lobbyUsers.clear()
        }
    }

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(EventNotificationsService::class.java)
    }

    private fun safeSend(
        emitter: SseEmitter,
        eventName: String,
        data: Any,
    ) {
        try {
            emitter.send(
                SseEmitter.event()
                    .name(eventName)
                    .data(data),
            )
        } catch (ex: Exception) {
            logger.debug("Error sending event {}: {}", eventName, ex.message)
            try {
                emitter.complete()
            } catch (_: Exception) {
            }
        }
    }
}
