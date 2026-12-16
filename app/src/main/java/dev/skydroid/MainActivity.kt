package dev.skydroid

import android.Manifest
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.projection.*
import android.os.Bundle
import android.provider.Settings
import android.view.*
import android.widget.*
import dev.skydroid.skydive.*
import kotlinx.coroutines.*
import java.lang.ref.WeakReference

class MainActivity : Activity() {
    private val login by lazy { ChatLogin(applicationContext) }
    private lateinit var account: Button
    private lateinit var permission: Button
    private lateinit var accessHelp: TextView
    private lateinit var start: Button
    private lateinit var modes: RadioGroup
    private lateinit var voiceMode: RadioButton
    private lateinit var textMode: RadioButton
    private lateinit var prompt: EditText
    private lateinit var status: TextView
    private var pending: String? = null
    private val typing get() = textMode.isChecked
    private val dp get() = resources.displayMetrics.density
    private fun px(n: Int) = (n * dp).toInt()
    private val blue = 0xff3156db.toInt()
    private val navy = 0xff141b33.toInt()
    private fun background(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = px(radius).toFloat()
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setOnApplyWindowInsetsListener { v, insets ->
                val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(px(24), safe.top + px(36), px(24), safe.bottom + px(20))
                insets
            }
        }
        fun add(v: View, margin: Int = 0, h: Int = -2) {
            page.addView(v, LinearLayout.LayoutParams(-1, if (h > 0) px(h) else h).apply { topMargin = px(margin) })
        }
        fun label(value: String, size: Int, margin: Int, color: Int = navy) =
            TextView(this).apply {
                text = value
                textSize = size.toFloat()
                setTextColor(color)
                breakStrategy = android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED
                add(this, margin)
            }
        fun button(value: String, primary: Boolean = false, click: () -> Unit) = Button(this).apply {
            text = value
            isAllCaps = false
            textSize = 16f
            background = background(if (primary) blue else Color.WHITE, 28)
            setTextColor(if (primary) Color.WHITE else blue)
            filterTouchesWhenObscured = true
            setOnClickListener { click() }
            minimumHeight = px(if (primary) 60 else 54)
            setPadding(px(16), px(12), px(16), px(12))
            add(this, if (primary) 20 else 10)
        }
        add(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply {
                background = background(blue, 11)
                clipToOutline = true
                setImageResource(R.drawable.icon)
            }, px(42), px(42))
            addView(TextView(context).apply {
                text = getString(R.string.app_name)
                textSize = 40f
                letterSpacing = -.04f
                setTypeface(null, Typeface.BOLD)
                setTextColor(navy)
                isAccessibilityHeading = true
                setPaddingRelative(px(12), 0, 0, 0)
            })
        })
        label("Control your phone by voice or text using OpenAI’s Skydive.", 18, 10)
        add(Space(this), h = 12)
        account = button("") {
            if (login.signedIn) {
                login.signOut()
                message = ""
                refresh()
            } else {
                signing = true
                message = "Finish sign-in in your browser, then return here."
                refresh()
                val app = applicationContext
                val auth = login
                loginScope.launch {
                    val ok = runCatching {
                        auth.login { uri -> app.startActivity(Intent(Intent.ACTION_VIEW, uri)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }.isSuccess
                    withContext(Dispatchers.Main) {
                        signing = false
                        message = if (ok) "Signed in with ChatGPT." else "Sign-in didn’t finish. Try again."
                        visible?.get()?.refresh()
                    }
                }
            }
        }
        permission = button("") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        accessHelp = label("Choose Skydroid controls under downloaded apps. This allows taps, swipes and editing in the focused app.", 14, 12)
        page.addView(Space(this), LinearLayout.LayoutParams(-1, px(24), 1f))
        val muted = 0xff57627b.toInt()
        modes = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            background = background(0xffe3e7f2.toInt(), 28)
            setPadding(px(4), px(4), px(4), px(4))
        }
        fun mode(name: String) = RadioButton(this).apply {
            id = View.generateViewId()
            buttonDrawable = null
            gravity = Gravity.CENTER
            text = name
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(0, 0, 0, 0)
            filterTouchesWhenObscured = true
            modes.addView(this, RadioGroup.LayoutParams(0, px(48), 1f))
        }
        voiceMode = mode("Voice")
        textMode = mode("Text")
        modes.check(voiceMode.id)
        page.addView(modes, LinearLayout.LayoutParams(px(228), -2).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })
        // Measure the editor in both modes so its reveal never moves the selector or footer.
        prompt = EditText(this).apply {
            hint = "What should Skydroid do?"
            textSize = 16f
            setTextColor(navy)
            setHintTextColor(0xff57627b.toInt())
            background = background(Color.WHITE, 18)
            setPadding(px(16), px(12), px(16), px(12))
            setLines(3)
            gravity = Gravity.TOP or Gravity.START
            isVerticalScrollBarEnabled = true
            filters = arrayOf(android.text.InputFilter.LengthFilter(8192))
            add(this, 12)
        }
        start = button("Start", true) {
            val active = SkydiveForeground.active
            if (active != null) active.end()
            else if (typing) {
                val task = prompt.text.toString().trim()
                if (task.isNotEmpty()) {
                    pending = task
                    share()
                }
            } else {
                pending = ""
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                else share()
            }
        }.apply {
            setTypeface(null, Typeface.BOLD)
            compoundDrawablePadding = px(6)
            includeFontPadding = false
            textSize = 31f
            minimumHeight = px(184)
            background = background(blue, 96)
            setPadding(px(8), px(42), px(8), px(42))
            layoutParams = LinearLayout.LayoutParams(px(184), -2).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = px(12)
            }
        }
        modes.setOnCheckedChangeListener { _, _ ->
            if (!typing) {
                window.insetsController?.hide(WindowInsets.Type.ime())
                prompt.clearFocus()
            }
            renderTask(animate = true)
        }
        prompt.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) positionStart(false)
        }
        prompt.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) = updateStart()
        })
        status = label("", 15, 16, muted).apply {
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        page.addView(Space(this), LinearLayout.LayoutParams(-1, px(24), 1f))
        label("Sessions run on OpenAI’s servers. Skydroid sends your task and full screen, plus microphone audio in voice mode.", 14, 0, muted).apply {
            gravity = Gravity.CENTER
            setLineSpacing(px(2).toFloat(), 1f)
        }
        label("By fun.inc. Not affiliated with OpenAI.", 14, 14, muted).gravity = Gravity.CENTER
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(page)
        })
    }

    private fun share() {
        val manager = getSystemService(MediaProjectionManager::class.java)!!
        startActivityForResult(manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()), 2)
    }

    override fun onRequestPermissionsResult(code: Int, names: Array<out String>, grants: IntArray) {
        super.onRequestPermissionsResult(code, names, grants)
        if (code == 1 && grants.firstOrNull() == PackageManager.PERMISSION_GRANTED) share()
        else {
            pending = null
            message = "Allow microphone access or switch to Text."
            refresh()
        }
    }

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        super.onActivityResult(code, result, data)
        val task = pending ?: return
        pending = null
        if (code != 2 || result != RESULT_OK || data == null || SkydiveWindows.instance == null) return
        startForegroundService(Intent(this, SkydiveForeground::class.java).putExtra("projection", data).putExtra("task", task))
        if (task.isNotEmpty()) prompt.text.clear()
    }

    override fun onResume() { super.onResume(); visible = WeakReference(this); refresh() }
    override fun onPause() { visible = null; super.onPause() }
    private fun refresh() {
        val live = SkydiveForeground.active != null
        val access = SkydiveWindows.instance != null
        android.util.Log.i("Skydroid", "Ready state: connected=" + login.signedIn + ", control=" + access + ", pending=" + signing)
        account.text = when {
            signing -> "Signing in…"
            login.signedIn -> "ChatGPT connected   ·   Sign out"
            else -> "Sign in with ChatGPT"
        }
        account.isEnabled = !live && !signing
        permission.text = if (access) "✓   App control enabled" else "Enable app control   ↗"
        permission.isEnabled = !live
        accessHelp.visibility = if (access) View.GONE else View.VISIBLE
        renderTask()
        status.text = message
        status.visibility = if (message.isEmpty()) View.INVISIBLE else View.VISIBLE
    }

    private fun renderTask(animate: Boolean = false) {
        val live = SkydiveForeground.active != null
        val voice = !live && !typing
        for (mode in listOf(voiceMode, textMode)) {
            mode.isEnabled = !live
            mode.background = if (mode.isChecked) background(Color.WHITE, 24) else null
            mode.setTextColor(if (mode.isChecked) blue else 0xff57627b.toInt())
        }
        val showEditor = typing && !live
        prompt.animate().cancel()
        prompt.visibility = if (showEditor) View.VISIBLE else View.INVISIBLE
        prompt.alpha = if (showEditor && animate) 0f else 1f
        if (showEditor && animate) prompt.animate().alpha(1f).setDuration(200).start()
        positionStart(animate)
        start.apply {
            text = if (live) "Stop" else "Start"
            contentDescription = when {
                live -> "Stop Skydroid"
                voice -> "Start Skydroid with voice"
                else -> "Start typed task"
            }
            val icon = when {
                live -> R.drawable.stop
                voice -> R.drawable.microphone
                else -> R.drawable.send
            }
            setCompoundDrawablesWithIntrinsicBounds(0, icon, 0, 0)
        }
        updateStart()
    }

    private fun positionStart(animate: Boolean) {
        val offset = if (prompt.visibility == View.VISIBLE) 0f else -prompt.height.toFloat()
        for (view in listOf(start, status)) {
            view.animate().cancel()
            if (animate) view.animate().translationY(offset).setDuration(230).start()
            else view.translationY = offset
        }
    }

    private fun updateStart() {
        start.isEnabled = SkydiveForeground.active != null ||
            (SkydiveWindows.instance != null && login.signedIn && !signing && (!typing || prompt.text.isNotBlank()))
        start.alpha = if (start.isEnabled) 1f else .45f
    }

    companion object {
        private var visible: WeakReference<MainActivity>? = null
        private val loginScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineName("ChatGPT sign-in"))
        private var signing = false
        private var message = ""
        fun update(text: String? = null) {
            if (text != null) message = text
            visible?.get()?.refresh()
        }
    }
}
