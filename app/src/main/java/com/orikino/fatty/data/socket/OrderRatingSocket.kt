package com.orikino.fatty.data.socket

import android.util.Log
import com.orikino.fatty.domain.model.OrderRatingUpdate
import com.orikino.fatty.utils.PreferenceUtils
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.emitter.Emitter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.Retrofit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Live rating updates over Socket.IO, modelled on the FDMS rider app's
 * `OrderStatusSocketDataSourceImpl`.
 *
 * The backend scopes a connection to one order via `?order_id=` on the handshake URL, so this holds
 * one physical connection per orderId, ref-counted: [connect] opens it on the first caller and
 * [disconnect] closes it when the last caller lets go.
 *
 * ### Placeholder contract (backend not finished — change here only)
 * - Host: same host as the REST base URL (follows the dev/prod switch in `NetworkModule`),
 *   scheme `https`→`wss` / `http`→`ws`.
 * - Namespace: [NAMESPACE]
 * - Auth: the same headers `AuthTokenInterceptor` sends on REST calls.
 * - Event: [EVENT_RATING_UPDATED], payload `{ "order_id": ... }` (rest of the payload is ignored;
 *   the screen refetches the order detail).
 */
@Singleton
class OrderRatingSocket @Inject constructor(
    @Named("MVVMClient") private val retrofit: Retrofit
) {

    private class Connection(var socket: Socket?, var refCount: Int, var retryAttempts: Int = 0)

    private val connections = mutableMapOf<String, Connection>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val socketUrl: String
        get() = retrofit.baseUrl().toString()
            .trimEnd('/')
            .replaceFirst("https", "wss")
            .replaceFirst("http", "ws") + NAMESPACE

    @Synchronized
    fun connect(orderId: String) {
        val connection = connections.getOrPut(orderId) { Connection(null, 0) }
        connection.refCount++
        if (connection.socket != null) return // already opened by an earlier caller

        val options = IO.Options().apply {
            extraHeaders = authHeaders()
            transports = arrayOf("websocket")
            reconnection = true
            // Each orderId needs its own physical connection (see class doc); without these
            // IO.socket() can reuse a cached Manager that was opened for a different order_id.
            forceNew = true
            multiplex = false
        }
        connection.socket = IO.socket("$socketUrl?order_id=$orderId", options).apply {
            on(Socket.EVENT_CONNECT) {
                Log.d(TAG, "connected: $orderId")
                connection.retryAttempts = 0
            }
            on(Socket.EVENT_DISCONNECT) { args ->
                val reason = args.firstOrNull()
                Log.d(TAG, "disconnected: $orderId, $reason")
                // The gateway may drop a connection on its own side; retry a few times. Our own
                // disconnect() reports a different reason and must not reopen itself.
                if (reason == "io server disconnect" &&
                    connections[orderId] === connection &&
                    connection.refCount > 0 &&
                    connection.retryAttempts < MAX_RETRY_ATTEMPTS
                ) {
                    connection.retryAttempts++
                    scope.launch {
                        delay(RETRY_DELAY_MS)
                        if (connections[orderId] === connection && connection.refCount > 0) {
                            connection.socket?.connect()
                        }
                    }
                }
            }
            on(Socket.EVENT_CONNECT_ERROR) { args ->
                Log.e(TAG, "connect error: $orderId, ${args.firstOrNull()}")
            }
            connect()
        }
    }

    @Synchronized
    fun disconnect(orderId: String) {
        val connection = connections[orderId] ?: return
        connection.refCount = (connection.refCount - 1).coerceAtLeast(0)
        if (connection.refCount > 0) return
        connection.socket?.disconnect()
        connection.socket?.close()
        connections.remove(orderId)
    }

    /** Every rating update received on [orderId]'s connection. Call after [connect]. */
    fun observeRatingUpdates(orderId: String): Flow<OrderRatingUpdate> = callbackFlow {
        val socket = synchronized(this@OrderRatingSocket) { connections[orderId]?.socket }
        val listener = Emitter.Listener { args ->
            Log.d(TAG, "$EVENT_RATING_UPDATED ($orderId): ${args.firstOrNull()}")
            val payload = args.firstOrNull() as? JSONObject
            // The connection is already scoped to this order; fall back to it if the payload
            // omits order_id rather than dropping the event.
            val payloadOrderId = payload?.optString("order_id")?.takeIf { it.isNotBlank() } ?: orderId
            trySend(OrderRatingUpdate(payloadOrderId))
        }
        socket?.on(EVENT_RATING_UPDATED, listener)
        awaitClose { socket?.off(EVENT_RATING_UPDATED, listener) }
    }

    // Same headers AuthTokenInterceptor adds to REST calls (Fatty has no Bearer token).
    private fun authHeaders(): Map<String, List<String>> {
        val headers = mutableMapOf<String, List<String>>()
        PreferenceUtils.readDeviceToken()?.let { headers["device-id"] = listOf(it) }
        PreferenceUtils.readLanguage()?.let { headers["language"] = listOf(it) }
        headers["customer-id"] = listOf(PreferenceUtils.readUserVO().customer_id.toString())
        headers["zone-id"] = listOf(PreferenceUtils.readZoneId().toString())
        headers["currency-id"] = listOf(PreferenceUtils.readCurrCurrency()?.currency_id.toString())
        return headers
    }

    private companion object {
        const val TAG = "ORDER_RATING_SOCKET"
        const val NAMESPACE = "/order-rating"          // placeholder
        const val EVENT_RATING_UPDATED = "order_rating_updated" // placeholder
        const val MAX_RETRY_ATTEMPTS = 3
        const val RETRY_DELAY_MS = 1500L
    }
}
