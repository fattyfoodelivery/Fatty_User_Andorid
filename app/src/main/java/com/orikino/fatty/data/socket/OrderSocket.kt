package com.orikino.fatty.data.socket

import android.util.Log
import com.orikino.fatty.BuildConfig
import com.orikino.fatty.utils.PreferenceUtils
import io.socket.client.IO
import io.socket.client.Manager
import io.socket.client.Socket
import io.socket.emitter.Emitter
import io.socket.parser.Packet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/** What the backend can say about the order a connection is scoped to. */
enum class OrderSocketEvent(val eventName: String) {
    COMPLETED("order.completed"),
    RATED("order.rated")
}

/** Connection options: websocket only, with the customer's identity in `handshake.auth`. */
internal fun orderSocketOptions(authPayload: Map<String, String>): IO.Options = IO.Options().apply {
    auth = authPayload
    // TEMPORARY test: also send them as handshake headers, because the server answers
    // "Missing customer credentials" to `auth` alone. Keep whichever the backend reads.
    extraHeaders = authPayload.mapValues { listOf(it.value) }
    transports = arrayOf("websocket")
    reconnection = true
    // Each order needs its own physical connection: without these IO.socket() can reuse a cached
    // Manager that was opened with a different order_id.
    forceNew = true
    multiplex = false
}

/**
 * Live order events over Socket.IO, modelled on the FDMS rider app's
 * `OrderStatusSocketDataSourceImpl`.
 *
 * The backend scopes a connection to one order via `?order_id=` on the URL, so this holds one
 * connection per orderId, ref-counted: [connect] opens it for the first caller and [disconnect]
 * closes it when the last one lets go.
 *
 * The host follows the dev/production switch in `NetworkModule`
 * (dev: `wss://api.foodelivery.click`, prod: `wss://fatty-api.fattyfooddeli.com`).
 */
@Singleton
class OrderSocket @Inject constructor(
    @Named("MVVMClient") private val retrofit: Retrofit
) {

    private class Connection(var socket: Socket?, var refCount: Int, var retryAttempts: Int = 0)

    private val connections = mutableMapOf<String, Connection>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val socketUrl: String
        get() {
            val host = retrofit.baseUrl().toString()
                .substringAfter("://")
                .substringBefore('/')
            val socketHost = if (host == "boadmin.fattyfooddeli.com") {
                "fatty-api.fattyfooddeli.com"
            } else {
                host.replaceFirst("boadmin.", "api.")
            }
            return "wss://$socketHost"
        }

    @Synchronized
    fun connect(orderId: String) {
        val connection = connections.getOrPut(orderId) { Connection(null, 0) }
        connection.refCount++
        if (connection.socket != null) return // already opened by an earlier caller

        val url = "$socketUrl?order_id=$orderId"
        val auth = authPayload()
        // Debug builds only: the device id identifies this customer.
        if (BuildConfig.DEBUG) Log.d(TAG, "connecting: $url auth=$auth")
        connection.socket = IO.socket(url, orderSocketOptions(auth)).apply {
            on(Socket.EVENT_CONNECT) {
                Log.d(TAG, "connected: $orderId")
                connection.retryAttempts = 0
            }
            on(Socket.EVENT_DISCONNECT) { args ->
                val reason = args.firstOrNull()
                Log.d(TAG, "disconnected: $orderId, $reason")
                // Socket.IO does not reconnect by itself after the server drops us, so retry a few
                // times. Our own disconnect() reports a different reason and must not reopen.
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
            // Debug builds only: log every packet, so an event with an unexpected name still shows up.
            if (BuildConfig.DEBUG) {
                io().on(Manager.EVENT_PACKET) { args ->
                    (args.firstOrNull() as? Packet<*>)?.let {
                        Log.d(TAG, "packet ($orderId): type=${it.type} nsp=${it.nsp} data=${it.data}")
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

    /**
     * Events received on [orderId]'s connection. Call after [connect]. Payloads are not read: the
     * connection is already scoped to the order, and the screen reloads it from the API.
     */
    fun events(orderId: String): Flow<OrderSocketEvent> = callbackFlow {
        val socket = synchronized(this@OrderSocket) { connections[orderId]?.socket }
        val listeners = OrderSocketEvent.entries.associateWith { event ->
            Emitter.Listener { args ->
                Log.d(TAG, "${event.eventName} ($orderId): ${args.firstOrNull()}")
                trySend(event)
            }
        }
        listeners.forEach { (event, listener) -> socket?.on(event.eventName, listener) }
        awaitClose { listeners.forEach { (event, listener) -> socket?.off(event.eventName, listener) } }
    }

    private fun authPayload(): Map<String, String> = mapOf(
        "device-id" to PreferenceUtils.readDeviceToken().orEmpty(),
        "language" to PreferenceUtils.readLanguage().orEmpty(),
        "customer-id" to PreferenceUtils.readUserVO().customer_id.toString()
    )

    private companion object {
        const val TAG = "ORDER_SOCKET"
        const val MAX_RETRY_ATTEMPTS = 3
        const val RETRY_DELAY_MS = 1500L
    }
}
