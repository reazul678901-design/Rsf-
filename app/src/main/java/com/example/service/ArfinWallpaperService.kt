package com.example.service

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlin.math.cos
import kotlin.math.sin

class ArfinWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = ArfinOrbWallpaperEngine()

    inner class ArfinOrbWallpaperEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var phase = 0f

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    handler.postDelayed(this, 33L)
                }
            }
        }

        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(drawRunnable)
            if (visible) {
                handler.post(drawRunnable)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunnable)
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas() ?: return
                val w = canvas.width.toFloat()
                val h = canvas.height.toFloat()
                val cx = w / 2f
                val cy = h / 2f
                val baseRadius = minOf(w, h) * 0.24f

                canvas.drawColor(Color.rgb(6, 10, 20))

                val pulse = 1f + 0.08f * sin(phase)
                val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, cy, baseRadius * 2.2f * pulse,
                        intArrayOf(
                            Color.argb(140, 0, 229, 255),
                            Color.argb(60, 99, 102, 241),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy, baseRadius * 2.2f * pulse, auraPaint)

                for (i in 0 until 3) {
                    ringPaint.color = if (i % 2 == 0) Color.argb(170, 0, 229, 255) else Color.argb(130, 129, 140, 248)
                    val r = baseRadius * (0.9f + i * 0.25f) * (1f + 0.03f * sin(phase + i))
                    canvas.drawCircle(cx, cy, r, ringPaint)
                }

                for (p in 0 until 12) {
                    val angle = phase * 0.6f + (p * Math.PI * 2 / 12).toFloat()
                    val dist = baseRadius * (1.25f + 0.2f * sin(phase * 1.3f + p))
                    val px = cx + cos(angle) * dist
                    val py = cy + sin(angle) * dist
                    particlePaint.color = Color.argb(190, 56, 189, 248)
                    canvas.drawCircle(px, py, 5f, particlePaint)
                }

                phase += 0.05f
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }
}
