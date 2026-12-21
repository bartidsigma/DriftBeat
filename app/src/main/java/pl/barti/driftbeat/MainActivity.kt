package pl.barti.driftbeat

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.bluetooth.BluetoothManager
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var p: Prefs
    private var scroll: ScrollView? = null

    // Paleta "noc na torze": prawie czarny fiolet w tle, neonowy róż jako akcent,
    // zieleń Spotify tylko dla potwierdzeń. Spójna z ikoną (pomarańcz -> róż -> fiolet).
    private val cBg = Color.parseColor("#0B0710")
    private val cCard = Color.parseColor("#151021")
    private val cField = Color.parseColor("#1D1630")
    private val cStroke = Color.parseColor("#2A2140")
    private val cText = Color.parseColor("#F6F2FF")
    private val cDim = Color.parseColor("#9A8FB5")
    private val cAccent = Color.parseColor("#FF3D81")
    private val cOk = Color.parseColor("#1ED760")
    private val cWarn = Color.parseColor("#FFB020")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        p = Prefs(this)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    /** Przebudowa ekranu z zachowaniem pozycji przewijania. */
    private fun refresh() {
        val y = scroll?.scrollY ?: 0
        val sv = buildUi()
        scroll = sv
        setContentView(sv)
        sv.post { sv.scrollTo(0, y) }
    }

    // ---------------------------------------------------------------- pomocnicze

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun installed(pkg: String) = packageManager.getLaunchIntentForPackage(pkg) != null

    private fun rounded(fill: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0) =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), strokeColor)
        }

    private fun tv(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(color)
        typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    }

    private fun space(parent: LinearLayout, hDp: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(hDp)))
    }

    private fun section(parent: LinearLayout, t: String) {
        parent.addView(tv(t.uppercase(), 12f, cDim, true).apply {
            letterSpacing = 0.08f
            setPadding(dp(6), dp(14), 0, dp(8))
        })
    }

    private fun card(parent: LinearLayout): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cCard, 20, cStroke, 1)
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        parent.addView(c, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(4) })
        return c
    }

    private fun divider(parent: LinearLayout) {
        val d = View(this).apply { setBackgroundColor(cStroke) }
        parent.addView(d, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
    }

    private fun styledSwitch(checked: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
        isChecked = checked
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(Color.WHITE, Color.parseColor("#B9AFD0")))
        trackTintList = ColorStateList(states, intArrayOf(cAccent, Color.parseColor("#352C4A")))
        setOnCheckedChangeListener { _, c -> onChange(c) }
    }

    private fun toggleRow(
        parent: LinearLayout, title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(title, 16f, cText))
        if (sub != null) col.addView(tv(sub, 12f, cDim))
        val sw = styledSwitch(checked, onChange)
        row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(sw)
        row.setOnClickListener { sw.toggle() }
        parent.addView(row)
    }

    private fun styledButton(label: String, primary: Boolean, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(if (primary) Color.WHITE else cText)
        stateListAnimator = null
        minHeight = 0
        minimumHeight = 0
        setPadding(dp(18), dp(13), dp(18), dp(13))
        // Główny przycisk ma gradient róż -> pomarańcz, jak ślad światła hamulcowego.
        val bg: GradientDrawable = if (primary) {
            GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#FF3D81"), Color.parseColor("#FF6A3D"))
            ).apply { cornerRadius = dp(14).toFloat() }
        } else {
            rounded(cField, 14, cStroke, 1)
        }
        background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, null)
        setOnClickListener { onClick() }
    }

    private fun pill(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 13f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(cAccent)
        stateListAnimator = null
        minHeight = 0
        minimumHeight = 0
        minWidth = 0
        minimumWidth = 0
        setPadding(dp(14), dp(8), dp(14), dp(8))
        val bg = rounded(Color.parseColor("#26FF3D81"), 20)
        background = RippleDrawable(ColorStateList.valueOf(0x33FF3D81), bg, null)
        setOnClickListener { onClick() }
    }

    private fun fullWidth(parent: LinearLayout, b: View, topDp: Int = 8) {
        parent.addView(b, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(topDp) })
    }

    private fun permRow(
        parent: LinearLayout, ok: Boolean, title: String, hint: String?, action: (() -> Unit)?
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (ok) cOk else cWarn)
            }
        }
        row.addView(dot, LinearLayout.LayoutParams(dp(10), dp(10)).apply { marginEnd = dp(12) })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(title, 15f, cText))
        if (!ok && hint != null) col.addView(tv(hint, 12f, cDim))
        row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (!ok && action != null) {
            row.addView(pill("Przyznaj") { action() },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(10) })
        }
        parent.addView(row)
    }

    // ---------------------------------------------------------------- ekran

    private fun buildUi(): ScrollView {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(32))
        }
        val sv = ScrollView(this).apply {
            setBackgroundColor(cBg)
            clipToPadding = false
            isVerticalScrollBarEnabled = false
            // Edge-to-edge (targetSdk 35): odsuwamy treść od pasków systemowych.
            setOnApplyWindowInsetsListener { v, insets ->
                v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
                insets
            }
            addView(content)
        }

        // ---------- Nagłówek
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#FF5A1F"), Color.parseColor("#E0245E"), Color.parseColor("#6A2BFF"))
            ).apply { cornerRadius = dp(28).toFloat() }
            setPadding(dp(20), dp(20), dp(20), dp(8))
        }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(
            tv("DriftBeat", 30f, Color.WHITE, true).apply { letterSpacing = 0.02f },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        topRow.addView(tv("v${BuildConfig.VERSION_NAME}", 12f, Color.WHITE, true).apply {
            background = rounded(Color.parseColor("#33FFFFFF"), 20)
            setPadding(dp(12), dp(5), dp(12), dp(5))
        })
        header.addView(topRow)
        header.addView(tv("Spotify i Drift startują same, gdy tylko założysz słuchawki.", 13f,
            Color.parseColor("#FFE3EC")).apply { setPadding(0, dp(6), 0, dp(4)) })
        header.addView(SkidView(this), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(84)
        ))

        val stateTv = tv(if (p.enabled) "Włączona" else "Wyłączona", 13f, Color.parseColor("#FFE3EC"))
        val masterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }
        val masterCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        masterCol.addView(tv("Automatyka", 17f, Color.WHITE, true))
        masterCol.addView(stateTv)
        val masterSw = styledSwitch(p.enabled) {
            p.enabled = it
            stateTv.text = if (it) "Włączona" else "Wyłączona"
        }
        masterRow.addView(masterCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        masterRow.addView(masterSw)
        masterRow.setOnClickListener { masterSw.toggle() }
        val sep = View(this).apply { setBackgroundColor(Color.parseColor("#33FFFFFF")) }
        header.addView(sep, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
        header.addView(masterRow)
        content.addView(header)

        // ---------- Słuchawki
        section(content, "Słuchawki")
        val car = card(content)
        if (p.devAddr.isEmpty()) {
            car.addView(tv("Nie wybrano słuchawek", 18f, cWarn, true))
            car.addView(tv("Wybierz sparowane urządzenie Bluetooth swoich słuchawek.", 12f, cDim))
        } else {
            car.addView(tv(p.devName, 18f, cText, true))
            car.addView(tv(p.devAddr, 12f, cDim))
        }
        car.addView(tv(
            if (p.lastEvent.isEmpty()) "Ostatnie zdarzenie: jeszcze nic nie dotarło"
            else "Ostatnie zdarzenie: ${p.lastEvent}",
            11f, cDim
        ).apply { setPadding(0, dp(10), 0, 0) })
        fullWidth(car, styledButton(if (p.devAddr.isEmpty()) "Wybierz słuchawki z listy" else "Zmień słuchawki", true) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
            } else {
                pickDevice()
            }
        }, 12)
        space(car, 4)

        // ---------- Po połączeniu
        section(content, "Po połączeniu")
        val apps = card(content)
        toggleRow(apps, "Spotify", if (installed(Launcher.SPOTIFY)) "Zainstalowany" else "Nie znaleziono aplikacji", p.spotify) { p.spotify = it }
        divider(apps)
        toggleRow(apps, "Play w Spotify", "Wciska Play po uruchomieniu (eksperymentalne)", p.playSpotify) { p.playSpotify = it }
        divider(apps)
        val drift = Launcher.driftApp(this)
        val driftSub = when {
            drift == null -> "Nie znaleziono Drifta. Wybierz aplikację poniżej."
            p.driftPkg.isEmpty() -> "${drift.label} (wykryty automatycznie)"
            else -> drift.label
        }
        toggleRow(apps, "Drift", driftSub, p.drift) { p.drift = it }
        fullWidth(apps, styledButton("Wybierz inną aplikację zamiast Drifta", false) { pickApp() }, 4)
        space(apps, 6)
        divider(apps)
        toggleRow(apps, "Wybudź ekran na czas startu", "Gdy telefon leży w kieszeni; ekran sam zgaśnie", p.wakeScreen) { p.wakeScreen = it }

        section(content, "Po zdjęciu słuchawek")
        val after = card(content)
        toggleRow(after, "Zamknij Drift", "Zatrzymuje aplikację po rozłączeniu ze słuchawkami (wyłącza też jej widgety)", p.stopDrift) { p.stopDrift = it }

        // ---------- Uprawnienia
        section(content, "Uprawnienia")
        val perms = card(content)
        val btOk = checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        val overlayOk = Settings.canDrawOverlays(this)
        val battOk = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        val a11yOk = ForceStopService.isEnabled(this)

        permRow(perms, btOk, "Bluetooth", "Potrzebne do wykrycia połączenia ze słuchawkami") {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
        }
        divider(perms)
        permRow(perms, overlayOk, "Wyświetlanie nad innymi aplikacjami", "Wymagane do uruchamiania aplikacji z tła") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        divider(perms)
        permRow(perms, battOk, "Bez ograniczeń baterii", "Zalecane na Oppo / ColorOS") {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
        divider(perms)
        permRow(
            perms, a11yOk, "Ułatwienia dostępu",
            "Pewne zatrzymanie Drifta. Jeśli opcja jest wyszarzona: Ustawienia → Aplikacje → DriftBeat → ⋮ → Zezwól na ustawienia z ograniczeniami"
        ) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        // ---------- Test
        section(content, "Test")
        val test = card(content)
        fullWidth(test, styledButton("Uruchom teraz", true) { Launcher.run(this) }, 8)
        fullWidth(test, styledButton("Zatrzymaj Drift teraz", false) { Launcher.stopDrift(this) }, 8)
        space(test, 4)

        content.addView(tv("DriftBeat v${BuildConfig.VERSION_NAME}", 11f, cDim).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, 0)
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        return sv
    }

    @SuppressLint("MissingPermission")
    private fun pickDevice() {
        val adapter = getSystemService(BluetoothManager::class.java).adapter
        val list = adapter?.bondedDevices?.toList() ?: emptyList()
        if (list.isEmpty()) {
            Toast.makeText(this, "Brak sparowanych urządzeń", Toast.LENGTH_LONG).show()
            return
        }
        val names = list.map { "${it.name ?: "?"} (${it.address})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Wybierz słuchawki")
            .setItems(names) { _, which ->
                val d = list[which]
                p.devName = d.name ?: d.address
                p.devAddr = d.address
                refresh()
            }
            .show()
    }

    /** Lista aplikacji z ikoną w launcherze; Drift i podobne na górze. */
    private fun pickApp() {
        val all = Launcher.launchableApps(this)
        val list = all.filter { Launcher.isDriftLike(it) } + all.filterNot { Launcher.isDriftLike(it) }
        val names = (listOf("Automatycznie (Drift)") +
            list.map { (if (Launcher.isDriftLike(it)) "🏁 " else "") + it.label }).toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Wybierz aplikację")
            .setItems(names) { _, which ->
                p.driftPkg = if (which == 0) "" else list[which - 1].pkg
                refresh()
            }
            .show()
    }
}
