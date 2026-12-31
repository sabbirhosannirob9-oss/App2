package com.app2.snake

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

class MainActivity : Activity() {
    private lateinit var game: SnakeGameView
    private lateinit var scoreText: TextView
    private lateinit var bestText: TextView
    private lateinit var playButton: Button
    private val prefs by lazy { getSharedPreferences("snake_scores", MODE_PRIVATE) }
    private var bestScore = 0

    private val bg = Color.rgb(8, 14, 26)
    private val panel = Color.rgb(17, 28, 46)
    private val accent = Color.rgb(57, 217, 138)
    private val white = Color.rgb(232, 240, 251)
    private val muted = Color.rgb(145, 164, 189)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bestScore = prefs.getInt("best_score", 0)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(bg)
        }

        val heading = TextView(this).apply {
            text = "SNAKE"
            textSize = 27f
            setTextColor(white)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            letterSpacing = .12f
        }
        val subtitle = TextView(this).apply {
            text = "Classic arcade • Offline"
            textSize = 13f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        root.addView(heading, LinearLayout.LayoutParams(-1, dp(38)))
        root.addView(subtitle, LinearLayout.LayoutParams(-1, dp(24)))

        val scorePanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = rounded(panel, dp(16))
        }
        scoreText = TextView(this).apply {
            textSize = 17f
            setTextColor(white)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        bestText = TextView(this).apply {
            textSize = 13f
            setTextColor(muted)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        scorePanel.addView(scoreText, LinearLayout.LayoutParams(0, dp(34), 1f))
        scorePanel.addView(bestText, LinearLayout.LayoutParams(0, dp(34), 1f))
        root.addView(scorePanel, LinearLayout.LayoutParams(-1, dp(54)).apply {
            topMargin = dp(8)
            bottomMargin = dp(8)
        })

        game = SnakeGameView(this) { score, over ->
            if (score > bestScore) {
                bestScore = score
                prefs.edit().putInt("best_score", bestScore).apply()
            }
            updateScores(score, over)
            if (over && ::playButton.isInitialized) playButton.text = "PLAY AGAIN"
        }
        root.addView(game, LinearLayout.LayoutParams(-1, 0, 1f))

        val controlsPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = rounded(panel, dp(20))
        }
        val topControls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        topControls.addView(makeButton("▲", true) { game.turn(0, -1) }, buttonParams(68, 46))
        controlsPanel.addView(topControls)

        val middleControls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleControls.addView(makeButton("◀", true) { game.turn(-1, 0) }, buttonParams(68, 46))
        middleControls.addView(makeButton("▼", true) { game.turn(0, 1) }, buttonParams(68, 46))
        middleControls.addView(makeButton("▶", true) { game.turn(1, 0) }, buttonParams(68, 46))
        controlsPanel.addView(middleControls)

        val actions = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        playButton = makeButton("PLAY", false) {
            game.toggle()
            playButton.text = if (playButton.text == "PLAY" || playButton.text == "RESUME" || playButton.text == "PLAY AGAIN") "PAUSE" else "RESUME"
        }
        actions.addView(playButton, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(6) })
        actions.addView(makeButton("RESTART", false) {
            game.restart()
            playButton.text = "PLAY"
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(6) })
        controlsPanel.addView(actions)
        root.addView(controlsPanel, LinearLayout.LayoutParams(-1, dp(188)).apply {
            topMargin = dp(8)
        })

        val hint = TextView(this).apply {
            text = "Swipe on the board or use the direction buttons"
            textSize = 11f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, 0)
        }
        root.addView(hint, LinearLayout.LayoutParams(-1, dp(24)))
        setContentView(root)
        updateScores(0, false)
    }

    private fun updateScores(score: Int, over: Boolean) {
        scoreText.text = if (over) "GAME OVER  •  $score" else "SCORE  $score"
        bestText.text = "BEST  $bestScore"
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }
    }

    private fun buttonParams(w: Int, h: Int) = LinearLayout.LayoutParams(dp(w), dp(h)).apply {
        setMargins(dp(4), dp(2), dp(4), dp(2))
    }

    private fun makeButton(label: String, direction: Boolean, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = if (direction) 20f else 14f
            isAllCaps = false
            setTextColor(if (direction) white else bg)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
            background = rounded(if (direction) 0xff26374d.toInt() else accent, dp(14))
            stateListAnimator = null
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { action() }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + .5f).toInt()

    override fun onPause() {
        super.onPause()
        if (::game.isInitialized) {
            game.pause()
            if (::playButton.isInitialized) playButton.text = "RESUME"
        }
    }

    override fun onDestroy() {
        if (::game.isInitialized) game.pause()
        super.onDestroy()
    }
}
