package studio.alot.volna.launcher.core

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.random.Random

/**
 * Resilient DNS + HTTPS connector for Russian mobile & home networks:
 * - Tries Android system DNS first.
 * - On `UnknownHostException` (carrier UDP-53 DNS poisoning/drop), queries Yandex DNS (`77.88.8.8`),
 *   Google DNS (`8.8.8.8`), and Cloudflare DNS (`1.1.1.1`) directly by raw IPv4 address (zero system DNS needed)
 *   and connects HTTPS using a custom [SSLSocketFactory] that preserves full TLS SNI and X.509 hostname verification.
 */
object RawIpDnsAndHttp {

    private val FALLBACK_DNS_SERVERS = listOf(
        byteArrayOf(77, 88, 8, 8), // Yandex DNS (fast & unblocked across Russian ISPs)
        byteArrayOf(8, 8, 8, 8), // Google Public DNS
        byteArrayOf(1, 1, 1, 1), // Cloudflare DNS
    )

    fun openFollowingRedirects(
        urlStr: String,
        userAgent: String,
        connectTimeoutMs: Int = 20_000,
        readTimeoutMs: Int = 45_000,
    ): HttpURLConnection {
        var current = urlStr
        repeat(7) {
            val conn = openSingleHop(current, userAgent, connectTimeoutMs, readTimeoutMs)
            val code = conn.responseCode
            if (code in 301..308) {
                val loc = conn.getHeaderField("Location") ?: run {
                    conn.disconnect()
                    error("HTTP $code redirect without Location")
                }
                val resolved = URL(URL(current), loc).toString()
                conn.disconnect()
                current = resolved
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                error("HTTP $code при загрузке ${URL(current).host}")
            }
        }
        error("Слишком много перенаправлений: $urlStr")
    }

    private fun openSingleHop(
        urlStr: String,
        userAgent: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): HttpURLConnection {
        val url = URL(urlStr)
        val primary = (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("User-Agent", userAgent)
        }
        return try {
            // Trigger DNS + TCP + TLS handshake
            primary.responseCode
            primary
        } catch (uhe: UnknownHostException) {
            primary.disconnect()
            if (!url.protocol.equals("https", ignoreCase = true)) throw uhe
            val fallbackAddr = resolveIpv4ViaRawUdpDns(url.host) ?: throw uhe
            val fallbackConn = (url.openConnection() as HttpsURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", userAgent)
                sslSocketFactory = SniPinnedSslSocketFactory(
                    originalHost = url.host,
                    pinnedAddr = fallbackAddr,
                    connectTimeoutMs = connectTimeoutMs,
                )
            }
            fallbackConn.responseCode
            fallbackConn
        }
    }

    /**
     * Pure RFC 1035 UDP DNS A-record resolver against raw IPv4 DNS servers (77.88.8.8 / 8.8.8.8 / 1.1.1.1).
     * Returns an [InetAddress] carrying both [host] and the resolved 4-byte IPv4 address.
     */
    fun resolveIpv4ViaRawUdpDns(host: String): InetAddress? {
        val cleanHost = host.trim().trimEnd('.').lowercase()
        if (cleanHost.isEmpty()) return null
        val txId = Random.nextInt(1, 0xFFFF)
        val queryBytes = buildDnsQueryPacket(cleanHost, txId)

        for (serverBytes in FALLBACK_DNS_SERVERS) {
            val resolvedBytes = runCatching {
                val serverAddr = InetAddress.getByAddress(serverBytes)
                DatagramSocket().use { socket ->
                    socket.soTimeout = 2_200
                    val outPkt = DatagramPacket(queryBytes, queryBytes.size, serverAddr, 53)
                    socket.send(outPkt)
                    val respBuf = ByteArray(1024)
                    val inPkt = DatagramPacket(respBuf, respBuf.size)
                    socket.receive(inPkt)
                    parseDnsARecordResponse(respBuf, inPkt.length, txId)
                }
            }.getOrNull()

            if (resolvedBytes != null && resolvedBytes.size == 4) {
                return runCatching { InetAddress.getByAddress(cleanHost, resolvedBytes) }.getOrNull()
            }
        }
        return null
    }

