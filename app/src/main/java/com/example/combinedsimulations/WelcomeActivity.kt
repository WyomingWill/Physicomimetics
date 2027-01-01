package com.example.combinedsimulations

import android.content.Context
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.abs

/**
 * The welcome cards: a few short screens shown automatically the first time the app is
 * opened, and again whenever the user presses "About / How to use" on the main menu.
 *
 * Move between cards with the Back and Next buttons or by swiping left and right.
 * Skip (or Get started on the last card) closes the cards and returns to the menu.
 *
 * The wording lives in res/values/strings.xml (welcome_title_N / welcome_body_N).
 * To add a card, add a title and a body string there and one line to `cards` below.
 */
class WelcomeActivity : AppCompatActivity() {

    private val cards = listOf(
        R.string.welcome_title_1 to R.string.welcome_body_1,
        R.string.welcome_title_2 to R.string.welcome_body_2,
        R.string.welcome_title_3 to R.string.welcome_body_3
    )

    private var page = 0

    private lateinit var content: View
    private lateinit var title: TextView
    private lateinit var body: TextView
    private lateinit var dots: TextView
    private lateinit var btnBack: Button
    private lateinit var btnNext: Button
    private lateinit var swipeDetector: GestureDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        content = findViewById(R.id.cardContent)
        title = findViewById(R.id.welcomeTitle)
        body = findViewById(R.id.welcomeBody)
        dots = findViewById(R.id.welcomeDots)
        btnBack = findViewById(R.id.btnBack)
        btnNext = findViewById(R.id.btnNext)

        page = (savedInstanceState?.getInt(STATE_PAGE) ?: 0).coerceIn(0, cards.size - 1)

        findViewById<View>(R.id.btnSkip).setOnClickListener { finish() }
        btnBack.setOnClickListener { goTo(page - 1) }
        btnNext.setOnClickListener {
            if (page == cards.size - 1) finish() else goTo(page + 1)
        }

        swipeDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                val start = e1 ?: return false
                val dx = e2.x - start.x
                val dy = e2.y - start.y
                // A mostly sideways swipe of reasonable length. Up and down movement is
                // left alone so a long card can still be scrolled.
                val minDistance = 60 * resources.displayMetrics.density
                if (abs(dx) < minDistance || abs(dx) < 1.5f * abs(dy)) return false
                if (dx < 0) goTo(page + 1) else goTo(page - 1)
                return true
            }
        })

        showPage()
    }

    /** Every touch passes through here first, so swipes work anywhere on the screen. */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        swipeDetector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_PAGE, page)
    }

    private fun goTo(newPage: Int) {
        if (newPage < 0 || newPage > cards.size - 1 || newPage == page) return
        page = newPage
        // Quick fade out, change the text, fade back in.
        content.animate().cancel()
        content.animate().alpha(0f).setDuration(110).withEndAction {
            showPage()
            content.animate().alpha(1f).setDuration(160).start()
        }.start()
    }

    private fun showPage() {
        val (titleRes, bodyRes) = cards[page]
        title.setText(titleRes)
        body.setText(bodyRes)

        val sb = StringBuilder()
        for (i in cards.indices) {
            if (i > 0) sb.append("   ")
            sb.append(if (i == page) '\u25CF' else '\u25CB')
        }
        dots.text = sb

        btnBack.visibility = if (page == 0) View.INVISIBLE else View.VISIBLE
        btnNext.setText(if (page == cards.size - 1) R.string.welcome_done else R.string.welcome_next)
    }

    companion object {
        private const val STATE_PAGE = "page"
        private const val PREFS = "physicomimetics"
        private const val KEY_WELCOME_SHOWN = "welcome_shown"

        /** True the very first time it is asked on this device, false ever after. */
        fun isFirstLaunch(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_WELCOME_SHOWN, false)) return false
            prefs.edit().putBoolean(KEY_WELCOME_SHOWN, true).apply()
            return true
        }
    }
}
