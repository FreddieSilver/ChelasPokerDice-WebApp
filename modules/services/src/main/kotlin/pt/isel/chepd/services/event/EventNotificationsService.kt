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
    PLAYER_JOINED,
    PLAYER_LEFT,
    LOBBY_DELETED,
    MATCH_STARTED,
    ROUND_STARTED,
    PLAYER_ROLLED,
    PLAYER_FINISHED_TURN,
    ROUND_ENDED,
    MATCH_ENDED,
}

@Service
class EventNotificationsService {

    private val lock = ReentrantLock()

    private val userLobbyEmitters = ConcurrentHashMap<String, Pair<Int, SseEmitter>>()

    // Map of id -> set of user IDs in that lobby
    private val lobbyUsers = ConcurrentHashMap<Int, MutableSet<Int>>()

    // Use a daemon thread and wrap the task to prevent the scheduler from dying on exceptions
    private val executor =
        Executors.newScheduledThreadPool(
            1,
        ) { r -> Thread(r, "event-notifications-keepalive").apply { isDaemon = true } }.also { scheduled ->
            scheduled.scheduleAtFixedRate({
                try {
                    keepAlive()
                } catch (t: Throwable) {
                    logger.error("Keep-alive task failed", t)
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
                    logger.info("Closed previous connection for user {} in lobby {}", userId, lobbyId)
                } catch (ex: Exception) {
                    logger.debug("Error closing previous emitter for user {} in lobby {}: {}", userId, lobbyId, ex.message)
                }
            }

            logger.info("User {} subscribed to lobby {}", userId, lobbyId)
            userLobbyEmitters[key] = Pair(lobbyId, emitter)
            lobbyUsers.computeIfAbsent(lobbyId) { mutableSetOf() }.add(userId)

            emitter.onCompletion {
                logger.info("User {} disconnected from lobby {} (completion)", userId, lobbyId)
                unsubscribe(userId, lobbyId, emitter)
            }

            emitter.onTimeout {
                logger.info("User {} connection timed out in lobby {}", userId, lobbyId)
                unsubscribe(userId, lobbyId, emitter)
            }

            emitter.onError { error ->
                logger.error("Error in SSE connection for user {} in lobby {}: {}", userId, lobbyId, error?.message)
                unsubscribe(userId, lobbyId, emitter)
            }
        }
    }

    private fun unsubscribe(
        userId: Int,
        lobbyId: Int,
        emitter: SseEmitter,
    ) {
        logger.info("1")
        lock.withLock {
            val key = "$userId-$lobbyId"
            val currentPair = userLobbyEmitters[key]
            logger.info("2")
            if (currentPair != null && currentPair.second === emitter) {
                logger.info("3")
                userLobbyEmitters.remove(key)

                lobbyUsers[lobbyId]?.remove(userId)
                if (lobbyUsers[lobbyId]?.isEmpty() == true) {
                    lobbyUsers.remove(lobbyId)
                }
                logger.info("Unsubscribed user {} from lobby {}", userId, lobbyId)
            } else {
                logger.debug("Ignored unsubscribe for user {} (emitter mismatch or already removed)", userId)
            }
        }
    }

    // New: remove the user's connection for the lobby when they explicitly leave.
    // This completes the emitter (if present) and updates internal maps.
    fun removeUserConnection(userId: Int, lobbyId: Int) {
        lock.withLock {
            val key = "$userId-$lobbyId"
            userLobbyEmitters.remove(key)?.let { (_, emitter) ->
                try {
                    emitter.complete()
                } catch (ex: Exception) {
                    logger.debug("Error completing emitter for user {} in lobby {}: {}", userId, lobbyId, ex.message)
                }
            }

            lobbyUsers[lobbyId]?.remove(userId)
            if (lobbyUsers[lobbyId]?.isEmpty() == true) {
                lobbyUsers.remove(lobbyId)
            }

            logger.info("Removed connection for user {} from lobby {}", userId, lobbyId)
        }
    }