    internal fun buildDnsQueryPacket(host: String, txId: Int): ByteArray {
        val baos = ByteArrayOutputStream(128)
        val dos = DataOutputStream(baos)
        dos.writeShort(txId and 0xFFFF)
        dos.writeShort(0x0100) // Standard query, Recursion Desired (RD = 1)
        dos.writeShort(1) // QDCOUNT = 1
        dos.writeShort(0) // ANCOUNT = 0
        dos.writeShort(0) // NSCOUNT = 0
        dos.writeShort(0) // ARCOUNT = 0
        for (label in host.split('.')) {
            val bytes = label.toByteArray(Charsets.UTF_8)
            require(bytes.size in 1..63) { "Invalid DNS label: $label" }
            dos.writeByte(bytes.size)
            dos.write(bytes)
        }
        dos.writeByte(0) // End of QNAME
        dos.writeShort(1) // QTYPE = A (1)
        dos.writeShort(1) // QCLASS = IN (1)
        dos.flush()
        return baos.toByteArray()
    }

    internal fun parseDnsARecordResponse(packet: ByteArray, length: Int, expectedTxId: Int): ByteArray? {
        if (length < 12) return null
        val rxId = ((packet[0].toInt() and 0xFF) shl 8) or (packet[1].toInt() and 0xFF)
        if (rxId != (expectedTxId and 0xFFFF)) return null
        val flags = ((packet[2].toInt() and 0xFF) shl 8) or (packet[3].toInt() and 0xFF)
        val rcode = flags and 0x000F
        if (rcode != 0) return null

        val qdCount = ((packet[4].toInt() and 0xFF) shl 8) or (packet[5].toInt() and 0xFF)
        val anCount = ((packet[6].toInt() and 0xFF) shl 8) or (packet[7].toInt() and 0xFF)
        if (anCount <= 0) return null

        var pos = 12
        // Skip Question section
        repeat(qdCount) {
            pos = skipDnsName(packet, length, pos)
            if (pos < 0 || pos + 4 > length) return null
            pos += 4 // QTYPE + QCLASS
        }

        // Scan Answer records for TYPE A (1), CLASS IN (1), RDLENGTH 4
        repeat(anCount) {
            pos = skipDnsName(packet, length, pos)
            if (pos < 0 || pos + 10 > length) return null
            val type = ((packet[pos].toInt() and 0xFF) shl 8) or (packet[pos + 1].toInt() and 0xFF)
            val clazz = ((packet[pos + 2].toInt() and 0xFF) shl 8) or (packet[pos + 3].toInt() and 0xFF)
            val rdLength = ((packet[pos + 8].toInt() and 0xFF) shl 8) or (packet[pos + 9].toInt() and 0xFF)
            pos += 10
            if (pos + rdLength > length) return null
            if (type == 1 && clazz == 1 && rdLength == 4) {
                return packet.copyOfRange(pos, pos + 4)
            }
            pos += rdLength
        }
        return null
    }

    private fun skipDnsName(packet: ByteArray, length: Int, startPos: Int): Int {
        var pos = startPos
        var jumps = 0
        while (pos < length && jumps < 32) {
            val len = packet[pos].toInt() and 0xFF
            when {
                len == 0 -> return pos + 1
                (len and 0xC0) == 0xC0 -> {
                    // 2-byte compression pointer terminates the current name field
                    return if (pos + 2 <= length) pos + 2 else -1
                }
                else -> {
                    pos += 1 + len
                    jumps++
                }
            }
        }
        return -1
    }
}

private class SniPinnedSslSocketFactory(
    private val originalHost: String,
    private val pinnedAddr: InetAddress,
    private val connectTimeoutMs: Int,
) : SSLSocketFactory() {

    private val delegate = getDefault() as SSLSocketFactory

    override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
    override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites

    override fun createSocket(): Socket = connectPinnedSsl(443)

    override fun createSocket(s: Socket, host: String, port: Int, autoClose: Boolean): Socket {
        val ssl = delegate.createSocket(s, originalHost, port, autoClose) as SSLSocket
        verifyPeerCertificate(ssl)
        return ssl
    }

    override fun createSocket(host: String, port: Int): Socket = connectPinnedSsl(port)

    override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket =
        connectPinnedSsl(port)

    override fun createSocket(host: InetAddress, port: Int): Socket = connectPinnedSsl(port)

    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket =
        connectPinnedSsl(port)

    private fun connectPinnedSsl(port: Int): SSLSocket {
        val raw = Socket()
        raw.connect(InetSocketAddress(pinnedAddr, if (port > 0) port else 443), connectTimeoutMs)
        val ssl = delegate.createSocket(raw, originalHost, if (port > 0) port else 443, true) as SSLSocket
        verifyPeerCertificate(ssl)
        return ssl
    }

    private fun verifyPeerCertificate(ssl: SSLSocket) {
        val session = ssl.session
        val verified = HttpsURLConnection.getDefaultHostnameVerifier().verify(originalHost, session)
        if (!verified) {
            runCatching { ssl.close() }
            throw SSLPeerUnverifiedException("Hostname verification failed for $originalHost")
        }
    }
}
