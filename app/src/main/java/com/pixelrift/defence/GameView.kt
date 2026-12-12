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

    val game: Game

    private var thread: Thread? = null

    @Volatile
    private var running = false

    @Volatile
    private var surfaceReady = false

    init {
        // grille dimensionnee pour que le terrain remplisse toute la largeur
        val dm = resources.displayMetrics
        val longSide = maxOf(dm.widthPixels, dm.heightPixels).toFloat()
        val shortSide = minOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(1).toFloat()
        val estViewW = longSide * Game.VH / shortSide
        val cols = (estViewW / Game.CELL).toInt().coerceIn(10, 64)
        game = Game(this, cols)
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
                // canvas virtuel : hauteur fixe (VH), largeur suivant le ratio reel
                // -> le terrain (grille) remplit toute la largeur, plus de bandes noires
                val scale = h / Game.VH
                game.viewW = w / scale
                game.viewH = h / scale
                canvas.drawColor(Color.BLACK)
                canvas.save()
                canvas.scale(scale, scale)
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
        val h = if (surfH > 0) surfH.toFloat() else height.toFloat()
        val scale = h / Game.VH
        return Pair(x / scale, y / scale)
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
            // ACTION_POINTER_DOWN ignore : un 2e doigt qui atterrit n'est
            // presque jamais un tap volontaire, on evite les declenchements parasites
            MotionEvent.ACTION_MOVE -> {
                val (x, y) = toGameCoords(event.x, event.y)
                game.touchMove(x, y)
            }
        }
        return true
    }
}
