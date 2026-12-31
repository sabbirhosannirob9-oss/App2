package com.app2.snake

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class SnakeGameView(
    context: Context,
    private val onState: (score: Int, gameOver: Boolean) -> Unit
) : View(context) {

    private val background = 0xff0b1220.toInt()
    private val boardColor = 0xff111c2e.toInt()
    private val gridColor = 0xff1b2a40.toInt()
    private val snakeColor = 0xff39d98a.toInt()
    private val headColor = 0xff9af8c4.toInt()
    private val foodColor = 0xffff647c.toInt()
    private val textColor = 0xffe8f0fb.toInt()
    private val mutedColor = 0xff91a4bd.toInt()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val cols = 18
    private val rows = 26
    private var snake = mutableListOf(Pair(8, 13), Pair(7, 13), Pair(6, 13))
    private var previousSnake = snake.toList()
    private var food = Pair(12, 13)
    private var bonusFood: Pair<Int, Int>? = null
    private var bonusExpiresAt = 0
    private var moveCount = 0
    private var foodsEaten = 0
    private var dx = 1
    private var dy = 0
    private var nextDx = 1
    private var nextDy = 0
    private var turnQueued = false
    private var score = 0
    private var running = false
    private var over = false
    private var hasStarted = false
    private var difficulty = 1
    private var soundEnabled = true
    private var vibrationEnabled = true
    private var moveStartedAt = 0L
    private var touchStartX = 0f
    private var touchStartY = 0f
    private data class BurstParticle(var x: Float, var y: Float, val vx: Float, val vy: Float, var life: Float, val color: Int)
    private val particles = mutableListOf<BurstParticle>()
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private val tone: ToneGenerator? = try { ToneGenerator(AudioManager.STREAM_MUSIC, 40) } catch (_: Exception) { null }
    private val handler = Handler(Looper.getMainLooper())

    private val frame = object : Runnable {
        override fun run() {
            if (!running || over) return
            val now = SystemClock.uptimeMillis()
            if (now - moveStartedAt >= speedForScore()) {
                step()
                moveStartedAt = now
            }
            updateParticles()
            invalidate()
            if (running && !over) handler.postDelayed(this, 16L)
        }
    }

    init {
        isClickable = true
        placeFood()
    }

    fun isRunning() = running
    fun isGameOver() = over

    fun setDifficulty(value: Int) {
        difficulty = value.coerceIn(0, 2)
        invalidate()
    }

    fun setSoundEnabled(enabled: Boolean) { soundEnabled = enabled }
    fun setVibrationEnabled(enabled: Boolean) { vibrationEnabled = enabled }

    fun toggle() {
        if (over) reset()
        running = !running
        handler.removeCallbacks(frame)
        if (running) {
            hasStarted = true
            moveStartedAt = SystemClock.uptimeMillis()
            handler.post(frame)
        }
        invalidate()
    }

    fun pause() {
        if (running) {
            running = false
            handler.removeCallbacks(frame)
            invalidate()
        }
    }

    fun restart() {
        handler.removeCallbacks(frame)
        reset()
        invalidate()
    }

    fun release() {
        handler.removeCallbacks(frame)
        tone?.release()
    }

    fun turn(x: Int, y: Int) {
        if (over || (x == 0 && y == 0) || turnQueued) return
        if (x == -dx && y == -dy) return
        if (x == dx && y == dy) return
        nextDx = x
        nextDy = y
        turnQueued = true
    }

    private fun speedForScore(): Long {
        val base = when (difficulty) {
            0 -> 235L
            2 -> 125L
            else -> 175L
        }
        return (base - (score / 40) * 9L).coerceAtLeast(if (difficulty == 2) 58L else 75L)
    }

    private fun reset() {
        snake = mutableListOf(Pair(8, 13), Pair(7, 13), Pair(6, 13))
        previousSnake = snake.toList()
        dx = 1
        dy = 0
        nextDx = 1
        nextDy = 0
        turnQueued = false
        score = 0
        running = false
        over = false
        hasStarted = false
        bonusFood = null
        particles.clear()
        bonusExpiresAt = 0
        moveCount = 0
        foodsEaten = 0
        placeFood()
        onState(score, false)
    }

    private fun placeFood() {
        if (snake.size >= cols * rows) {
            finishGame()
            return
        }
        food = randomFreeCell()
    }

    private fun randomFreeCell(): Pair<Int, Int> {
        var candidate: Pair<Int, Int>
        do {
            candidate = Pair(Random.nextInt(cols), Random.nextInt(rows))
        } while (snake.contains(candidate) || candidate == food || candidate == bonusFood)
        return candidate
    }

    private fun step() {
        dx = nextDx
        dy = nextDy
        turnQueued = false
        val head = Pair(
            (snake.first().first + dx + cols) % cols,
            (snake.first().second + dy + rows) % rows
        )
        moveCount++
        if (bonusFood != null && moveCount >= bonusExpiresAt) bonusFood = null
        val eatingBonus = head == bonusFood
        val eating = head == food || eatingBonus
        val collisionBody = if (eating) snake else snake.dropLast(1)
        if (collisionBody.contains(head)) {
            finishGame()
            return
        }

        previousSnake = snake.toList()
        snake.add(0, head)
        if (eating) {
            spawnBurst(head.first + .5f, head.second + .5f, if (eatingBonus) 0xffffc857.toInt() else foodColor)
            if (eatingBonus) {
                score += 30
                bonusFood = null
            } else {
                score += 10
                foodsEaten++
                if (foodsEaten % 5 == 0) {
                    bonusFood = randomFreeCell()
                    bonusExpiresAt = moveCount + 18
                }
                placeFood()
            }
            playTone(ToneGenerator.TONE_PROP_ACK, 100)
            vibrate(if (eatingBonus) 65 else 28)
            onState(score, over)
        } else {
            snake.removeAt(snake.lastIndex)
        }
    }

    private fun spawnBurst(gridX: Float, gridY: Float, color: Int) {
        repeat(10) { index ->
            val angle = (Math.PI * 2.0 * index / 10.0) + Random.nextDouble(-0.18, 0.18)
            val speed = Random.nextDouble(0.035, 0.095).toFloat()
            particles.add(BurstParticle(gridX, gridY,
                cos(angle).toFloat() * speed, sin(angle).toFloat() * speed, 1f, color))
        }
    }

    private fun updateParticles() {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.x += p.vx
            p.y += p.vy
            p.life -= 0.055f
            if (p.life <= 0f) iterator.remove()
        }
    }

    private fun finishGame() {
        over = true
        running = false
        handler.removeCallbacks(frame)
        playTone(ToneGenerator.TONE_PROP_NACK, 220)
        vibrate(110)
        onState(score, true)
        invalidate()
    }

    private fun playTone(toneType: Int, duration: Int) {
        if (soundEnabled) try { tone?.startTone(toneType, duration) } catch (_: Exception) { }
    }

    private fun vibrate(duration: Long) {
        if (!vibrationEnabled || vibrator?.hasVibrator() != true) return
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration)
            }
        } catch (_: Exception) { }
    }

    private fun lerpWrapped(from: Int, to: Int, limit: Int, progress: Float): Float {
        var delta = to - from
        if (delta > limit / 2) delta -= limit
        if (delta < -limit / 2) delta += limit
        var value = from + delta * progress
        if (value < 0f) value += limit
        if (value >= limit) value -= limit
        return value
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(background)
        val cell = min(width.toFloat() / cols, height.toFloat() / rows)
        if (cell <= 0f) return
        val boardWidth = cell * cols
        val boardHeight = cell * rows
        val left = (width - boardWidth) / 2f
        val top = (height - boardHeight) / 2f

        paint.style = Paint.Style.FILL
        paint.color = boardColor
        canvas.drawRoundRect(RectF(left, top, left + boardWidth, top + boardHeight), cell * .42f, cell * .42f, paint)
        paint.color = gridColor
        paint.strokeWidth = 1f
        for (x in 1 until cols) canvas.drawLine(left + x * cell, top, left + x * cell, top + boardHeight, paint)
        for (y in 1 until rows) canvas.drawLine(left, top + y * cell, left + boardWidth, top + y * cell, paint)

        val progress = if (running) ((SystemClock.uptimeMillis() - moveStartedAt).toFloat() / speedForScore()).coerceIn(0f, 1f) else 1f
        val centers = ArrayList<Pair<Float, Float>>(snake.size)
        snake.forEachIndexed { index, current ->
            val old = previousSnake.getOrElse(index) { previousSnake.last() }
            val gx = lerpWrapped(old.first, current.first, cols, progress)
            val gy = lerpWrapped(old.second, current.second, rows, progress)
            centers.add(Pair(left + (gx + .5f) * cell, top + (gy + .5f) * cell))
        }

        // Rounded, tapered body with soft curves at each bend.
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.color = snakeColor
        for (i in 0 until centers.lastIndex) {
            val p1 = centers[i]
            val p2 = centers[i + 1]
            val dxPixels = abs(p1.first - p2.first)
            val dyPixels = abs(p1.second - p2.second)
            if (dxPixels > cell * 1.6f || dyPixels > cell * 1.6f) continue
            val widthAtSegment = cell * (.68f - .18f * i / maxOf(1, centers.size - 1))
            paint.strokeWidth = widthAtSegment
            canvas.drawLine(p1.first, p1.second, p2.first, p2.second, paint)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(p2.first, p2.second, widthAtSegment / 2f, paint)
            paint.style = Paint.Style.STROKE
        }
        // Fine scale highlights give the body a living, subtly textured finish.
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = maxOf(1.2f, cell * .035f)
        paint.color = 0x5530a96f
        for (i in 1 until centers.lastIndex) {
            val p = centers[i]
            val before = centers[i - 1]
            val after = centers[i + 1]
            val vx = after.first - before.first
            val vy = after.second - before.second
            if (abs(vx) > cell * 2.2f || abs(vy) > cell * 2.2f) continue
            val length = kotlin.math.sqrt(vx * vx + vy * vy).coerceAtLeast(1f)
            val nx = -vy / length
            val ny = vx / length
            val radius = cell * (.19f - .035f * i / maxOf(1, centers.size - 1))
            canvas.drawLine(p.first - nx * radius, p.second - ny * radius,
                p.first + nx * radius, p.second + ny * radius, paint)
        }
        paint.style = Paint.Style.FILL
        if (centers.isNotEmpty()) {
            val tail = centers.last()
            paint.color = snakeColor
            canvas.drawCircle(tail.first, tail.second, cell * .18f, paint)
        }

        val head = centers.first()
        canvas.save()
        canvas.rotate(when {
            dx > 0 -> 0f
            dy > 0 -> 90f
            dx < 0 -> 180f
            else -> 270f
        }, head.first, head.second)
        paint.color = headColor
        canvas.drawOval(RectF(head.first - cell * .40f, head.second - cell * .32f,
            head.first + cell * .40f, head.second + cell * .32f), paint)
        paint.color = 0xff102018.toInt()
        canvas.drawCircle(head.first + cell * .20f, head.second - cell * .17f, cell * .055f, paint)
        canvas.drawCircle(head.first + cell * .20f, head.second + cell * .17f, cell * .055f, paint)
        paint.color = 0xffff7188.toInt()
        paint.strokeWidth = cell * .045f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(head.first + cell * .36f, head.second, head.first + cell * .53f, head.second, paint)
        canvas.drawLine(head.first + cell * .53f, head.second, head.first + cell * .62f, head.second - cell * .07f, paint)
        canvas.drawLine(head.first + cell * .53f, head.second, head.first + cell * .62f, head.second + cell * .07f, paint)
        canvas.restore()

        val fx = left + (food.first + .5f) * cell
        val fy = top + (food.second + .5f) * cell
        paint.style = Paint.Style.FILL
        val pulse = (0.5f + 0.5f * kotlin.math.sin(SystemClock.uptimeMillis() / 180.0)).toFloat()
        paint.color = 0x334dff9a
        canvas.drawCircle(fx, fy, cell * (.39f + pulse * .08f), paint)
        paint.color = foodColor
        canvas.drawCircle(fx, fy, cell * (.29f + pulse * .025f), paint)
        paint.color = 0xffffb3bd.toInt()
        canvas.drawCircle(fx - cell * .10f, fy - cell * .11f, cell * .065f, paint)
        bonusFood?.let { bonus ->
            val bx = left + (bonus.first + .5f) * cell
            val by = top + (bonus.second + .5f) * cell
            paint.color = 0x55ffc857
            canvas.drawCircle(bx, by, cell * (.43f + pulse * .09f), paint)
            paint.color = 0xffffc857.toInt()
            canvas.drawCircle(bx, by, cell * (.30f + pulse * .035f), paint)
            paint.color = 0xfffff0b0.toInt()
            canvas.drawCircle(bx - cell * .10f, by - cell * .11f, cell * .07f, paint)
        }

        if (!running) {
            paint.color = 0xb9000000.toInt()
            canvas.drawRoundRect(RectF(left + cell * .7f, top + boardHeight * .40f,
                left + boardWidth - cell * .7f, top + boardHeight * .60f), cell * .3f, cell * .3f, paint)
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
            paint.color = textColor
            paint.textSize = cell * .88f
            val message = when {
                over -> "GAME OVER"
                hasStarted -> "PAUSED"
                else -> "TAP PLAY TO START"
            }
            canvas.drawText(message, width / 2f, height / 2f + cell * .28f, paint)
            paint.color = mutedColor
            paint.textSize = cell * .43f
            val detail = if (over) "Tap Play Again to restart" else if (hasStarted) "Tap Resume when ready" else "Swipe to steer"
            canvas.drawText(detail, width / 2f, height / 2f + cell * 1.02f, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touchStartX = event.x
                touchStartY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                val deltaX = event.x - touchStartX
                val deltaY = event.y - touchStartY
                if (maxOf(abs(deltaX), abs(deltaY)) > 24f) {
                    if (abs(deltaX) > abs(deltaY)) turn(if (deltaX > 0) 1 else -1, 0)
                    else turn(0, if (deltaY > 0) 1 else -1)
                }
                return true
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(frame)
        super.onDetachedFromWindow()
    }
}
