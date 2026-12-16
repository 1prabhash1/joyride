package dev.skydroid.skydive

import org.webrtc.*
import java.nio.ByteBuffer

/** STIME v3 user_data_unregistered SEI, inserted before the first coded slice.
 * The peer echoes this NTP millisecond to identify the picture it acted on. */
internal object SkydiveFrames {
    private val header = "0528768bb58b6d65473fa68d5354494d4503".chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    fun timedSample(input: ByteBuffer, ms: Long, elapsedUs: Long): ByteBuffer {
        val sample = input.slice()
        val cut = (0 until sample.limit() - 3).firstOrNull { i ->
            sample.get(i).toInt() == 0 && sample.get(i+1).toInt() == 0 && sample.get(i+2).toInt() == 1 &&
                (sample.get(i+3).toInt() and 31) in 1..5
        } ?: error("Missing H.264 slice")
        val at = if (cut > 0 && sample.get(cut-1).toInt() == 0) cut-1 else cut
        val fraction = (((ms % 1000) shl 32) + 999) / 1000
        val payload = ByteBuffer.allocate(42).put(header).putInt((ms / 1000).toInt())
            .putInt(fraction.toInt()).putLong(elapsedUs).putLong(Long.MIN_VALUE).array()
        val out = ByteBuffer.allocateDirect(sample.remaining() + 72)
        out.put(sample.duplicate().apply { limit(at) }).putInt(1).put(6)
        var zeros = 0
        for (b in payload) {
            if (zeros == 2 && (b.toInt() and 255) <= 3) { out.put(3); zeros = 0 }
            out.put(b)
            zeros = if (b.toInt() == 0) zeros + 1 else 0
        }
        out.put(0x80.toByte()).put(sample.apply { position(at) })
        return out.apply { flip() }
    }
}

internal class SkydiveVideo(context: EglBase.Context,
    val generation: () -> Long, val frame: (Long, Long, Int, Int) -> Unit,
    val failed: () -> Unit) : VideoEncoderFactory {
    private val factory = HardwareVideoEncoderFactory(context, false, false)
    private val start = System.nanoTime()
    private val ntp = System.currentTimeMillis() + 2_208_988_800_000L
    override fun getSupportedCodecs() = factory.supportedCodecs.filter { it.name == "H264" }.toTypedArray()
    override fun createEncoder(codec: VideoCodecInfo): VideoEncoder? {
        if (codec.name != "H264") return null
        val encoder = factory.createEncoder(codec) ?: return null
        return object : VideoEncoder by encoder {
            private val inputs = java.util.concurrent.ConcurrentHashMap<Long, Long>()
            override fun encode(frame: VideoFrame, info: VideoEncoder.EncodeInfo): VideoCodecStatus {
                if (inputs.size > 64) inputs.clear()
                inputs[frame.timestampNs / 1_000_000] = generation()
                return encoder.encode(frame, info)
            }
            override fun initEncode(settings: VideoEncoder.Settings, callback: VideoEncoder.Callback) =
                encoder.initEncode(settings) { image, info ->
                    try {
                        val elapsed = (System.nanoTime() - start) / 1000
                        val stamp = ntp + elapsed / 1000
                        val data = SkydiveFrames.timedSample(image.buffer, stamp, elapsed)
                        val timed = EncodedImage.builder().setBuffer(data, null)
                            .setEncodedWidth(image.encodedWidth).setEncodedHeight(image.encodedHeight)
                            .setCaptureTimeNs(image.captureTimeNs).setRotation(image.rotation)
                            .setFrameType(image.frameType).setQp(image.qp).createEncodedImage()
                        try {
                            val epoch = inputs.remove(image.captureTimeNs / 1_000_000)
                            if (epoch != null && epoch >= 0) frame(epoch, stamp, image.encodedWidth, image.encodedHeight)
                            callback.onEncodedFrame(timed, info)
                        } finally { timed.release() }
                    } catch (_: Exception) { failed() }
                }
        }
    }
}
