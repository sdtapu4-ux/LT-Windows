package com.example.communication

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.SSLSocketFactory

data class ImapHeaderResult(
    val subject: String,
    val from: String,
    val date: String,
    val snippet: String,
)

/**
 * Lightweight zero-dependency TLS IMAP/SMTP client using standard Java SSLSocket.
 * Credentials are NEVER logged. Supports standard IMAPS (993) and SMTPS (465).
 */
object MailProtocolClient {
    private const val TIMEOUT_MS = 10_000

    suspend fun fetchRecentInbox(
        host: String,
        port: Int,
        username: String,
        password: String,
        useSsl: Boolean,
        maxMessages: Int = 15,
    ): Result<List<ImapHeaderResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val socket = openSocket(host, port, useSsl)
            socket.use { sock ->
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))

                fun send(tag: String, cmd: String): List<String> {
                    writer.write("$tag $cmd\r\n")
                    writer.flush()
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        lines.add(line)
                        if (line.startsWith("$tag ")) break
                    }
                    return lines
                }

                // Server greeting
                reader.readLine()
                val escUser = escapeImap(username)
                val escPass = escapeImap(password)
                val loginResp = send("A1", "LOGIN \"$escUser\" \"$escPass\"")
                if (loginResp.none { it.startsWith("A1 OK") }) {
                    error("IMAP authentication failed. Check server host, username, and app password.")
                }

                val selResp = send("A2", "SELECT INBOX")
                var exists = 0
                for (l in selResp) {
                    val m = Regex("""\*\s+(\d+)\s+EXISTS""").find(l)
                    if (m != null) exists = m.groupValues[1].toIntOrNull() ?: 0
                }
                if (exists <= 0) {
                    send("A9", "LOGOUT")
                    return@runCatching emptyList()
                }
                val start = (exists - maxMessages + 1).coerceAtLeast(1)
                val fetchResp = send("A3", "FETCH $start:$exists (BODY.PEEK[HEADER.FIELDS (FROM SUBJECT DATE)])")
                send("A9", "LOGOUT")

                parseImapHeaders(fetchResp)
            }
        }
    }

    suspend fun sendSmtpMail(
        host: String,
        port: Int,
        username: String,
        password: String,
        fromAddress: String,
        toAddress: String,
        ccAddress: String,
        subject: String,
        body: String,
        useSsl: Boolean,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(toAddress.contains("@")) { "Enter a valid recipient email address." }
            val socket = openSocket(host, port, useSsl)
            socket.use { sock ->
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))

                fun readCode(): Pair<Int, String> {
                    var last = ""
                    while (true) {
                        val line = reader.readLine() ?: break
                        last = line
                        if (line.length >= 4 && line[3] == ' ') break
                    }
                    return (last.take(3).toIntOrNull() ?: -1) to last
                }

                fun cmd(line: String): Pair<Int, String> {
                    writer.write("$line\r\n")
                    writer.flush()
                    return readCode()
                }

                readCode() // greeting
                cmd("EHLO lt-launcher.local")
                val (authCode, _) = cmd("AUTH LOGIN")
                if (authCode !in 200..399) error("SMTP AUTH LOGIN not accepted by server (code $authCode).")
                val (uCode, _) = cmd(Base64.encodeToString(username.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
                if (uCode !in 200..399) error("SMTP username rejected (code $uCode).")
                val (pCode, _) = cmd(Base64.encodeToString(password.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
                if (pCode !in 200..299) error("SMTP authentication failed. Use an app password if required.")

                val (mCode, mLine) = cmd("MAIL FROM:<$fromAddress>")
                if (mCode !in 200..299) error("MAIL FROM rejected: $mLine")
                val (rCode, rLine) = cmd("RCPT TO:<$toAddress>")
                if (rCode !in 200..299) error("RCPT TO rejected: $rLine")
                if (ccAddress.isNotBlank() && ccAddress.contains("@")) {
                    cmd("RCPT TO:<${ccAddress.trim()}>")
                }

                val (dCode, _) = cmd("DATA")
                if (dCode !in 200..399) error("SMTP DATA rejected (code $dCode).")

                val safeBody = body.replace("\r\n", "\n").replace("\n", "\r\n").replace("\r\n.", "\r\n..")
                val headers = buildString {
                    append("From: <$fromAddress>\r\n")
                    append("To: <$toAddress>\r\n")
                    if (ccAddress.isNotBlank()) append("Cc: <${ccAddress.trim()}>\r\n")
                    append("Subject: ${subject.replace("\r", "").replace("\n", "")}\r\n")
                    append("MIME-Version: 1.0\r\n")
                    append("Content-Type: text/plain; charset=UTF-8\r\n")
                    append("\r\n")
                    append(safeBody)
                    append("\r\n.")
                }
                val (sentCode, sentLine) = cmd(headers)
                cmd("QUIT")
                if (sentCode !in 200..299) error("SMTP send failed: $sentLine")
                "Message accepted by SMTP server"
            }
        }
    }

    private fun openSocket(host: String, port: Int, useSsl: Boolean): Socket {
        require(host.isNotBlank()) { "Mail server host cannot be empty." }
        return if (useSsl) {
            val s = SSLSocketFactory.getDefault().createSocket()
            s.connect(InetSocketAddress(host.trim(), port), TIMEOUT_MS)
            s.soTimeout = TIMEOUT_MS
            s
        } else {
            val s = Socket()
            s.connect(InetSocketAddress(host.trim(), port), TIMEOUT_MS)
            s.soTimeout = TIMEOUT_MS
            s
        }
    }

    private fun escapeImap(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")

    private fun parseImapHeaders(lines: List<String>): List<ImapHeaderResult> {
        val out = mutableListOf<ImapHeaderResult>()
        var subj = ""
        var from = ""
        var date = ""
        for (raw in lines) {
            when {
                raw.startsWith("* ") && raw.contains("FETCH") -> {
                    if (subj.isNotBlank() || from.isNotBlank()) {
                        out.add(ImapHeaderResult(subj.ifBlank { "(No Subject)" }, from.ifBlank { "Unknown" }, date, "Header synced via IMAP"))
                    }
                    subj = ""; from = ""; date = ""
                }
                raw.startsWith("Subject:", ignoreCase = true) -> subj = raw.substringAfter(":").trim()
                raw.startsWith("From:", ignoreCase = true) -> from = raw.substringAfter(":").trim()
                raw.startsWith("Date:", ignoreCase = true) -> date = raw.substringAfter(":").trim()
            }
        }
        if (subj.isNotBlank() || from.isNotBlank()) {
            out.add(ImapHeaderResult(subj.ifBlank { "(No Subject)" }, from.ifBlank { "Unknown" }, date, "Header synced via IMAP"))
        }
        return out.reversed()
    }
}
