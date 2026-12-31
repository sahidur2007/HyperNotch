package com.ajit.dynamicisland

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.ajit.dynamicisland.core.IslandRepository
import com.ajit.dynamicisland.core.Prefs
import com.ajit.dynamicisland.screens.IslandTab
import com.ajit.dynamicisland.screens.SettingsTab
import com.ajit.dynamicisland.screens.Setup
import com.ajit.dynamicisland.screens.ShowsTab
import com.ajit.dynamicisland.screens.Tab
import com.ajit.dynamicisland.ui.hig.Hig
import com.ajit.dynamicisland.ui.hig.TabBar
import kotlinx.coroutines.launch

import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.WindowInsetsControllerCompat
import com.ajit.dynamicisland.ui.FaceUnlockView
import com.ajit.dynamicisland.ui.circle
import com.ajit.dynamicisland.ui.dp
import com.ajit.dynamicisland.ui.rounded

/** Three tabs: Island · What shows · Settings. First run goes through OnboardingActivity after splash. */
class MainActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_ISLAND = 0
        const val TAB_SHOWS = 1
        const val TAB_SETTINGS = 2
        private var splashShown = false
    }

    private lateinit var hig: Hig
    private lateinit var content: FrameLayout
    private lateinit var bar: TabBar
    private lateinit var island: IslandTab
    private lateinit var shows: ShowsTab
    private lateinit var settings: SettingsTab
    private val tabs = mutableListOf<Tab>()
    private var current = TAB_ISLAND

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hig = Hig(this)
        val needsOnboarding = !OnboardingActivity.done(this) && !Setup.ready(this)
        if (!OnboardingActivity.done(this) && Setup.ready(this)) {
            Prefs(this).set(OnboardingActivity.PREF_DONE, true)
        }
        island = IslandTab(this, hig)
        shows = ShowsTab(this, hig)
        settings = SettingsTab(this, hig)
        tabs += listOf(island, shows, settings)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(hig.bg) }
        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        bar = TabBar(
            hig,
            listOf(
                "Island" to R.drawable.ic_tab_island,
                "What shows" to R.drawable.ic_eye,
                "Settings" to R.drawable.ic_tab_settings,
            ),
        ) { show(it) }
        root.addView(bar, hig.mp())

        val outer = FrameLayout(this)
        outer.addView(root, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(outer)

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, i ->
            val b = i.getInsets(WindowInsetsCompat.Type.systemBars())
            content.setPadding(0, b.top, 0, 0); bar.setPadding(0, 0, 0, b.bottom); i
        }
        current = savedInstanceState?.getInt(EXTRA_TAB) ?: intent.getIntExtra(EXTRA_TAB, TAB_ISLAND)
        show(current)

        lifecycleScope.launch { IslandRepository.activities.collect { if (current == TAB_ISLAND) island.refreshPreview() } }

        if (!splashShown && savedInstanceState == null) {
            splashShown = true
            showSplash(outer) {
                if (needsOnboarding && !isFinishing) {
                    startActivity(Intent(this, OnboardingActivity::class.java))
                }
            }
        } else if (needsOnboarding) {
            startActivity(Intent(this, OnboardingActivity::class.java))
        }
    }

    private fun showSplash(parent: FrameLayout, onDone: () -> Unit) {
        val insetsCtrl = WindowInsetsControllerCompat(window, parent)
        val wasLightStatus = insetsCtrl.isAppearanceLightStatusBars
        val wasLightNav = insetsCtrl.isAppearanceLightNavigationBars
        insetsCtrl.isAppearanceLightStatusBars = false
        insetsCtrl.isAppearanceLightNavigationBars = false

        val splash = FrameLayout(this).apply {
            setBackgroundColor(0xFF05060A.toInt())
            isClickable = true
            isFocusable = true
        }

        val centerCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            alpha = 0f
            scaleX = 0.90f
            scaleY = 0.90f
        }

        // HyperNotch unlock animation bar icon preview
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(0xFF040507.toInt(), dp(36).toFloat()).apply {
                setStroke(dp(2), 0xFF34C759.toInt())
            }
            setPadding(dp(18), dp(12), dp(18), dp(12))
            elevation = dp(12).toFloat()
        }
        val face = FaceUnlockView(this).apply { color = 0xFF34C759.toInt() }
        pill.addView(face, LinearLayout.LayoutParams(dp(42), dp(42)))

        // Center punch-hole camera dot with subtle green lens glint
        val cam = FrameLayout(this).apply {
            background = circle(0xFF15181C.toInt()).apply { setStroke(dp(1), 0xFF2C333A.toInt()) }
        }
        cam.addView(
            View(this).apply { background = circle(0xFF2E5942.toInt()) },
            FrameLayout.LayoutParams(dp(6), dp(6), Gravity.TOP or Gravity.START).apply { leftMargin = dp(5); topMargin = dp(5) },
        )
        pill.addView(cam, LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(16); marginEnd = dp(16) })

        val unlockedCheck = ImageView(this).apply {
            setImageResource(R.drawable.ic_check)
            setColorFilter(0xFF34C759.toInt())
            background = circle(0x2234C759).apply { setStroke(dp(2), 0xFF34C759.toInt()) }
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        pill.addView(unlockedCheck, LinearLayout.LayoutParams(dp(38), dp(38)))

        centerCol.addView(pill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val title = TextView(this).apply {
            text = "HyperNotch"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 28f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.03f
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, 0)
        }
        centerCol.addView(title)

        val credit = TextView(this).apply {
            text = "By Sahidur rahaman made with Love 💕"
            setTextColor(0xFFAEAEB2.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
            alpha = 0f
            setPadding(dp(24), dp(10), dp(24), 0)
        }
        centerCol.addView(credit)

        splash.addView(
            centerCol,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER),
        )
        parent.addView(splash, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        var dismissed = false
        fun finishSplash() {
            if (dismissed) return
            dismissed = true
            insetsCtrl.isAppearanceLightStatusBars = wasLightStatus
            insetsCtrl.isAppearanceLightNavigationBars = wasLightNav
            splash.animate()
                .alpha(0f)
                .setDuration(360L)
                .withEndAction {
                    parent.removeView(splash)
                    onDone()
                }
                .start()
        }

        centerCol.animate()
            .alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(420L)
            .setInterpolator(DecelerateInterpolator())
            .start()
        credit.animate()
            .alpha(1f)
            .setStartDelay(260L)
            .setDuration(450L)
            .start()

        val dismissRunnable = Runnable { finishSplash() }
        splash.setOnClickListener {
            splash.removeCallbacks(dismissRunnable)
            finishSplash()
        }
        splash.postDelayed(dismissRunnable, 1950L)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasExtra(EXTRA_TAB)) show(intent.getIntExtra(EXTRA_TAB, current))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(EXTRA_TAB, current)
    }

    override fun onResume() {
        super.onResume()
        tabs[current].refresh()
        if (!Setup.ready(this)) bar.badge(TAB_ISLAND, "!")
    }

    private fun show(i: Int) {
        current = i.coerceIn(0, 2)
        content.removeAllViews()
        content.addView(tabs[current].root)
        bar.select(current)
        tabs[current].refresh()
    }

    /** Called by the Island tab once it knows the unread count. */
    fun setIslandBadge(unread: Int) = bar.badge(TAB_ISLAND, island.badge(unread))
}