    /**
     * Notify all players of a lobby
     */
    fun notifyLobby(
        lobbyId: Int,
        event: Event,
    ) {
        val userIds = lobbyUsers[lobbyId]?.toList() ?: return
        logger.info("Sending event {} to {} listeners in lobby {}", event.type, userIds.size, lobbyId)

        val failedUsers = mutableListOf<Triple<Int, Int, SseEmitter>>()
        userIds.forEach { userId ->
            val key = "$userId-$lobbyId"
            val (_, emitter) = userLobbyEmitters[key] ?: return@forEach

            try {
                emitter.send(
                    SseEmitter
                        .event()
                        .name(event.type.name)
                        .data(
                            mapOf(
                                "type" to event.type.name,
                                "id" to event.id,
                                "message" to event.message,
                                "data" to event.data,
                                "timestamp" to System.currentTimeMillis(),
                            ),
                        ),
                )
            } catch (ex: Exception) {
                // Handle client disconnects gracefully
                logger.warn("Emitter send failed for user {} in lobby {}: {}", userId, lobbyId, ex.message)
                failedUsers.add(Triple(userId, lobbyId, emitter))
            }
        }

        if (failedUsers.isNotEmpty()) {
            lock.withLock {
                failedUsers.forEach { (uid, gid, em) ->
                    try {
                        unsubscribe(uid, gid, em)
                    } catch (ex: Exception) {
                        logger.debug("Error during unsubscribe for user {} in lobby {}: {}", uid, gid, ex.message)
                    }
                }
            }
        }
    }

    fun closeMatchConnections(lobbyId: Int) {
        lock.withLock {
            val userIds = lobbyUsers[lobbyId]?.toList() ?: return
            logger.info("Closing {} connections for game {}", userIds.size, lobbyId)

            userIds.forEach { userId ->
                val key = "$userId-$lobbyId"
                // remove and complete the emitter atomically if present
                userLobbyEmitters.remove(key)?.let { (_, emitter) ->
                    try {
                        emitter.complete()
                    } catch (ex: Exception) {
                        logger.error("Error completing emitter for user {} in lobby {}: {}", userId, lobbyId, ex.message)
                    }
                }
            }

            lobbyUsers.remove(lobbyId)
        }
    }

    private fun keepAlive() {
        val lobbyToCheck = lobbyUsers.keys.toList()

        lobbyToCheck.forEach { lobbyId ->
            val userIds = lobbyUsers[lobbyId]?.toList() ?: return@forEach
            val failedUsers = mutableListOf<Triple<Int, Int, SseEmitter>>()

            userIds.forEach { userId ->
                val key = "$userId-$lobbyId"
                val (_, emitter) = userLobbyEmitters[key] ?: return@forEach

                try {
                    emitter.send(
                        SseEmitter
                            .event()
                            .name("keep-alive")
                            .data("ping"),
                    )
                } catch (ex: Exception) {
                    logger.debug("Keep-alive failed for user {} in game {}: {}", userId, lobbyId, ex.message)
                    failedUsers.add(Triple(userId, lobbyId, emitter))
                }
            }

            if (failedUsers.isNotEmpty()) {
                lock.withLock {
                    failedUsers.forEach { (uid, gid, em) ->
                        try {
                            unsubscribe(uid, gid, em)
                        } catch (ex: Exception) {
                            logger.debug("Error during keep-alive unsubscribe for user {} in lobby {}: {}", uid, gid, ex.message)
                        }
                    }
                }
            }
        }
    }

    @PreDestroy
    fun destroy() {
        logger.info("Shutting down EventNotificationsService")
        executor.shutdown()
        lock.withLock {
            userLobbyEmitters.values.forEach { (_, emitter) ->
                try {
                    emitter.complete()
                } catch (ex: Exception) {
                    logger.error("Error completing emitter during shutdown: {}", ex.message)
                }
            }
            userLobbyEmitters.clear()
            lobbyUsers.clear()
        }
    }

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(EventNotificationsService::class.java)
    }
}