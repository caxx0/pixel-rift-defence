package com.pixelrift.defence.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import java.io.File

/**
 * Effets sonores synthétisés (générés en PCM puis joués via SoundPool).
 */
object Sfx {

    private const val RATE = 22050

    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()
    private val last = HashMap<String, Long>()
    var muted = false

    fun init(context: Context) {
        if (pool != null) return
        pool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()

        val dir = File(context.cacheDir, "sfx")
        dir.mkdirs()

        val specs = mapOf(
            "shoot" to wav(tone(900f, 400f, 0.05f, 0.16f, SQUARE)),
            "mortar" to wav(tone(200f, 70f, 0.14f, 0.3f, SINE)),
            "zap" to wav(tone(1600f, 220f, 0.08f, 0.2f, SQUARE)),
            "coin" to wav(concat(tone(990f, 990f, 0.045f, 0.18f, SQUARE), tone(1480f, 1480f, 0.07f, 0.18f, SQUARE))),
            "build" to wav(tone(160f, 60f, 0.11f, 0.35f, SINE)),
            "sell" to wav(tone(820f, 480f, 0.09f, 0.2f, SQUARE)),
            "leak" to wav(tone(300f, 55f, 0.35f, 0.4f, SAW)),
            "horn" to wav(mix(tone(220f, 220f, 0.28f, 0.22f, SQUARE), tone(330f, 330f, 0.28f, 0.16f, SQUARE))),
            "win" to wav(arp(listOf(523f, 659f, 784f, 1046f), 0.13f, 0.22f)),
            "lose" to wav(arp(listOf(392f, 330f, 262f, 196f), 0.18f, 0.25f)),
            "click" to wav(tone(1200f, 1200f, 0.03f, 0.14f, SQUARE)),
            "error" to wav(tone(190f, 140f, 0.12f, 0.28f, SQUARE)),
            "hit" to wav(noise(0.04f, 0.12f))
        )

        for ((name, bytes) in specs) {
            val f = File(dir, "$name.wav")
            if (!f.exists()) {
                try {
                    f.writeBytes(bytes)
                } catch (_: Exception) {
                }
            }
            ids[name] = pool!!.load(f.absolutePath, 1)
        }
    }

    fun play(name: String, vol: Float = 1f) {
        if (muted) return
        val p = pool ?: return
        val now = SystemClock.elapsedRealtime()
        if (now - (last[name] ?: 0L) < 40) return
        last[name] = now
        val id = ids[name] ?: return
        p.play(id, vol, vol, 1, 0, 1f)
    }

    fun release() {
        pool?.release()
        pool = null
        ids.clear()
    }

    // ---------------- synthèse ----------------

    private const val SINE = 0
    private const val SQUARE = 1
    private const val SAW = 2
    private const val NOISE = 3

    private fun tone(f0: Float, f1: Float, dur: Float, vol: Float, shape: Int): FloatArray {
        val n = (RATE * dur).toInt().coerceAtLeast(1)
        val out = FloatArray(n)
        var phase = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val f = f0 + (f1 - f0) * t
            phase += f / RATE
            val env = 1f - t
            val s = when (shape) {
                SINE -> kotlin.math.sin(phase * 2f * Math.PI.toFloat())
                SQUARE -> if (phase % 1f < 0.5f) 0.7f else -0.7f
                SAW -> 2f * (phase % 1f) - 1f
                else -> 0f
            }
            out[i] = s * vol * env
        }
        return out
    }

    private fun noise(dur: Float, vol: Float): FloatArray {
        val n = (RATE * dur).toInt().coerceAtLeast(1)
        val out = FloatArray(n)
        var s = 12345
        for (i in 0 until n) {
            s = s * 1103515245 + 12345
            val r = ((s shr 16) and 0x7FFF) / 32768f - 0.5f
            out[i] = r * 2f * vol * (1f - i.toFloat() / n)
        }
        return out
    }

    private fun mix(vararg parts: FloatArray): FloatArray {
        val n = parts.maxOf { it.size }
        val out = FloatArray(n)
        for (p in parts) for (i in p.indices) out[i] += p[i]
        var max = 0.001f
        for (v in out) if (kotlin.math.abs(v) > max) max = kotlin.math.abs(v)
        if (max > 1f) for (i in out.indices) out[i] /= max
        return out
    }

    private fun concat(vararg parts: FloatArray): FloatArray {
        val n = parts.sumOf { it.size }
        val out = FloatArray(n)
        var off = 0
        for (p in parts) {
            p.copyInto(out, off)
            off += p.size
        }
        return out
    }

    private fun arp(freqs: List<Float>, step: Float, vol: Float): FloatArray {
        val parts = freqs.map { f -> tone(f, f, step, vol, SQUARE) }
        return concat(*parts.toTypedArray())
    }

    private fun wav(samples: FloatArray): ByteArray {
        val n = samples.size
        val out = ByteArray(44 + n * 2)
        fun le32(off: Int, v: Int) {
            out[off] = v.toByte(); out[off + 1] = (v shr 8).toByte()
            out[off + 2] = (v shr 16).toByte(); out[off + 3] = (v shr 24).toByte()
        }
        fun le16(off: Int, v: Int) {
            out[off] = v.toByte(); out[off + 1] = (v shr 8).toByte()
        }
        out[0] = 'R'.code.toByte(); out[1] = 'I'.code.toByte(); out[2] = 'F'.code.toByte(); out[3] = 'F'.code.toByte()
        le32(4, 36 + n * 2)
        out[8] = 'W'.code.toByte(); out[9] = 'A'.code.toByte(); out[10] = 'V'.code.toByte(); out[11] = 'E'.code.toByte()
        out[12] = 'f'.code.toByte(); out[13] = 'm'.code.toByte(); out[14] = 't'.code.toByte(); out[15] = ' '.code.toByte()
        le32(16, 16)
        le16(20, 1)
        le16(22, 1)
        le32(24, RATE)
        le32(28, RATE * 2)
        le16(32, 2)
        le16(34, 16)
        out[36] = 'd'.code.toByte(); out[37] = 'a'.code.toByte(); out[38] = 't'.code.toByte(); out[39] = 'a'.code.toByte()
        le32(40, n * 2)
        for (i in 0 until n) {
            val v = (samples[i] * 32767f).toInt().coerceIn(-32768, 32767)
            le16(44 + i * 2, v)
        }
        return out
    }
}