/** Phone maker detection for keep-alive guidance. Component names are best-effort; we fall back to App info. */
enum class Brand(val label: String, val slug: String, val autostart: ComponentName?) {
    XIAOMI("Xiaomi / Redmi / POCO (HyperOS, MIUI)", "xiaomi", null),
    SAMSUNG("Samsung (One UI)", "samsung", ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")),
    ONEPLUS("OnePlus (OxygenOS)", "oneplus", ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")),
    OPPO("OPPO / realme (ColorOS, realme UI)", "oppo", ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")),
    VIVO("vivo / iQOO (Funtouch OS, OriginOS)", "vivo", ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")),
    HUAWEI("Huawei / Honor", "huawei", null),
    MOTOROLA("Motorola", "motorola", null),
    GOOGLE("Google Pixel", "google", null),
    OTHER("Android", "", null);

    companion object {
        fun detect(): Brand = when (android.os.Build.MANUFACTURER.lowercase()) {
            "xiaomi", "redmi", "poco" -> XIAOMI
            "samsung" -> SAMSUNG
            "oneplus" -> ONEPLUS
            "oppo", "realme" -> OPPO
            "vivo", "iqoo" -> VIVO
            "huawei", "honor" -> HUAWEI
            "motorola" -> MOTOROLA
            "google" -> GOOGLE
            else -> OTHER
        }
    }
}
