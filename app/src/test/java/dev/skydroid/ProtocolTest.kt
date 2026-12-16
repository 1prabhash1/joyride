package dev.skydroid.skydive

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import org.json.JSONObject

class ProtocolTest {
    @Test fun timing() {
        val prefix = byteArrayOf(0,0,0,1,103,12,0,0,1,104,4)
        val slice = byteArrayOf(0,0,0,1,101,99,11)
        val input = ByteBuffer.wrap(prefix + slice)
        val sample = SkydiveFrames.timedSample(input, 3_950_123_456_789, 0L)
        val bytes = ByteArray(sample.remaining()).also { sample.get(it) }
        assertArrayEquals(prefix + byteArrayOf(0,0,0,1,6,5,40), bytes.copyOf(prefix.size+7))
        assertArrayEquals(slice, bytes.takeLast(slice.size).toByteArray())
        assertEquals(0, input.position())
        val time = ByteBuffer.wrap(bytes, prefix.size + 5 + 18, 8)
        assertEquals(3950123456L, time.int.toLong() and 0xffffffffL)
        assertEquals(789L, ((time.int.toLong() and 0xffffffffL) * 1000) shr 32)
    }
    @Test fun signaling() {
        val offer = SkydiveSignaling.offer("sdp")
        assertEquals("skydive", offer.getJSONObject("session").getString("type"))
        assertEquals(0, offer.getJSONObject("transport").getInt("dcid"))
        val answer = JSONObject("""{"session":{"id":"a"},"transport":{"type":"webrtc","sdp":"v=0"}}""")
        assertEquals("a", SkydiveSignaling.parse(answer).id())
        answer.getJSONObject("transport").put("dcid", 1)
        assertThrows(java.io.IOException::class.java) { SkydiveSignaling.parse(answer) }
    }
}
