package com.app2.snake

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var game: SnakeGameView
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(190, 205, 143)
        window.navigationBarColor = android.graphics.Color.rgb(190, 205, 143)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(18, 18, 18, 14)
            setBackgroundColor(android.graphics.Color.rgb(190, 205, 143))
        }
        val title = TextView(this).apply {
            text = "S N A K E"
            textSize = 27f
            setTextColor(android.graphics.Color.rgb(35, 49, 31))
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.MONOSPACE
        }
        status = TextView(this).apply {
            text = "SCORE  0"
            textSize = 17f
            setTextColor(android.graphics.Color.rgb(35, 49, 31))
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.MONOSPACE
            setPadding(0, 8, 0, 12)
        }
        game = SnakeGameView(this) { score, over ->
            status.text = if (over) "GAME OVER   SCORE $score" else "SCORE  $score"
        }
        root.addView(title, LinearLayout.LayoutParams(-1, 48))
        root.addView(status, LinearLayout.LayoutParams(-1, 42))
        root.addView(game, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        fun button(label: String, action: () -> Unit) = Button(this).apply {
            text = label; textSize = 18f; setTextColor(android.graphics.Color.rgb(35,49,31))
            setBackgroundColor(android.graphics.Color.rgb(160,179,116)); setOnClickListener { action() }
        }
        controls.addView(button("▲") { game.turn(0, -1) })
        val middle = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middle.addView(button("◀") { game.turn(-1, 0) })
        middle.addView(button("●  START / PAUSE") { game.toggle() })
        middle.addView(button("▶") { game.turn(1, 0) })
        controls.addView(middle)
        controls.addView(button("▼") { game.turn(0, 1) })
        root.addView(controls)
        setContentView(root)
    }
    override fun onPause() { super.onPause(); if (::game.isInitialized) game.pause() }
}
