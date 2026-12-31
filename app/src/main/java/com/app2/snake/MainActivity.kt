package com.app2.snake

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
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
    private lateinit var soundButton: Button
    private lateinit var vibrationButton: Button
    private lateinit var difficultyLabel: TextView
    private val prefs by lazy { getSharedPreferences("snake_scores", MODE_PRIVATE) }
    private var bestScore = 0
    private var soundOn = true
    private var vibrationOn = true
    private var difficulty = 1

    private val bg = Color.rgb(8, 14, 26)
    private val panel = Color.rgb(17, 28, 46)
    private val accent = Color.rgb(57, 217, 138)
    private val white = Color.rgb(232, 240, 251)
    private val muted = Color.rgb(145, 164, 189)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bestScore = prefs.getInt("best_score", 0)
        soundOn = prefs.getBoolean("sound_on", true)
        vibrationOn = prefs.getBoolean("vibration_on", true)
        difficulty = prefs.getInt("difficulty", 1).coerceIn(0, 2)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(bg)
        }
        val heading = TextView(this).apply {
            text = "SNAKE"
            textSize = 26f
            setTextColor(white)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            letterSpacing = .14f
        }
        val subtitle = TextView(this).apply {
            text = "OFFLINE ARCADE"
            textSize = 11f
            setTextColor(muted)
            gravity = Gravity.CENTER
            letterSpacing = .12f
        }
        root.addView(heading, LinearLayout.LayoutParams(-1, dp(34)))
        root.addView(subtitle, LinearLayout.LayoutParams(-1, dp(19)))

        val scorePanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(5), dp(15), dp(5))
            background = rounded(panel, dp(15))
        }
        scoreText = TextView(this).apply {
            textSize = 16f
            setTextColor(white)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        bestText = TextView(this).apply {
            textSize = 13f
            setTextColor(muted)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        scorePanel.addView(scoreText, LinearLayout.LayoutParams(0, dp(32), 1f))
        scorePanel.addView(bestText, LinearLayout.LayoutParams(0, dp(32), 1f))
        root.addView(scorePanel, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(7); bottomMargin = dp(7) })

        game = SnakeGameView(this) { score, over ->
            if (score > bestScore) {
                bestScore = score
                prefs.edit().putInt("best_score", bestScore).apply()
            }
            updateScores(score, over)
            if (over && ::playButton.isInitialized) playButton.text = "PLAY AGAIN"
        }
        game.setDifficulty(difficulty)
        game.setSoundEnabled(soundOn)
        game.setVibrationEnabled(vibrationOn)
        root.addView(game, LinearLayout.LayoutParams(-1, 0, 1f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(7), dp(8), dp(7))
            background = rounded(panel, dp(18))
        }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(makeButton("▲", true) { game.turn(0, -1) }, buttonParams(64, 39))
        controls.addView(upRow)
        val dirRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        dirRow.addView(makeButton("◀", true) { game.turn(-1, 0) }, buttonParams(64, 39))
        dirRow.addView(makeButton("▼", true) { game.turn(0, 1) }, buttonParams(64, 39))
        dirRow.addView(makeButton("▶", true) { game.turn(1, 0) }, buttonParams(64, 39))
        controls.addView(dirRow)

        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) }
        playButton = makeButton("PLAY", false) {
            game.toggle()
            playButton.text = if (game.isRunning()) "PAUSE" else if (game.isGameOver()) "PLAY AGAIN" else "RESUME"
        }
        actions.addView(playButton, LinearLayout.LayoutParams(0, dp(43), 1f).apply { marginEnd = dp(5) })
        actions.addView(makeButton("RESTART", false) {
            game.restart()
            playButton.text = "PLAY"
        }, LinearLayout.LayoutParams(0, dp(43), 1f).apply { marginStart = dp(5) })
        controls.addView(actions)
        root.addView(controls, LinearLayout.LayoutParams(-1, dp(155)).apply { topMargin = dp(7) })

        difficultyLabel = TextView(this).apply {
            textSize = 11f
            setTextColor(muted)
            gravity = Gravity.CENTER
            text = "DIFFICULTY"
            setPadding(0, dp(5), 0, dp(2))
        }
        root.addView(difficultyLabel, LinearLayout.LayoutParams(-1, dp(18)))
        val settings = LinearLayout(this).apply { gravity = Gravity.CENTER }
        val difficultyNames = listOf("EASY", "NORMAL", "HARD")
        difficultyNames.forEachIndexed { index, name ->
            settings.addView(makeChoiceButton(name, index == difficulty) {
                difficulty = index
                prefs.edit().putInt("difficulty", difficulty).apply()
                game.setDifficulty(difficulty)
                refreshSettings()
            }, LinearLayout.LayoutParams(0, dp(35), 1f).apply {
                if (index != 0) marginStart = dp(4)
                if (index != 2) marginEnd = dp(4)
            })
        }
        root.addView(settings, LinearLayout.LayoutParams(-1, dp(35)))
        val toggles = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) }
        soundButton = makeButton("", false) {
            soundOn = !soundOn
            prefs.edit().putBoolean("sound_on", soundOn).apply()
            game.setSoundEnabled(soundOn)
            refreshSettings()
        }
        vibrationButton = makeButton("", false) {
            vibrationOn = !vibrationOn
            prefs.edit().putBoolean("vibration_on", vibrationOn).apply()
            game.setVibrationEnabled(vibrationOn)
            refreshSettings()
        }
        toggles.addView(soundButton, LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginEnd = dp(4) })
        toggles.addView(vibrationButton, LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginStart = dp(4) })
        root.addView(toggles, LinearLayout.LayoutParams(-1, dp(38)))
        val hint = TextView(this).apply {
            text = "SWIPE OR USE THE ARROW CONTROLS"
            textSize = 9f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        root.addView(hint, LinearLayout.LayoutParams(-1, dp(17)))
        setContentView(root)
        refreshSettings()
        updateScores(0, false)
    }

    private fun refreshSettings() {
        soundButton.text = if (soundOn) "SOUND  ON" else "SOUND  OFF"
        vibrationButton.text = if (vibrationOn) "VIBRATION  ON" else "VIBRATION  OFF"
        difficultyLabel.text = "DIFFICULTY  •  " + listOf("EASY", "NORMAL", "HARD")[difficulty]
    }

    private fun updateScores(score: Int, over: Boolean) {
        scoreText.text = if (over) "GAME OVER  $score" else "SCORE  $score"
        bestText.text = "BEST  $bestScore"
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun buttonParams(w: Int, h: Int) = LinearLayout.LayoutParams(dp(w), dp(h)).apply {
        setMargins(dp(3), dp(2), dp(3), dp(2))
    }

    private fun makeChoiceButton(label: String, selected: Boolean, action: () -> Unit): Button {\n        return Button(this).apply {\n            text = label\n            textSize = 11f\n            isAllCaps = false\n            setTextColor(if (selected) bg else white)\n            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)\n            background = rounded(if (selected) accent else 0xff26374d.toInt(), dp(10))\n            stateListAnimator = null\n            minHeight = 0\n            minimumHeight = 0\n            minWidth = 0\n            minimumWidth = 0\n            setPadding(dp(4), 0, dp(4), 0)\n            setOnClickListener { action() }\n        }\n    }\n\n    private fun makeButton(label: String, direction: Boolean, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = if (direction) 18f else 11f
            isAllCaps = false
            setTextColor(if (direction) white else bg)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
            background = rounded(if (direction) 0xff26374d.toInt() else accent, dp(11))
            stateListAnimator = null
            minHeight = 0
            minimumHeight = 0
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(4), 0, dp(4), 0)
            setOnClickListener { action() }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    override fun onPause() {
        super.onPause()
        if (::game.isInitialized) {
            game.pause()
            if (::playButton.isInitialized) playButton.text = "RESUME"
        }
    }

    override fun onDestroy() {
        if (::game.isInitialized) game.release()
        super.onDestroy()
    }
}
