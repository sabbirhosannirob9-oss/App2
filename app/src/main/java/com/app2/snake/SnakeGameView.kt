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

    private val dark = 0xff263522.toInt()
    private val headColor = 0xff182516.toInt()
    private val screen = 0xffc6d59a.toInt()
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
        if (over || (x == 0 && y == 0)) return
        if (turnQueued) return
        if (x == -dx && y == -dy) return
        if (x == dx && y == dy) return
        nextDx = x
        nextDy = y
        turnQueued = true
    }

    private fun speedForScore(): Long {
        return (175L - (score / 40) * 10L).coerceAtLeast(65L)
    }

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

        // Classic Nokia edge wrap: leaving one side enters from the opposite side.
        val head = Pair(
            (snake.first().first + dx + cols) % cols,
            (snake.first().second + dy + rows) % rows
        )
        val eating = head == food

        // The tail vacates its cell on a non-eating move.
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
        canvas.drawColor(screen)

        val cell = minOf(width.toFloat() / cols, height.toFloat() / rows)
        if (cell <= 0f) return
        val left = (width - cell * cols) / 2f
        val top = (height - cell * rows) / 2f

        paint.color = dark
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = maxOf(2f, cell * .07f)
        canvas.drawRect(left, top, left + cell * cols, top + cell * rows, paint)
        paint.style = Paint.Style.FILL

        // Rounded, connected body with a distinct head and direction-facing eyes.
        for (i in snake.indices.reversed()) {
            val part = snake[i]
            val inset = cell * if (i == 0) .06f else .10f
            val rect = RectF(
                left + part.first * cell + inset,
                top + part.second * cell + inset,
                left + (part.first + 1) * cell - inset,
                top + (part.second + 1) * cell - inset
            )
            paint.color = if (i == 0) headColor else dark
            canvas.drawRoundRect(rect, cell * .43f, cell * .43f, paint)
        }

        val head = snake.first()
        val hx = left + head.first * cell
        val hy = top + head.second * cell
        paint.color = screen
        val eyeRadius = cell * .075f
        val eyes = when {
            dx > 0 -> listOf(Pair(.68f, .34f), Pair(.68f, .66f))
            dx < 0 -> listOf(Pair(.32f, .34f), Pair(.32f, .66f))
            dy > 0 -> listOf(Pair(.34f, .68f), Pair(.66f, .68f))
            else -> listOf(Pair(.34f, .32f), Pair(.66f, .32f))
        }
        for (eye in eyes) canvas.drawCircle(hx + cell * eye.first, hy + cell * eye.second, eyeRadius, paint)

        // Classic square food pellet.
        paint.color = dark
        val fx = left + food.first * cell
        val fy = top + food.second * cell
        canvas.drawRect(fx + cell * .25f, fy + cell * .25f, fx + cell * .75f, fy + cell * .75f, paint)

        if (!running) {
            paint.color = dark
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD)
            paint.textSize = cell * 1.05f
            val message = when {
                over -> "GAME OVER"
                started -> "PAUSED"
                else -> "PRESS START"
            }
            canvas.drawText(message, width / 2f, height / 2f, paint)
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
