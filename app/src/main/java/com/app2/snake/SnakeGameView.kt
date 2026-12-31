package com.app2.snake

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.os.Handler
import android.os.Looper
import kotlin.math.abs
import kotlin.random.Random

class SnakeGameView(
    context: Context,
    private val onState: (score: Int, gameOver: Boolean) -> Unit
) : View(context) {

    private val background = 0xff0b1220.toInt()
    private val boardColor = 0xff111c2e.toInt()
    private val gridColor = 0xff1b2a40.toInt()
    private val snakeColor = 0xff39d98a.toInt()
    private val headColor = 0xff8df5bd.toInt()
    private val foodColor = 0xffff647c.toInt()
    private val textColor = 0xffe8f0fb.toInt()
    private val mutedColor = 0xff91a4bd.toInt()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cols = 18
    private val rows = 26

    private var snake = mutableListOf(Pair(8, 13), Pair(7, 13), Pair(6, 13))
    private var food = Pair(12, 13)
    private var dx = 1
    private var dy = 0
    private var nextDx = 1
    private var nextDy = 0
    private var turnQueued = false
    private var score = 0
    private var running = false
    private var started = false
    private var over = false
    private var touchStartX = 0f
    private var touchStartY = 0f

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (!running || over) return
            step()
            invalidate()
            if (running && !over) handler.postDelayed(this, speedForScore())
        }
    }

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        placeFood()
    }

    fun toggle() {
        if (over) reset()
        running = !running
        if (running) started = true
        handler.removeCallbacks(tick)
        if (running) handler.postDelayed(tick, speedForScore())
        invalidate()
    }

    fun pause() {
        if (running) {
            running = false
            handler.removeCallbacks(tick)
            invalidate()
        }
    }

    fun restart() {
        handler.removeCallbacks(tick)
        reset()
        invalidate()
    }

    fun turn(x: Int, y: Int) {
        if (over || (x == 0 && y == 0) || turnQueued) return
        if (x == -dx && y == -dy) return
        if (x == dx && y == dy) return
        nextDx = x
        nextDy = y
        turnQueued = true
    }

    private fun speedForScore(): Long = (175L - (score / 40) * 10L).coerceAtLeast(65L)

    private fun reset() {
        snake = mutableListOf(Pair(8, 13), Pair(7, 13), Pair(6, 13))
        dx = 1
        dy = 0
        nextDx = 1
        nextDy = 0
        turnQueued = false
        score = 0
        running = false
        started = false
        over = false
        placeFood()
        onState(score, false)
    }

    private fun placeFood() {
        if (snake.size >= cols * rows) {
            over = true
            running = false
            handler.removeCallbacks(tick)
            onState(score, true)
            return
        }
        do {
            food = Pair(Random.nextInt(cols), Random.nextInt(rows))
        } while (snake.contains(food))
    }

    private fun step() {
        dx = nextDx
        dy = nextDy
        turnQueued = false

        // Wrap around all four edges.
        val head = Pair(
            (snake.first().first + dx + cols) % cols,
            (snake.first().second + dy + rows) % rows
        )
        val eating = head == food
        val bodyToCheck = if (eating) snake else snake.dropLast(1)

        if (bodyToCheck.contains(head)) {
            over = true
            running = false
            handler.removeCallbacks(tick)
            onState(score, true)
            return
        }

        snake.add(0, head)
        if (eating) {
            score += 10
            placeFood()
            onState(score, over)
        } else {
            snake.removeAt(snake.lastIndex)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(background)

        val cell = minOf(width.toFloat() / cols, height.toFloat() / rows)
        if (cell <= 0f) return
        val boardWidth = cell * cols
        val boardHeight = cell * rows
        val left = (width - boardWidth) / 2f
        val top = (height - boardHeight) / 2f

        paint.color = boardColor
        paint.style = Paint.Style.FILL
        val boardRect = RectF(left, top, left + boardWidth, top + boardHeight)
        canvas.drawRoundRect(boardRect, cell * .45f, cell * .45f, paint)

        paint.color = gridColor
        paint.strokeWidth = 1f
        for (x in 1 until cols) {
            val px = left + x * cell
            canvas.drawLine(px, top, px, top + boardHeight, paint)
        }
        for (y in 1 until rows) {
            val py = top + y * cell
            canvas.drawLine(left, py, left + boardWidth, py, paint)
        }

        for (i in snake.indices.reversed()) {
            val part = snake[i]
            val inset = cell * if (i == 0) .055f else .11f
            val rect = RectF(
                left + part.first * cell + inset,
                top + part.second * cell + inset,
                left + (part.first + 1) * cell - inset,
                top + (part.second + 1) * cell - inset
            )
            paint.color = if (i == 0) headColor else snakeColor
            canvas.drawRoundRect(rect, cell * .32f, cell * .32f, paint)
        }

        val head = snake.first()
        val hx = left + head.first * cell
        val hy = top + head.second * cell
        paint.color = boardColor
        val eyeRadius = cell * .055f
        val eyes = when {
            dx > 0 -> listOf(Pair(.70f, .34f), Pair(.70f, .66f))
            dx < 0 -> listOf(Pair(.30f, .34f), Pair(.30f, .66f))
            dy > 0 -> listOf(Pair(.34f, .70f), Pair(.66f, .70f))
            else -> listOf(Pair(.34f, .30f), Pair(.66f, .30f))
        }
        for (eye in eyes) canvas.drawCircle(hx + cell * eye.first, hy + cell * eye.second, eyeRadius, paint)

        val fx = left + food.first * cell
        val fy = top + food.second * cell
        paint.color = foodColor
        canvas.drawCircle(fx + cell / 2f, fy + cell / 2f, cell * .34f, paint)
        paint.color = 0xffffb3bd.toInt()
        canvas.drawCircle(fx + cell * .40f, fy + cell * .38f, cell * .07f, paint)

        if (!running) {
            paint.color = textColor
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
            paint.textSize = cell * 1.05f
            val message = when {
                over -> "GAME OVER"
                started -> "PAUSED"
                else -> "TAP PLAY TO START"
            }
            canvas.drawText(message, width / 2f, height / 2f, paint)
            paint.color = mutedColor
            paint.textSize = cell * .55f
            if (over) canvas.drawText("Tap Restart to try again", width / 2f, height / 2f + cell * 1.35f, paint)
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
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}
