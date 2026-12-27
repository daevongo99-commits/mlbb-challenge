package com.example.mlbbchallenge

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.CountDownTimer
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import kotlin.random.Random

class ChallengeOverlayService : Service() {

    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())

    private var level = 2
    private var inMatch = true
    private var challengeOpen = false
    private var bombOpen = false

    private var hudView: View? = null
    private var activeChallengeView: View? = null
    private var activeBombView: View? = null

    private lateinit var levelText: TextView
    private lateinit var statusText: TextView
    private lateinit var winBtn: Button
    private lateinit var choiceRow: LinearLayout

    private val levelIntervals = mapOf(1 to 35000L, 2 to 30000L, 3 to 25000L, 4 to 20000L)
    private val levelSolveTimes = mapOf(1 to 8000L, 2 to 7000L, 3 to 6000L, 4 to 5000L)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showFloatingHud()
        scheduleNextChallenge()
        scheduleNextBomb()
    }

    private fun overlayParams(w: Int, h: Int, x: Int, y: Int, focusable: Boolean): WindowManager.LayoutParams {
        val flags = if (focusable) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        return WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }
    }

    private fun sendToHomeScreen() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
    }

    private fun showFloatingHud() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#DD18181B"))
            setPadding(20, 14, 20, 14)
        }

        levelText = TextView(this).apply {
            text = "Lv$level Active"
            setTextColor(Color.parseColor("#FACC15"))
            textSize = 12f
        }
        statusText = TextView(this).apply {
            text = "IN MATCH"
            setTextColor(Color.parseColor("#EF4444"))
            textSize = 12f
        }

        winBtn = Button(this).apply {
            text = "I WON (PAUSE)"
            textSize = 11f
            setBackgroundColor(Color.parseColor("#22C55E"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                inMatch = false
                statusText.text = "PAUSED (GG!)"
                statusText.setTextColor(Color.parseColor("#22C55E"))
                visibility = View.GONE
                choiceRow.visibility = View.VISIBLE
            }
        }

        choiceRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            listOf("Lv-" to -1, "Same" to 0, "Lv+" to 1).forEach { (label, delta) ->
                addView(Button(this@ChallengeOverlayService).apply {
                    text = label
                    textSize = 10f
                    setOnClickListener {
                        level = (level + delta).coerceIn(1, 4)
                        levelText.text = "Lv$level Active"
                        statusText.text = "IN MATCH"
                        statusText.setTextColor(Color.parseColor("#EF4444"))
                        choiceRow.visibility = View.GONE
                        winBtn.visibility = View.VISIBLE
                        inMatch = true
                    }
                })
            }
        }

        val closeBtn = Button(this).apply {
            text = "QUIT"
            textSize = 10f
            setOnClickListener { stopSelf() }
        }

        box.addView(levelText)
        box.addView(statusText)
        box.addView(winBtn)
        box.addView(choiceRow)
        box.addView(closeBtn)

        hudView = box
        wm.addView(box, overlayParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, 20, 80, false))
    }

    private fun scheduleNextChallenge() {
        val delay = levelIntervals[level] ?: 30000L
        handler.postDelayed({
            if (inMatch && !challengeOpen) {
                if (level >= 3 && Random.nextBoolean()) showTeleportButton() else showMathPopup()
            }
            scheduleNextChallenge()
        }, delay)
    }

    private fun scheduleNextBomb() {
        handler.postDelayed({
            if (inMatch && level >= 4 && !bombOpen) {
                showBombPopup()
            }
            scheduleNextBomb()
        }, 40000L)
    }

    private fun generateMath(): Pair<String, String> {
        val op = listOf("+", "-", "*").random()
        return when (level) {
            1 -> when (op) {
                "+" -> { val a = Random.nextInt(5, 25); val b = Random.nextInt(5, 25); "What is $a + $b?" to "${a + b}" }
                "-" -> { val a = Random.nextInt(15, 45); val b = Random.nextInt(5, a - 2); "What is $a - $b?" to "${a - b}" }
                else -> { val a = Random.nextInt(2, 9); val b = Random.nextInt(2, 9); "What is $a × $b?" to "${a * b}" }
            }
            2 -> when (op) {
                "+" -> { val a = Random.nextInt(15, 59); val b = Random.nextInt(15, 59); "What is $a + $b?" to "${a + b}" }
                "-" -> { val a = Random.nextInt(30, 89); val b = Random.nextInt(12, a - 5); "What is $a - $b?" to "${a - b}" }
                else -> { val a = Random.nextInt(4, 15); val b = Random.nextInt(4, 15); "What is $a × $b?" to "${a * b}" }
            }
            3 -> when (op) {
                "+" -> { val a = Random.nextInt(45, 149); val b = Random.nextInt(45, 149); "What is $a + $b?" to "${a + b}" }
                "-" -> { val a = Random.nextInt(75, 199); val b = Random.nextInt(25, a - 10); "What is $a - $b?" to "${a - b}" }
                else -> { val a = Random.nextInt(8, 19); val b = Random.nextInt(6, 16); "What is $a × $b?" to "${a * b}" }
            }
            else -> when (op) {
                "+" -> { val a = Random.nextInt(120, 399); val b = Random.nextInt(120, 399); "What is $a + $b?" to "${a + b}" }
                "-" -> { val a = Random.nextInt(200, 499); val b = Random.nextInt(65, a - 20); "What is $a - $b?" to "${a - b}" }
                else -> { val a = Random.nextInt(12, 25); val b = Random.nextInt(8, 19); "What is $a × $b?" to "${a * b}" }
            }
        }
    }

    private fun showMathPopup() {
        challengeOpen = true
        val (question, answer) = generateMath()
        val solveMs = levelSolveTimes[level] ?: 7000L

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F218181B"))
            setPadding(36, 28, 36, 28)
        }
        val timerTv = TextView(this).apply { textSize = 18f; setTextColor(Color.parseColor("#EF4444")) }
        val qTv = TextView(this).apply { text = question; textSize = 18f; setTextColor(Color.WHITE) }
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(Color.WHITE)
            hint = "Answer"
            setHintTextColor(Color.GRAY)
        }

        var timer: CountDownTimer? = null
        fun closeMath(success: Boolean) {
            timer?.cancel()
            activeChallengeView?.let { wm.removeView(it) }
            activeChallengeView = null
            challengeOpen = false
            if (!success && inMatch) sendToHomeScreen()
        }

        val submit = Button(this).apply {
            text = "SUBMIT"
            setOnClickListener { closeMath(input.text.toString().trim() == answer) }
        }

        box.addView(timerTv); box.addView(qTv); box.addView(input); box.addView(submit)
        activeChallengeView = box

        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        wm.addView(box, overlayParams(650, WindowManager.LayoutParams.WRAP_CONTENT, (screenW - 650) / 2, screenH / 5, true))

        timer = object : CountDownTimer(solveMs, 100) {
            override fun onTick(ms: Long) { timerTv.text = String.format("%.1fs", ms / 1000.0) }
            override fun onFinish() { closeMath(false) }
        }.start()
    }

    private fun showTeleportButton() {
        challengeOpen = true
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#DC2626"))
            setPadding(24, 16, 24, 16)
        }
        val timerTv = TextView(this).apply { textSize = 14f; setTextColor(Color.YELLOW) }
        var timer: CountDownTimer? = null

        fun closeBtn(success: Boolean) {
            timer?.cancel()
            activeChallengeView?.let { wm.removeView(it) }
            activeChallengeView = null
            challengeOpen = false
            if (!success && inMatch) sendToHomeScreen()
        }

        val tapBtn = Button(this).apply {
            text = "TAP ME FAST!"
            setBackgroundColor(Color.parseColor("#18181B"))
            setTextColor(Color.WHITE)
            setOnClickListener { closeBtn(true) }
        }

        box.addView(timerTv); box.addView(tapBtn)
        activeChallengeView = box

        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        val rx = Random.nextInt(50, (screenW - 420).coerceAtLeast(100))
        val ry = Random.nextInt(80, (screenH - 250).coerceAtLeast(120))
        wm.addView(box, overlayParams(380, WindowManager.LayoutParams.WRAP_CONTENT, rx, ry, false))

        timer = object : CountDownTimer(5000L, 100) {
            override fun onTick(ms: Long) { timerTv.text = String.format("%.1fs", ms / 1000.0) }
            override fun onFinish() { closeBtn(false) }
        }.start()
    }

    private fun showBombPopup() {
        bombOpen = true
        val trapWire = Random.nextInt(3)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F509090B"))
            setPadding(32, 24, 32, 24)
        }
        val timerTv = TextView(this).apply { textSize = 18f; setTextColor(Color.parseColor("#F97316")) }
        val titleTv = TextView(this).apply {
            text = "CUT A WIRE! (2 Safe, 1 Boom)"
            textSize = 15f
            setTextColor(Color.WHITE)
        }

        var timer: CountDownTimer? = null
        fun closeBomb(success: Boolean) {
            timer?.cancel()
            activeBombView?.let { wm.removeView(it) }
            activeBombView = null
            bombOpen = false
            if (!success && inMatch) sendToHomeScreen()
        }

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("RED" to "#DC2626", "BLUE" to "#2563EB", "GREEN" to "#16A34A").forEachIndexed { idx, (name, hex) ->
            row.addView(Button(this).apply {
                text = name
                setBackgroundColor(Color.parseColor(hex))
                setTextColor(Color.WHITE)
                setOnClickListener { closeBomb(idx != trapWire) }
            })
        }

        box.addView(timerTv); box.addView(titleTv); box.addView(row)
        activeBombView = box

        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        wm.addView(box, overlayParams(720, WindowManager.LayoutParams.WRAP_CONTENT, (screenW - 720) / 2, (screenH * 0.55).toInt(), false))

        timer = object : CountDownTimer(6000L, 100) {
            override fun onTick(ms: Long) { timerTv.text = String.format("BOMB: %.1fs", ms / 1000.0) }
            override fun onFinish() { closeBomb(false) }
        }.start()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        hudView?.let { wm.removeView(it) }
        activeChallengeView?.let { wm.removeView(it) }
        activeBombView?.let { wm.removeView(it) }
        super.onDestroy()
    }
}
