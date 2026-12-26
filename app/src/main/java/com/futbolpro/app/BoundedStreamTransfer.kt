package com.futbolpro.app

import java.io.InputStream
import java.io.OutputStream

internal object BoundedStreamTransfer {
    fun copy(input: InputStream, output: OutputStream, maxBytes: Long): Long {
        require(maxBytes >= 0L)
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return total
            require(total <= maxBytes - count) { "El vídeo supera el límite de 100 MB." }
            output.write(buffer, 0, count)
            total += count
        }
    }
}
