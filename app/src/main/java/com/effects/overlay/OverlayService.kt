package com.effects.overlay

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.IBinder
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlin.math.sin
import kotlin.random.Random

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: EffectCanvasView? = null

    private data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var size: Float,
        var alpha: Int,
        var phase: Float
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        overlayView = EffectCanvasView(this)
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )

        windowManager.addView(overlayView, params)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "CLEAR_DRIFTS") {
            overlayView?.clearDrifts()
        } else {
            overlayView?.reloadConfig()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        overlayView?.let { windowManager.removeView(it) }
        getSharedPreferences("EffectsPrefs", Context.MODE_PRIVATE).edit().putBoolean("running", false).apply()
    }

    private fun startForegroundNotification() {
        val channelId = "effects_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Ефекти екрана", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Ефекти екрана активні")
            .setContentText("Натисніть, щоб змінити налаштування")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
        startForeground(101, notification)
    }

    inner class EffectCanvasView(context: Context) : View(context) {
        private var effectType = "SNOW"
        private var intensity = 1
        private var driftsEnabled = true
        private var garlandEnabled = true

        private val particles = mutableListOf<Particle>()
        private var driftHeights = FloatArray(0)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var tick = 0f

        init {
            reloadConfig()
        }

        fun reloadConfig() {
            val prefs = context.getSharedPreferences("EffectsPrefs", Context.MODE_PRIVATE)
            effectType = prefs.getString("effect", "SNOW") ?: "SNOW"
            intensity = prefs.getInt("intensity", 1)
            driftsEnabled = prefs.getBoolean("drifts", true)
            garlandEnabled = prefs.getBoolean("garland", true)
            initParticles()
        }

        fun clearDrifts() {
            for (i in driftHeights.indices) driftHeights[i] = 0f
        }

        private fun initParticles() {
            particles.clear()
            val count = when (intensity) {
                0 -> 45
                1 -> 110
                else -> 220
            }
            val w = if (width > 0) width else 1080
            val h = if (height > 0) height else 2400

            for (i in 0 until count) {
                particles.add(createParticle(w, h, randomY = true))
            }
        }

        private fun createParticle(w: Int, h: Int, randomY: Boolean): Particle {
            val startY = if (randomY) Random.nextFloat() * h else if (effectType == "FIRE") h.toFloat() else -20f
            return when (effectType) {
                "RAIN" -> Particle(
                    x = Random.nextFloat() * w,
                    y = startY,
                    vx = -2f,
                    vy = Random.nextFloat() * 18f + 22f,
                    size = Random.nextFloat() * 15f + 15f,
                    alpha = Random.nextInt(120, 220),
                    phase = 0f
                )
                "SAKURA" -> Particle(
                    x = Random.nextFloat() * w,
                    y = startY,
                    vx = Random.nextFloat() * 2f - 1f,
                    vy = Random.nextFloat() * 3f + 2f,
                    size = Random.nextFloat() * 8f + 7f,
                    alpha = Random.nextInt(180, 255),
                    phase = Random.nextFloat() * 6.28f
                )
                "STARS" -> Particle(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    vx = 0f,
                    vy = 0f,
                    size = Random.nextFloat() * 6f + 3f,
                    alpha = Random.nextInt(50, 255),
                    phase = Random.nextFloat() * 6.28f
                )
                "FIRE" -> Particle(
                    x = Random.nextFloat() * w,
                    y = startY,
                    vx = Random.nextFloat() * 3f - 1.5f,
                    vy = -(Random.nextFloat() * 6f + 4f),
                    size = Random.nextFloat() * 8f + 4f,
                    alpha = Random.nextInt(180, 255),
                    phase = Random.nextFloat() * 6.28f
                )
                else -> Particle(
                    x = Random.nextFloat() * w,
                    y = startY,
                    vx = Random.nextFloat() * 1.5f - 0.75f,
                    vy = Random.nextFloat() * 4f + 2f,
                    size = Random.nextFloat() * 6f + 3f,
                    alpha = Random.nextInt(150, 255),
                    phase = Random.nextFloat() * 6.28f
                )
            }
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            driftHeights = FloatArray(w / 10 + 2) { 0f }
            initParticles()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            tick += 0.08f

            if (garlandEnabled) {
                drawGarland(canvas)
            }

            if (effectType == "SNOW" && driftsEnabled && driftHeights.isNotEmpty()) {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(230, 240, 248, 255)
                val step = width.toFloat() / (driftHeights.size - 1)
                val path = Path()
                path.moveTo(0f, height.toFloat())
                for (i in driftHeights.indices) {
                    path.lineTo(i * step, height - driftHeights[i])
                }
                path.lineTo(width.toFloat(), height.toFloat())
                path.close()
                canvas.drawPath(path, paint)
            }

            for (p in particles) {
                when (effectType) {
                    "SNOW" -> {
                        p.y += p.vy
                        p.x += sin(tick + p.phase) * 1.2f + p.vx
                        paint.color = Color.argb(p.alpha, 255, 255, 255)
                        paint.style = Paint.Style.FILL
                        canvas.drawCircle(p.x, p.y, p.size, paint)

                        if (p.y > height) {
                            if (driftsEnabled && driftHeights.isNotEmpty()) {
                                val idx = ((p.x / width) * (driftHeights.size - 1)).toInt().coerceIn(0, driftHeights.size - 1)
                                if (driftHeights[idx] < 140f) {
                                    driftHeights[idx] += 0.35f
                                }
                            }
                            resetParticle(p)
                        }
                    }
                    "RAIN" -> {
                        p.y += p.vy
                        p.x += p.vx
                        paint.color = Color.argb(p.alpha, 174, 214, 241)
                        paint.strokeWidth = 3f
                        canvas.drawLine(p.x, p.y, p.x + p.vx, p.y + p.size, paint)
                        if (p.y > height) resetParticle(p)
                    }
                    "SAKURA" -> {
                        p.y += p.vy
                        p.x += sin(tick + p.phase) * 2.5f
                        paint.color = Color.argb(p.alpha, 255, 183, 197)
                        paint.style = Paint.Style.FILL
                        canvas.drawOval(p.x - p.size, p.y - p.size / 2, p.x + p.size, p.y + p.size / 2, paint)
                        if (p.y > height) resetParticle(p)
                    }
                    "STARS" -> {
                        val twinkle = ((sin(tick * 1.5f + p.phase) + 1f) * 127f).toInt()
                        paint.color = Color.argb(twinkle, 255, 250, 205)
                        paint.style = Paint.Style.FILL
                        canvas.drawCircle(p.x, p.y, p.size, paint)
                    }
                    "FIRE" -> {
p.y += p.vy
p.x += sin(tick * 2f + p.phase) * 2f
paint.color = Color.argb(p.alpha, 255, Random.nextInt(80, 180), 0)
paint.style = Paint.Style.FILL
canvas.drawCircle(p.x, p.y, p.size, paint)
if (p.y < 0) resetParticle(p)
}
}
}
postInvalidateDelayed(16)
}
private fun resetParticle(p: Particle) {
val fresh = createParticle(width, height, randomY = false)
p.x = fresh.x
p.y = fresh.y
p.vx = fresh.vx
p.vy = fresh.vy
}
private fun drawGarland(canvas: Canvas) {
val colors = intArrayOf(
Color.RED, Color.GREEN, Color.YELLOW, Color.CYAN, Color.MAGENTA
)
val spacing = 65f
var index = 0
paint.style = Paint.Style.FILL
var x = 30f
while (x < width - 20f) {
drawBulb(canvas, x, 35f, colors[index % colors.size], index)
drawBulb(canvas, x, height - 35f, colors[(index + 2) % colors.size], index + 1)
x += spacing
index++
}
var y = 90f
while (y < height - 80f) {
drawBulb(canvas, 25f, y, colors[index % colors.size], index)
drawBulb(canvas, width - 25f, y, colors[(index + 1) % colors.size], index + 2)
y += spacing
index++
}
}
private fun drawBulb(canvas: Canvas, cx: Float, cy: Float, baseColor: Int, idx: Int) {
val glow = ((sin(tick * 2f + idx) + 1f) * 0.5f)
paint.color = baseColor
paint.alpha = (70 + glow * 100).toInt()
canvas.drawCircle(cx, cy, 18f, paint)
paint.alpha = (180 + glow * 75).toInt()
canvas.drawCircle(cx, cy, 8f, paint)
}
}
}
