package com.app2.snake

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import android.os.Handler
import android.os.Looper
import kotlin.random.Random

class SnakeGameView(context: Context, private val onState: (Int, Boolean) -> Unit) : View(context) {
    private val dark = 0xff263522.toInt()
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
    private var score = 0
    private var running = false
    private var over = false
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (!running || over) return
            step()
            invalidate()
            if (running && !over) {
                handler.postDelayed(this, (175 - (score / 4) * 8).coerceAtLeast(65).toLong())
            }
        }
    }

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    fun toggle() {
        if (over) reset()
        running = !running
        handler.removeCallbacks(tick)
        if (running) handler.post(tick)
        invalidate()
    }

    fun pause() {
        running = false
        handler.removeCallbacks(tick)
        invalidate()
    }

    fun turn(x: Int, y: Int) {
        if (x == -dx && y == -dy) return
        nextDx = x
        nextDy = y
    }

    private fun reset() {
        snake = mutableListOf(Pair(8, 13), Pair(7, 13), Pair(6, 13))
        dx = 1
        dy = 0
        nextDx = 1
        nextDy = 0
        score = 0
        over = false
        placeFood()
        onState(score, false)
    }

    private fun placeFood() {
        if (snake.size >= cols * rows) {
            over = true
            running = false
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

        // Nokia-style wrap: crossing an edge enters from the opposite edge.
        val nx = (snake.first().first + dx + cols) % cols
        val ny = (snake.first().second + dy + rows) % rows
        val head = Pair(nx, ny)
        val eating = head == food

        // The tail moves away on a normal step, so entering its current cell is legal.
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
        val left = (width - cell * cols) / 2f
        val top = (height - cell * rows) / 2f

        paint.color = dark
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRect(left, top, left + cell * cols, top + cell * rows, paint)
        paint.style = Paint.Style.FILL

        for (i in snake.indices) {
            val p = snake[i]
            paint.color = if (i == 0) 0xff182516.toInt() else dark
            val inset = if (i == 0) 1.5f else 2.5f
            canvas.drawRect(
                left + p.first * cell + inset,
                top + p.second * cell + inset,
                left + (p.first + 1) * cell - inset,
                top + (p.second + 1) * cell - inset,
                paint
            )
        }

        paint.color = dark
        val fx = left + food.first * cell
        val fy = top + food.second * cell
        canvas.drawRect(fx + cell * .22f, fy + cell * .22f, fx + cell * .78f, fy + cell * .78f, paint)

        if (!running) {
            paint.color = dark
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = cell * 1.05f
            canvas.drawText(if (over) "GAME OVER" else "PRESS START", width / 2f, height / 2f, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val cx = width / 2f
            val cy = height / 2f
            val ax = event.x - cx
            val ay = event.y - cy
            if (kotlin.math.abs(ax) > kotlin.math.abs(ay)) {
                turn(if (ax > 0) 1 else -1, 0)
            } else {
                turn(0, if (ay > 0) 1 else -1)
            }
            return true
        }
        return true
    }
}
