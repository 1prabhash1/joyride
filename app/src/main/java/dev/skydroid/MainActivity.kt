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
    private lateinit var start: Button
    private lateinit var prompt: EditText
    private lateinit var status: TextView
    private var pending: String? = null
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
            add(this, if (primary) 20 else 10, 54)
        }
        label("▼   SKYDROID", 14, 0, blue).apply { letterSpacing = .12f; setTypeface(null, Typeface.BOLD) }
        label("Skydive", 42, 20).apply { letterSpacing = -.04f; setTypeface(null, Typeface.BOLD) }
        label("Control your phone by voice or text.", 18, 2)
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
        label("Choose Skydroid controls under downloaded apps. This allows taps, swipes and editing in the focused app.", 14, 12)
        prompt = EditText(this).apply {
            hint = "Type a task or leave blank for voice"
            textSize = 16f
            setTextColor(navy)
            setHintTextColor(0xff57627b.toInt())
            background = background(Color.WHITE, 18)
            setPadding(px(16), px(12), px(16), px(12))
            minLines = 2
            maxLines = 5
            gravity = Gravity.TOP
            filters = arrayOf(android.text.InputFilter.LengthFilter(8192))
            add(this, 26)
        }
        start = button("Start Skydive", true) {
            if (SkydiveForeground.active != null) {
                SkydiveForeground.active?.end()
            } else {
                pending = prompt.text.toString().trim()
                if (pending == "" && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                else share()
            }
        }
        label("Starts on Home. Your entire screen and, in voice mode, microphone go to ChatGPT. Avoid sensitive apps. Speak when the bars light up. Tap Stop to end.", 14, 14)
        status = label("", 15, 16, blue)
        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun share() {
        val manager = getSystemService(MediaProjectionManager::class.java)!!
        startActivityForResult(manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()), 2)
    }

    override fun onRequestPermissionsResult(code: Int, names: Array<out String>, grants: IntArray) {
        super.onRequestPermissionsResult(code, names, grants)
        if (code == 1 && grants.firstOrNull() == PackageManager.PERMISSION_GRANTED) share()
        else { message = "Allow the mic for voice, or enter a typed task."; refresh() }
    }

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        super.onActivityResult(code, result, data)
        val task = pending ?: return
        pending = null
        if (code != 2 || result != RESULT_OK || data == null || SkydiveWindows.instance == null) return
        startForegroundService(Intent(this, SkydiveForeground::class.java).putExtra("projection", data).putExtra("task", task))
        prompt.text.clear()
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
        start.isEnabled = live || (access && login.signedIn && !signing)
        start.alpha = if (start.isEnabled) 1f else .45f
        start.text = if (live) "Stop Skydive" else "Start Skydive"
        status.text = message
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
