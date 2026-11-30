package com.custom.cuecast.server

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoWSD
import fi.iki.elonen.NanoWSD.WebSocketFrame.CloseCode
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Servidor Web e WebSocket local para transmissão e sincronismo com o Telão.
 * Servido diretamente pelo Android via Wi-Fi sem necessitar de internet externa.
 */
class StageBroadcastServer(
    private val context: Context,
    port: Int = 8080
) : NanoWSD(port) {

    private val connectedSockets = CopyOnWriteArrayList<StageWebSocket>()

    override fun openWebSocket(handshake: NanoHTTPD.IHTTPSession): WebSocket {
        return StageWebSocket(handshake)
    }

    override fun serveHttp(session: NanoHTTPD.IHTTPSession): NanoHTTPD.Response {
        val uri = session.uri
        if (uri == "/" || uri == "/index.html") {
            return try {
                val inputStream = context.assets.open("web/index.html")
                val html = inputStream.bufferedReader().use { it.readText() }
                NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, "text/html; charset=UTF-8", html)
            } catch (e: Exception) {
                NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.INTERNAL_ERROR,
                    "text/plain",
                    "Erro ao carregar página: ${e.message}"
                )
            }
        }
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.NOT_FOUND, "text/plain", "Não encontrado")
    }

    /**
     * Envia mensagem JSON de sincronização para todos os clientes conectados (TVs, tablets).
     */
    fun broadcastSync(
        isPlaying: Boolean,
        currentMs: Long,
        durationMs: Long,
        activeLyric: String?,
        prevLyric: String?,
        nextLyric: String?
    ) {
        if (connectedSockets.isEmpty()) return

        val cleanActive = escapeJson(activeLyric ?: "")
        val cleanPrev = escapeJson(prevLyric ?: "")
        val cleanNext = escapeJson(nextLyric ?: "")

        val json = """
            {
                "type": "SYNC",
                "isPlaying": $isPlaying,
                "currentMs": $currentMs,
                "durationMs": $durationMs,
                "activeLyric": "$cleanActive",
                "prevLyric": "$cleanPrev",
                "nextLyric": "$cleanNext"
            }
        """.trimIndent()

        for (socket in connectedSockets) {
            try {
                if (socket.isOpen) {
                    socket.send(json)
                }
            } catch (_: Exception) {}
        }
    }

    private fun escapeJson(str: String): String {
        return str.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
    }

    inner class StageWebSocket(handshakeRequest: NanoHTTPD.IHTTPSession) : WebSocket(handshakeRequest) {
        override fun onOpen() {
            connectedSockets.add(this)
        }

        override fun onClose(code: CloseCode?, reason: String?, initiatedByRemote: Boolean) {
            connectedSockets.remove(this)
        }

        override fun onMessage(message: NanoWSD.WebSocketFrame?) {
            // Clientes de telão são primariamente ouvintes passivos
        }

        override fun onPong(pong: NanoWSD.WebSocketFrame?) {}

        override fun onException(exception: IOException?) {
            connectedSockets.remove(this)
        }
    }

    companion object {
        /**
         * Retorna o endereço IPv4 ativo na interface Wi-Fi local do celular.
         */
        fun getLocalIpAddress(): String? {
            try {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val intf = interfaces.nextElement()
                    if (intf.isLoopback || !intf.isUp) continue

                    val addresses = intf.inetAddresses
                    while (addresses.hasMoreElements()) {
                        val addr = addresses.nextElement()
                        if (!addr.isLoopbackAddress && addr is Inet4Address) {
                            val ip = addr.hostAddress
                            if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                                return ip
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
            return null
        }
    }
}
