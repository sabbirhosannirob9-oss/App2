package com.app2.snake

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var game: SnakeGameView
    private lateinit var status: TextView
    private lateinit var bestStatus: TextView
    private lateinit var startButton: Button
    private val prefs by lazy { getSharedPreferences("snake_scores", MODE_PRIVATE) }
    private var bestScore = 0

    private val ink = 0xff263522.toInt()
    private val lcd = 0xffbecd8f.toInt()
    private val buttonColor = 0xffa0b374.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bestScore = prefs.getInt("best_score", 0)

        window.statusBarColor = lcd
        window.navigationBarColor = lcd
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(lcd)
        }

        val title = TextView(this).apply {
            text = "S N A K E"
            textSize = 26f
            setTextColor(ink)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.MONOSPACE
        }

        status = TextView(this).apply {
            textSize = 16f
            setTextColor(ink)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.MONOSPACE
            setPadding(0, dp(4), 0, dp(2))
        }

        bestStatus = TextView(this).apply {
            textSize = 13f
            setTextColor(ink)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.MONOSPACE
            setPadding(0, 0, 0, dp(5))
        }
        updateScoreLabels(0)

        game = SnakeGameView(this) { score, over ->
            if (score > bestScore) {
                bestScore = score
                prefs.edit().putInt("best_score", bestScore).apply()
            }
            updateScoreLabels(score, over)
            if (over && ::startButton.isInitialized) startButton.text = "START"
        }

        root.addView(title, LinearLayout.LayoutParams(-1, dp(42)))
        root.addView(status, LinearLayout.LayoutParams(-1, dp(28)))
        root.addView(bestStatus, LinearLayout.LayoutParams(-1, dp(22)))
        root.addView(game, LinearLayout.LayoutParams(-1, 0, 1f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }

        val up = makeButton("▲") { game.turn(0, -1) }
        controls.addView(up, LinearLayout.LayoutParams(dp(72), dp(42)))

        val middle = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middle.addView(makeButton("◀") { game.turn(-1, 0) }, LinearLayout.LayoutParams(dp(64), dp(46)))
        startButton = makeButton("START") {
            game.toggle()
            startButton.text = if (startButton.text == "START" || startButton.text == "RESUME") "PAUSE" else "RESUME"
        }
        middle.addView(startButton, LinearLayout.LayoutParams(dp(150), dp(46)))
        middle.addView(makeButton("▶") { game.turn(1, 0) }, LinearLayout.LayoutParams(dp(64), dp(46)))
        controls.addView(middle)

        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER }
        bottom.addView(makeButton("▼") { game.turn(0, 1) }, LinearLayout.LayoutParams(dp(72), dp(42)))
        bottom.addView(makeButton("RESTART") {
            game.restart()
            startButton.text = "START"
        }, LinearLayout.LayoutParams(dp(120), dp(42)))
        controls.addView(bottom)
        root.addView(controls)
        setContentView(root)
    }

    private fun updateScoreLabels(score: Int, over: Boolean = false) {
        status.text = if (over) "GAME OVER   SCORE $score" else "SCORE  $score"
        bestStatus.text = "BEST  $bestScore"
    }

    private fun makeButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 14f
            setTextColor(ink)
            isAllCaps = false
            setPadding(dp(4), 0, dp(4), 0)
            setBackgroundColor(buttonColor)
            typeface = android.graphics.Typeface.MONOSPACE
            setOnClickListener { action() }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + .5f).toInt()

    override fun onPause() {
        super.onPause()
        if (::game.isInitialized) {
            game.pause()
            if (::startButton.isInitialized) startButton.text = "RESUME"
        }
    }

    override fun onDestroy() {
        if (::game.isInitialized) game.pause()
        super.onDestroy()
    }
}
