package com.susobhandash.boringlink.core.protocol

import com.susobhandash.utilities.link.LinkContract
import com.susobhandash.utilities.link.LinkEnvelope
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

/**
 * Framed wire codec:
 * [4-byte big-endian headerLength][UTF-8 JSON header (LinkEnvelope)][optional raw payloadBytes].
 */
object LinkFrameCodec {

    private const val STREAM_BUFFER_BYTES = 32 * 1024

    fun writeHeader(output: OutputStream, envelope: LinkEnvelope) {
        val headerBytes = envelope.toJson().toByteArray(StandardCharsets.UTF_8)
        require(headerBytes.size in 1..LinkContract.MAX_HEADER_BYTES) {
            "Envelope header size ${headerBytes.size} out of bounds"
        }
        val out = output as? DataOutputStream ?: DataOutputStream(output)
        out.writeInt(headerBytes.size)
        out.write(headerBytes)
        out.flush()
    }

    fun writeFrameWithBytes(output: OutputStream, envelope: LinkEnvelope, payload: ByteArray) {
        val framed = if (envelope.payloadBytes == payload.size.toLong()) {
            envelope
        } else {
            envelope.copy(payloadBytes = payload.size.toLong())
        }
        writeHeader(output, framed)
        if (payload.isNotEmpty()) {
            output.write(payload)
            output.flush()
        }
    }

    fun writeFrameStreaming(
        output: OutputStream,
        envelope: LinkEnvelope,
        payloadStream: InputStream,
        onProgress: (Long) -> Unit = {}
    ) {
        writeHeader(output, envelope)
        val expected = envelope.payloadBytes
        if (expected <= 0L) return

        val buf = ByteArray(STREAM_BUFFER_BYTES)
        var remaining = expected
        var sent = 0L
        while (remaining > 0L) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val read = payloadStream.read(buf, 0, toRead)
            if (read == -1) throw EOFException("Payload stream ended early after $sent of $expected bytes")
            output.write(buf, 0, read)
            remaining -= read
            sent += read
            onProgress(sent)
        }
        output.flush()
    }

    fun readHeaderOrNull(input: InputStream): LinkEnvelope? {
        val buffered = input as? BufferedInputStream ?: BufferedInputStream(input)
        val dataIn = DataInputStream(buffered)
        val len = try {
            dataIn.readInt()
        } catch (_: EOFException) {
            return null
        }
        require(len in 1..LinkContract.MAX_HEADER_BYTES) {
            "Invalid frame header length: $len"
        }
        val headerBytes = ByteArray(len)
        dataIn.readFully(headerBytes)
        return LinkEnvelope.fromJson(String(headerBytes, StandardCharsets.UTF_8))
    }

    fun readPayloadBytes(input: InputStream, byteCount: Long, maxBytes: Long = 32L * 1024L * 1024L): ByteArray {
        require(byteCount in 0..maxBytes) { "Payload too large for in-memory read: $byteCount" }
        if (byteCount == 0L) return ByteArray(0)
        val out = ByteArray(byteCount.toInt())
        DataInputStream(input).readFully(out)
        return out
    }

    fun copyPayloadToStream(
        input: InputStream,
        output: OutputStream,
        byteCount: Long,
        onProgress: (Long) -> Unit = {}
    ) {
        require(byteCount >= 0L) { "Negative payload size: $byteCount" }
        if (byteCount == 0L) return
        val buf = ByteArray(STREAM_BUFFER_BYTES)
        var remaining = byteCount
        var total = 0L
        val bufferedOut = output as? BufferedOutputStream ?: BufferedOutputStream(output)
        while (remaining > 0L) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val read = input.read(buf, 0, toRead)
            if (read == -1) throw EOFException("Unexpected EOF during payload transfer ($total / $byteCount)")
            bufferedOut.write(buf, 0, read)
            remaining -= read
            total += read
            onProgress(total)
        }
        bufferedOut.flush()
    }
}
