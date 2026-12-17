package com.example.util

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight local HTTP/1.1 WebVTT server so local Spanish .srt/.vtt subtitle files
 * can be fetched over LAN by Chromecast devices with proper CORS headers.
 */
class SubtitleHttpServer {
    @Volatile
    private var currentVttBytes: ByteArray = "WEBVTT\n\n".toByteArray(Charsets.UTF_8)

    @Volatile
    private var serverSocket: ServerSocket? = null

    private val running = AtomicBoolean(false)
    private var acceptThread: Thread? = null

    @Synchronized
    fun startWithVtt(vttContent: String): String? {
        currentVttBytes = vttContent.toByteArray(Charsets.UTF_8)
        if (!running.get()) {
            val socket = runCatching { ServerSocket(0) }.getOrNull() ?: return null
            serverSocket = socket
            running.set(true)
            acceptThread = Thread({
                while (running.get()) {
                    try {
                        val client = socket.accept()
                        handleClient(client)
                    } catch (_: Exception) {
                        if (!running.get()) break
                    }
                }
            }, "GorillaSubtitleHttp").apply {
                isDaemon = true
                start()
            }
        }

        val port = serverSocket?.localPort ?: return null
        val ip = findLanIpv4Address() ?: return null
        return "http://$ip:$port/subtitles/es_${System.currentTimeMillis()}.vtt"
    }

    @Synchronized
    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptThread = null
    }

    private fun handleClient(client: Socket) {
        Thread {
            client.use { socket ->
                socket.soTimeout = 4000
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                val requestLine = reader.readLine().orEmpty()
                // Drain headers
                var line = reader.readLine()
                while (!line.isNullOrEmpty()) {
                    line = reader.readLine()
                }

                val out = socket.getOutputStream()
                val body = currentVttBytes
                val isOptions = requestLine.startsWith("OPTIONS", ignoreCase = true)
                val headers = buildString {
                    append(if (isOptions) "HTTP/1.1 204 No Content\r\n" else "HTTP/1.1 200 OK\r\n")
                    append("Content-Type: text/vtt; charset=utf-8\r\n")
                    append("Access-Control-Allow-Origin: *\r\n")
                    append("Access-Control-Allow-Methods: GET, OPTIONS\r\n")
                    append("Access-Control-Allow-Headers: *\r\n")
                    append("Cache-Control: no-cache\r\n")
                    if (!isOptions) {
                        append("Content-Length: ").append(body.size).append("\r\n")
                    }
                    append("Connection: close\r\n\r\n")
                }
                out.write(headers.toByteArray(Charsets.US_ASCII))
                if (!isOptions) {
                    out.write(body)
                }
                out.flush()
            }
        }.start()
    }

    private fun findLanIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }
}
