package com.jeiziproductions.yipyip.otaku.ui.player

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.jeiziproductions.yipyip.otaku.core.player.VolumeBoostLogic
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Media3 PCM [AudioProcessor] providing real, device-independent software amplification
 * (1.0x–2.0x linear gain with smooth ramping and soft-knee peak limiting) for decoded
 * 16-bit integer and 32-bit float PCM streams.
 *
 * At unity gain (`1.0f`), input buffers pass through untouched for zero CPU overhead
 * and bit-exact original audio fidelity.
 */
@OptIn(UnstableApi::class)
class VolumeBoostAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var targetGain: Float = VolumeBoostLogic.UNITY_LINEAR_GAIN

    private var currentGain: Float = VolumeBoostLogic.UNITY_LINEAR_GAIN

    @Volatile
    var isFormatSupported: Boolean = false
        private set

    fun setGain(linearGain: Float) {
        targetGain = linearGain.coerceIn(
            VolumeBoostLogic.UNITY_LINEAR_GAIN,
            VolumeBoostLogic.MAX_LINEAR_GAIN
        )
    }

    fun getTargetGain(): Float = targetGain

    fun resetGain() {
        targetGain = VolumeBoostLogic.UNITY_LINEAR_GAIN
        currentGain = VolumeBoostLogic.UNITY_LINEAR_GAIN
    }

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT,
            C.ENCODING_PCM_FLOAT -> {
                isFormatSupported = true
                Log.d(
                    TAG,
                    "pcmConfigured encoding=${inputAudioFormat.encoding} " +
                        "channels=${inputAudioFormat.channelCount} hz=${inputAudioFormat.sampleRate}"
                )
                inputAudioFormat
            }
            else -> {
                isFormatSupported = false
                Log.d(TAG, "pcmUnsupported encoding=${inputAudioFormat.encoding}")
                AudioProcessor.AudioFormat.NOT_SET
            }
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val desiredGain = targetGain
        val output = replaceOutputBuffer(remaining)

        // Exact pass-through when both current and target gain are at unity (1.0x).
        if (abs(desiredGain - VolumeBoostLogic.UNITY_LINEAR_GAIN) < 0.0005f &&
            abs(currentGain - VolumeBoostLogic.UNITY_LINEAR_GAIN) < 0.0005f
        ) {
            currentGain = VolumeBoostLogic.UNITY_LINEAR_GAIN
            output.put(inputBuffer)
            output.flip()
            return
        }

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> processPcm16(inputBuffer, output, remaining, desiredGain, channels)
            C.ENCODING_PCM_FLOAT -> processPcmFloat(inputBuffer, output, remaining, desiredGain, channels)
            else -> output.put(inputBuffer)
        }
        output.flip()
    }

    private fun processPcm16(
        input: ByteBuffer,
        output: ByteBuffer,
        remainingBytes: Int,
        desiredGain: Float,
        channels: Int
    ) {
        val frameSize = channels * 2
        val frameCount = remainingBytes / frameSize
        for (frame in 0 until frameCount) {
            val g = stepGain(desiredGain)
            for (ch in 0 until channels) {
                val sample = input.getShort().toFloat() / 32768f
                val boosted = VolumeBoostLogic.applySoftClip(sample * g)
                val outShort = (boosted * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
                output.putShort(outShort)
            }
        }
        while (input.hasRemaining()) {
            output.put(input.get())
        }
    }

    private fun processPcmFloat(
        input: ByteBuffer,
        output: ByteBuffer,
        remainingBytes: Int,
        desiredGain: Float,
        channels: Int
    ) {
        val frameSize = channels * 4
        val frameCount = remainingBytes / frameSize
        for (frame in 0 until frameCount) {
            val g = stepGain(desiredGain)
            for (ch in 0 until channels) {
                val sample = input.getFloat()
                val boosted = VolumeBoostLogic.applySoftClip(sample * g)
                output.putFloat(boosted)
            }
        }
        while (input.hasRemaining()) {
            output.put(input.get())
        }
    }

    private fun stepGain(desiredGain: Float): Float {
        val diff = desiredGain - currentGain
        currentGain = if (abs(diff) <= GAIN_SMOOTH_STEP) {
            desiredGain
        } else {
            currentGain + if (diff > 0f) GAIN_SMOOTH_STEP else -GAIN_SMOOTH_STEP
        }
        return currentGain
    }

    override fun onFlush() {
        currentGain = targetGain
    }

    override fun onReset() {
        targetGain = VolumeBoostLogic.UNITY_LINEAR_GAIN
        currentGain = VolumeBoostLogic.UNITY_LINEAR_GAIN
        isFormatSupported = false
    }

    companion object {
        private const val TAG = "OtakuVolumeBoost"
        // ~0.002 per frame smoothly ramps 1.0x -> 2.0x in ~10ms at 48 kHz (click-free).
        private const val GAIN_SMOOTH_STEP = 0.002f
    }
}
