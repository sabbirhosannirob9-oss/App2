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

        // Natural snake body: continuous rounded spine, soft shading and a tapered tail.
        val centers = snake.map { part ->
            Pair(left + (part.first + .5f) * cell, top + (part.second + .5f) * cell)
        }
        val bodyWidth = cell * .68f
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = bodyWidth
        paint.color = snakeColor

        // Draw only connected neighbouring cells; edge-wrap transitions remain visually separate.
        for (i in 0 until centers.lastIndex) {
            val a = snake[i]
            val b = snake[i + 1]
            val adjacent = (abs(a.first - b.first) + abs(a.second - b.second) == 1) ||
                (abs(a.first - b.first) == cols - 1 && a.second == b.second) ||
                (abs(a.second - b.second) == rows - 1 && a.first == b.first)
            if (adjacent) {
                val widthAtSegment = bodyWidth * (1f - .22f * i / maxOf(1, centers.size - 1))
                paint.strokeWidth = widthAtSegment
                canvas.drawLine(centers[i].first, centers[i].second, centers[i + 1].first, centers[i + 1].second, paint)
                paint.style = Paint.Style.FILL
                paint.color = snakeColor
                canvas.drawCircle(centers[i + 1].first, centers[i + 1].second, widthAtSegment / 2f, paint)
                paint.style = Paint.Style.STROKE
                paint.color = snakeColor
            }
        }
        paint.style = Paint.Style.FILL

        // Tail tip, tapered into a rounded point.
        if (centers.size > 1) {
            val tail = centers.last()
            val beforeTail = centers[centers.lastIndex - 1]
            val tailRect = RectF(tail.first - cell * .18f, tail.second - cell * .18f,
                tail.first + cell * .18f, tail.second + cell * .18f)
            paint.color = snakeColor
            canvas.drawOval(tailRect, paint)
        }

        // Distinct natural head, rotated to face the current direction.
        val headCenter = centers.first()
        canvas.save()
        canvas.rotate(
            when {
                dx > 0 -> 0f
                dy > 0 -> 90f
                dx < 0 -> 180f
                else -> 270f
            },
            headCenter.first, headCenter.second
        )
        paint.color = headColor
        canvas.drawOval(
            RectF(headCenter.first - cell * .40f, headCenter.second - cell * .32f,
                headCenter.first + cell * .40f, headCenter.second + cell * .32f), paint
        )
        // Eyes sit near the front of the head.
        paint.color = 0xff102018.toInt()
        canvas.drawCircle(headCenter.first + cell * .20f, headCenter.second - cell * .18f, cell * .055f, paint)
        canvas.drawCircle(headCenter.first + cell * .20f, headCenter.second + cell * .18f, cell * .055f, paint)
        // Small forked tongue.
        paint.color = 0xffff7188.toInt()
        paint.strokeWidth = cell * .045f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(headCenter.first + cell * .36f, headCenter.second,
            headCenter.first + cell * .53f, headCenter.second, paint)
        canvas.drawLine(headCenter.first + cell * .53f, headCenter.second,
            headCenter.first + cell * .62f, headCenter.second - cell * .07f, paint)
        canvas.drawLine(headCenter.first + cell * .53f, headCenter.second,
            headCenter.first + cell * .62f, headCenter.second + cell * .07f, paint)
        canvas.restore()
        paint.style = Paint.Style.FILL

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
