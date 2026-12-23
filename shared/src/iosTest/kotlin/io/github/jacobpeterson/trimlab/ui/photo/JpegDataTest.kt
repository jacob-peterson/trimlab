package io.github.jacobpeterson.trimlab.ui.photo

import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.dataUsingEncoding
import kotlin.test.Test
import kotlin.test.assertContentEquals

class JpegDataTest {
    @Test
    fun dataFromSwiftKeepsEveryByte() {
        @Suppress("CAST_NEVER_SUCCEEDS")
        val data = ("trim" as NSString).dataUsingEncoding(NSUTF8StringEncoding)

        assertContentEquals("trim".encodeToByteArray(), data?.toByteArray())
        assertContentEquals(ByteArray(0), NSData().toByteArray())
    }
}
