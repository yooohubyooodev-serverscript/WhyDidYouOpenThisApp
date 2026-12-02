package com.kkso882.whydidyouopen

import android.animation.ArgbEvaluator
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var scene: SceneView
    private lateinit var root: FrameLayout
    private lateinit var title: TextView
    private lateinit var card: LinearLayout
    private lateinit var answer: TextView
    private lateinit var counter: TextView
    private lateinit var dontKnow: Button
    private lateinit var exit: Button

    private val handler = Handler(Looper.getMainLooper())
    private val animators = ArrayList<ValueAnimator>()
    private var titleAnim: ValueAnimator? = null
    private var answerAnim: ValueAnimator? = null
    private var count = 0
    private var exitArmed = false
    private val resetExit = Runnable {
        exitArmed = false
        exit.text = getString(R.string.exit)
    }

    private fun dp(v: Float) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics
    )

    private fun dpi(v: Float) = dp(v).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULL_SCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        root = FrameLayout(this)
        scene = SceneView(this)
        root.addView(scene, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            weightSum = 1f
            setPadding(dpi(28f), 0, dpi(28f), dpi(24f))
        }
        column.addView(View(this), LinearLayout.LayoutParams(1, 0, 0.43f))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        column.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.57f))
        root.addView(column, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        root.setOnApplyWindowInsetsListener { _, insets ->
            @Suppress("DEPRECATION")
            column.setPadding(dpi(28f), 0, dpi(28f), dpi(24f) + insets.systemWindowInsetBottom)
            insets
        }

        // title
        title = TextView(this).apply {
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            minLines = 2
            setTextColor(Color.WHITE)
            letterSpacing = 0.02f
            val sw = resources.displayMetrics.widthPixels.toFloat()
            paint.shader = LinearGradient(
                0f, 0f, sw, 0f,
                intArrayOf(Color.parseColor("#FFFFFF"), Color.parseColor("#F0ABFC"), Color.parseColor("#A5F3FC")),
                null, Shader.TileMode.CLAMP
            )
        }
        content.addView(title, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // glass card with answer
        card = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            minimumHeight = dpi(104f)
            setPadding(dpi(20f), dpi(18f), dpi(20f), dpi(18f))
            background = GradientDrawable().apply {
                cornerRadius = dp(26f)
                setColor(Color.parseColor("#26FFFFFF"))
                setStroke(dpi(1f), Color.parseColor("#40FFFFFF"))
            }
        }
        answer = TextView(this).apply {
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#C4B5FD"))
            text = getString(R.string.hint)
            setLineSpacing(0f, 1.15f)
        }
        card.addView(answer, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        content.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dpi(18f) })

        // counter chip
        counter = TextView(this).apply {
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#F5D0FE"))
            setPadding(dpi(16f), dpi(7f), dpi(16f), dpi(7f))
            background = GradientDrawable().apply {
                cornerRadius = dp(40f)
                setColor(Color.parseColor("#33A78BFA"))
                setStroke(dpi(1f), Color.parseColor("#55C4B5FD"))
            }
            visibility = View.INVISIBLE
        }
        content.addView(counter, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dpi(14f) })

        content.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        // primary button with shifting gradient
        val primaryBg = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#8B5CF6"), Color.parseColor("#EC4899"))
        ).apply { cornerRadius = dp(32f) }
        dontKnow = makeButton(getString(R.string.dont_know), primaryBg, Color.WHITE).apply {
            elevation = dp(10f)
            setOnClickListener { onDontKnow() }
        }
        content.addView(dontKnow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpi(60f)))

        val glassBg = GradientDrawable().apply {
            cornerRadius = dp(32f)
            setColor(Color.parseColor("#1AFFFFFF"))
            setStroke(dpi(1.5f), Color.parseColor("#66FFFFFF"))
        }
        exit = makeButton(getString(R.string.exit), glassBg, Color.parseColor("#E9D5FF")).apply {
            setOnClickListener { onExit() }
        }
        content.addView(exit, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpi(54f)
        ).apply { topMargin = dpi(14f) })

        setContentView(root)

        startIdleAnimations(primaryBg)
        playEntrance(listOf(title, card, counter, dontKnow, exit))
    }

    private fun makeButton(label: String, bg: GradientDrawable, textColor: Int): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            background = bg
            stateListAnimator = null
            letterSpacing = 0.03f
            setOnTouchListener { v, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.94f).scaleY(0.94f)
                        .setDuration(90).setInterpolator(DecelerateInterpolator()).start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f)
                        .setDuration(380).setInterpolator(OvershootInterpolator(3.5f)).start()
                }
                false
            }
        }
    }

    private fun startIdleAnimations(primaryBg: GradientDrawable) {
        // gradient shimmer on primary button
        val shimmer = ValueAnimator.ofObject(
            ArgbEvaluator(), Color.parseColor("#8B5CF6"), Color.parseColor("#22D3EE")
        ).apply {
            duration = 2800
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                val a = it.animatedValue as Int
                val f = it.animatedFraction
                val b = ArgbEvaluator().evaluate(f, Color.parseColor("#EC4899"), Color.parseColor("#8B5CF6")) as Int
                primaryBg.colors = intArrayOf(a, b)
            }
        }
        shimmer.start()
        animators.add(shimmer)

        // gentle floating of the primary button
        val bob = ObjectAnimator.ofFloat(dontKnow, View.TRANSLATION_Y, 0f, -dp(4f)).apply {
            duration = 1300
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            startDelay = 1400
        }
        bob.start()
        animators.add(bob)

        // slow breathing of the card (both axes - fixed bug)
        val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.018f)
        val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.018f)
        val breathe = ObjectAnimator.ofPropertyValuesHolder(card, scaleX, scaleY).apply {
            duration = 2200
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            startDelay = 1600
        }
        breathe.start()
        animators.add(breathe)
    }

    private fun playEntrance(views: List<View>) {
        views.forEachIndexed { i, v ->
            v.alpha = 0f
            v.translationY = dp(46f)
            v.animate().alpha(1f).translationY(0f)
                .setStartDelay(250L + i * 140L).setDuration(700)
                .setInterpolator(OvershootInterpolator(1.2f)).start()
        }
        counter.alpha = 0f
        counter.animate().cancel()
        counter.translationY = 0f
        handler.postDelayed({
            titleAnim = typewrite(title, getString(R.string.question), 42L)
        }, 350L)
    }

    private fun typewrite(tv: TextView, text: String, perChar: Long): ValueAnimator {
        val a = ValueAnimator.ofInt(0, text.length)
        a.duration = (text.length * perChar).coerceAtLeast(200L)
        a.interpolator = LinearInterpolator()
        a.addUpdateListener { tv.text = text.substring(0, it.animatedValue as Int) }
        a.start()
        return a
    }

    private fun onDontKnow() {
        count++
        dontKnow.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)

        val milestone = count % 5 == 0
        scene.pulse(if (milestone) 1f else 0.8f)
        scene.burstFromOrb(if (milestone) 110 else 26)

        // card shake + pop (both axes)
        card.animate().cancel()
        ObjectAnimator.ofFloat(
            card, View.TRANSLATION_X,
            0f, -dp(12f), dp(12f), -dp(8f), dp(8f), -dp(4f), 0f
        ).setDuration(460).start()
        card.scaleX = 0.94f
        card.scaleY = 0.94f
        card.animate().scaleX(1f).scaleY(1f)
            .setDuration(420).setInterpolator(OvershootInterpolator(3f)).start()

        // answer text
        val answers = resources.getStringArray(R.array.answers)
        val text = if (milestone) getString(R.string.milestone, count)
        else answers[(count - 1) % answers.size]
        answerAnim?.cancel()
        answer.setTextColor(Color.WHITE)
        answer.text = ""
        answerAnim = typewrite(answer, text, 34L)

        // counter chip
        counter.text = getString(R.string.counter, count)
        counter.animate().cancel()
        if (counter.visibility != View.VISIBLE) {
            counter.visibility = View.VISIBLE
        }
        counter.alpha = 1f
        counter.scaleX = 1.45f
        counter.scaleY = 1.45f
        counter.animate().scaleX(1f).scaleY(1f).translationY(0f)
            .setDuration(520).setInterpolator(OvershootInterpolator(3f)).start()
    }

    private fun onExit() {
        exit.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        if (!exitArmed) {
            exitArmed = true
            exit.text = getString(R.string.exit_confirm)
            scene.pulse(0.6f)
            ObjectAnimator.ofFloat(
                exit, View.TRANSLATION_X, 0f, -dp(10f), dp(10f), -dp(6f), dp(6f), 0f
            ).setDuration(380).start()
            handler.removeCallbacks(resetExit)
            handler.postDelayed(resetExit, 3000L)
        } else {
            handler.removeCallbacks(resetExit)
            scene.pulse(1f)
            scene.burstFromOrb(70)
            root.animate().alpha(0f).scaleX(1.08f).scaleY(1.08f)
                .setStartDelay(150).setDuration(550)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction { finish() }
                .start()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        titleAnim?.cancel()
        answerAnim?.cancel()
        animators.forEach { it.cancel() }
        super.onDestroy()
    }
}
