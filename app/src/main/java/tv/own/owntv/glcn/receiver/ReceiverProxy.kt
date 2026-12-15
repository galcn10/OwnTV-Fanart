package tv.own.owntv.glcn.receiver

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.BufferedInputStream
import java.io.IOException
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

/**
 * glcn: a tiny server on this device (127.0.0.1) that hands a receiver's recording to the player. The app's own
 * HTTP client talks to the receiver, with the credentials and the range the player asks for, and the player only
 * ever sees a plain local address. Nothing leaves the device and nothing is logged.
 */
object ReceiverProxy {
    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "receiver-proxy").apply { isDaemon = true } }
    @Volatile private var server: ServerSocket? = null

    private fun port(): Int {
        server?.takeIf { !it.isClosed }?.let { return it.localPort }
        synchronized(this) {
            server?.takeIf { !it.isClosed }?.let { return it.localPort }
            val s = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
            server = s
            Thread({
                while (!s.isClosed) {
                    val c = try { s.accept() } catch (_: IOException) { break }
                    pool.execute { serve(c) }
                }
            }, "receiver-proxy-accept").apply { isDaemon = true }.start()
            return s.localPort
        }
    }

    /** The local address a player opens for [m]. */
    fun urlFor(m: ReceiverMovie): String? = runCatching {
        val u = "http://127.0.0.1:${port()}/f".toHttpUrlOrNull() ?: return null
        u.newBuilder().addQueryParameter("file", m.file).build().toString()
    }.getOrNull()

    private fun serve(c: Socket) {
        c.use { sock ->
            try {
                sock.soTimeout = 30_000
                val ins = BufferedInputStream(sock.getInputStream())
                val head = readHead(ins) ?: return
                val lines = head.split("\r\n")
                val parts = lines[0].split(" ")
                if (parts.size < 2) return
                val method = parts[0]
                val range = lines.drop(1).firstOrNull { it.startsWith("range:", ignoreCase = true) }
                    ?.substringAfter(':')?.trim()
                val file = "http://127.0.0.1${parts[1]}".toHttpUrlOrNull()?.queryParameter("file")
                val out = sock.getOutputStream()
                if (file == null) { out.write(status(400, "Bad Request")); return }
                val client = OpenWebifClient(ReceiverStore.config)
                val resp = client.openFile(file, range)
                if (resp == null) {
                    if (!rawServe(client, file, range, method, out)) out.write(status(502, "Bad Gateway"))
                    return
                }
                resp.use { r ->
                    val sb = StringBuilder("HTTP/1.1 ${r.code} ${r.message.ifBlank { "OK" }}\r\n")
                    for (h in KEEP) r.header(h)?.let { sb.append(h).append(": ").append(it).append("\r\n") }
                    sb.append("Connection: close\r\n\r\n")
                    out.write(sb.toString().toByteArray())
                    try {
                        if (method != "HEAD") copy(r.body.byteStream(), out)
                        out.flush()
                    } catch (_: IOException) {
                        // the player closed or the receiver dropped: nothing more to send
                    }
                }
            } catch (e: Exception) {
            }
        }
    }

    /**
     * The receiver's answer read by hand, forgiving of whatever its HTTP server does that stricter clients refuse:
     * only the status and the four headers a player needs are kept, then the body is passed through untouched.
     */
    private fun rawServe(client: OpenWebifClient, file: String, range: String?, method: String, out: OutputStream): Boolean {
        val (url, auth) = client.fileTarget(file) ?: return false
        return try {
            Socket().use { up ->
                up.connect(java.net.InetSocketAddress(url.host, url.port), 6_000)
                up.soTimeout = 40_000
                val req = StringBuilder("GET ${url.encodedPath}?${url.encodedQuery} HTTP/1.1\r\n")
                req.append("Host: ${url.host}:${url.port}\r\nAccept-Encoding: identity\r\nConnection: close\r\n")
                if (!range.isNullOrBlank()) req.append("Range: $range\r\n")
                if (auth != null) req.append("Authorization: $auth\r\n")
                req.append("\r\n")
                up.getOutputStream().apply { write(req.toString().toByteArray()); flush() }
                val ins = BufferedInputStream(up.getInputStream())
                val sb = StringBuilder()
                while (sb.length < 32_768) {
                    val b = ins.read()
                    if (b < 0) break
                    sb.append(b.toChar())
                    if (sb.endsWith("\r\n\r\n") || sb.endsWith("\n\n")) break
                }
                val lines = sb.toString().split("\n").map { it.trimEnd('\r') }
                val code = lines.firstOrNull()?.split(" ")?.getOrNull(1)?.toIntOrNull()
                if (code == null) return false
                val head = StringBuilder("HTTP/1.1 $code OK\r\n")
                for (h in KEEP) {
                    lines.drop(1).firstOrNull { it.startsWith("$h:", ignoreCase = true) }
                        ?.substringAfter(':')?.trim()?.let { head.append(h).append(": ").append(it).append("\r\n") }
                }
                head.append("Connection: close\r\n\r\n")
                out.write(head.toString().toByteArray())
                if (method != "HEAD") {
                    copy(ins, out)
                }
                out.flush()
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    private val KEEP = listOf("Content-Type", "Content-Length", "Content-Range", "Accept-Ranges")

    private fun status(code: Int, text: String): ByteArray =
        "HTTP/1.1 $code $text\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()

    private fun copy(from: java.io.InputStream, to: OutputStream): Long {
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = from.read(buf)
            if (n < 0) break
            to.write(buf, 0, n)
            total += n
        }
        return total
    }

    /** The request's lines up to the blank one, or null when the connection ended or the head is absurdly long. */
    private fun readHead(ins: BufferedInputStream): String? {
        val sb = StringBuilder()
        while (sb.length < 16_384) {
            val b = ins.read()
            if (b < 0) return null
            sb.append(b.toChar())
            if (sb.endsWith("\r\n\r\n")) return sb.toString().trimEnd()
        }
        return null
    }
}
