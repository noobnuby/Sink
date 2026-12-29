package com.noobnuby.sink.share

import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

class Reply(
    val status: Int = 200,
    val type: String? = "text/html; charset=utf-8",
    val body: ByteArray = ByteArray(0),
    val location: String? = null,
) {
    constructor(html: String) : this(body = html.toByteArray())
}

/** 요청 경로별로 정해 둔 응답을 주는 로컬 서버. */
class TestServer(private val replies: (String) -> Reply) : Closeable {
    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    val requests = CopyOnWriteArrayList<String>()
    val url = "http://127.0.0.1:${socket.localPort}"

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                // 클라이언트가 읽다가 끊는 것은 정상이다.
                runCatching { socket.accept().use(::answer) }
            }
        }
    }

    private fun answer(client: java.net.Socket) {
        val lines = client.getInputStream().bufferedReader(Charsets.ISO_8859_1)
        val path = lines.readLine().split(' ')[1]
        while (!lines.readLine().isNullOrEmpty()) Unit
        requests += path
        val reply = replies(path)
        val head = buildString {
            append("HTTP/1.1 ${reply.status} X\r\nConnection: close\r\nContent-Length: ${reply.body.size}\r\n")
            reply.type?.let { append("Content-Type: $it\r\n") }
            reply.location?.let { append("Location: $it\r\n") }
            append("\r\n")
        }
        client.getOutputStream().apply {
            write(head.toByteArray())
            write(reply.body)
            flush()
        }
    }

    override fun close() = socket.close()
}
