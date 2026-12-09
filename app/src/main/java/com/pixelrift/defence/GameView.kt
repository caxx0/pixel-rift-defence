package com.pixelrift.defence

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.pixelrift.defence.game.Game
import kotlin.math.min

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback, Runnable {

    val game = Game(this)

    private var thread: Thread? = null

    @Volatile
    private var running = false

    @Volatile
    private var surfaceReady = false

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
    }

    fun pauseGame() {
        game.onPauseApp()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        surfaceReady = true
        startLoop()
    }

    private var surfW = 0
    private var surfH = 0

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        surfW = width
        surfH = height
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        surfaceReady = false
        stopLoop()
    }

    private fun startLoop() {
        if (running) return
        running = true
        thread = Thread(this, "GameLoop").also { it.start() }
    }

    private fun stopLoop() {
        running = false
        try {
            thread?.join(1000)
        } catch (_: InterruptedException) {
        }
        thread = null
    }

    override fun run() {
        var last = System.nanoTime()
        while (running) {
            if (!surfaceReady) {
                try {
                    Thread.sleep(10)
                } catch (_: InterruptedException) {
                }
                continue
            }
            val now = System.nanoTime()
            var dt = (now - last) / 1e9f
            last = now
            if (dt > 0.1f) dt = 0.1f
            game.update(dt)

            val canvas: Canvas = holder.lockCanvas() ?: continue
            try {
                val w = canvas.width.toFloat()
                val h = canvas.height.toFloat()
                val scale = min(w / Game.VW, h / Game.VH)
                val dx = (w - Game.VW * scale) / 2f
                val dy = (h - Game.VH * scale) / 2f
                canvas.drawColor(Color.BLACK)
                canvas.save()
                canvas.translate(dx, dy)
                canvas.scale(scale, scale)
                canvas.clipRect(0f, 0f, Game.VW.toFloat(), Game.VH.toFloat())
                game.render(canvas)
                canvas.restore()
            } catch (_: Exception) {
            } finally {
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun toGameCoords(x: Float, y: Float): Pair<Float, Float> {
        val w = if (surfW > 0) surfW.toFloat() else width.toFloat()
        val h = if (surfH > 0) surfH.toFloat() else height.toFloat()
        val scale = min(w / Game.VW, h / Game.VH)
        val dx = (w - Game.VW * scale) / 2f
        val dy = (h - Game.VH * scale) / 2f
        return Pair((x - dx) / scale, (y - dy) / scale)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val (x, y) = toGameCoords(event.x, event.y)
                game.touchDown(x, y)
                if (game.lastPressWasButton) {
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                val (x, y) = toGameCoords(event.getX(idx), event.getY(idx))
                game.touchDown(x, y)
            }
            MotionEvent.ACTION_MOVE -> {
                val (x, y) = toGameCoords(event.x, event.y)
                game.touchMove(x, y)
            }
        }
        return true
    }
}
