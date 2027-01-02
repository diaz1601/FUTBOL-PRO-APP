package com.futbolpro.app

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class BoundedStreamTransferTest {
    @Test
    fun copiesContentAtTheSizeLimit() {
        val data = byteArrayOf(1, 2, 3, 4)
        val output = ByteArrayOutputStream()

        assertEquals(4L, BoundedStreamTransfer.copy(ByteArrayInputStream(data), output, 4L))
        assertEquals(data.toList(), output.toByteArray().toList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsContentLargerThanTheLimit() {
        BoundedStreamTransfer.copy(ByteArrayInputStream(byteArrayOf(1, 2, 3)), ByteArrayOutputStream(), 2L)
    }

    @Test
    fun copiesEmptyContentWithZeroLimit() {
        assertEquals(0L, BoundedStreamTransfer.copy(ByteArrayInputStream(byteArrayOf()), ByteArrayOutputStream(), 0L))
    }
}
