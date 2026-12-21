package pl.barti.driftbeat

import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager

object Launcher {
    const val SPOTIFY = "com.spotify.music"
    // Własna aplikacja użytkownika "Drift" (repo bartidsigma/drift): nakładka na Spotify.
    const val DRIFT = "com.skin.widgets"
    const val TOTAL_MS = 6500L
    const val STOP_MS = 12000L

    class AppInfo(val pkg: String, val label: String)

    // ------------------------------------------------------------ wykrywanie Drifta

    /** Aplikacje z ikoną w launcherze (widoczność zapewnia <queries> w manifeście). */
    fun launchableApps(ctx: Context): List<AppInfo> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.pkg != ctx.packageName }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    fun isDriftLike(a: AppInfo) =
        a.pkg == DRIFT || a.label.contains("drift", ignoreCase = true) || a.pkg.contains("drift", ignoreCase = true)

    /** Wybrana ręcznie aplikacja, potem znany pakiet Drifta, a na końcu pierwsza z "drift" w nazwie. */
    fun driftApp(ctx: Context): AppInfo? {
        val apps = launchableApps(ctx)
        val chosen = Prefs(ctx).driftPkg
        if (chosen.isNotEmpty()) apps.firstOrNull { it.pkg == chosen }?.let { return it }
        return apps.firstOrNull { it.pkg == DRIFT } ?: apps.firstOrNull { isDriftLike(it) }
    }

    // ------------------------------------------------------------ okienko 1x1

    // Android 10+ blokuje startowanie aktywności z tła. Wyjątek: aplikacja
    // z uprawnieniem "wyświetlanie nad innymi" i widocznym oknem. Dajemy więc
    // na kilka sekund niewidoczne okienko 1x1 px.
    private fun addOverlay(app: Context): View? {
        if (!Settings.canDrawOverlays(app)) return null
        return try {
            val wm = app.getSystemService(WindowManager::class.java)
            val v = View(app)
            val lp = WindowManager.LayoutParams(
                1, 1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.TOP or Gravity.START
            wm.addView(v, lp)
            v
        } catch (_: Exception) {
            null
        }
    }

    private fun removeOverlay(app: Context, v: View?) {
        if (v == null) return
        try {
            app.getSystemService(WindowManager::class.java).removeView(v)
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------ start po połączeniu

    fun run(context: Context) {
        val app = context.applicationContext
        val p = Prefs(app)
        val h = Handler(Looper.getMainLooper())
        val overlay = addOverlay(app)
        val drift = if (p.drift) driftApp(app) else null

        // Najpierw Spotify (muzyka gra w tle), potem Drift na pierwszym planie.
        // Przerwy dają każdej aplikacji czas, żeby wstała.
        if (p.spotify) h.post { open(app, SPOTIFY) }
        if (drift != null) h.postDelayed({ open(app, drift.pkg) }, 1500)
        if (p.spotify && p.playSpotify) h.postDelayed({ pressPlay(app) }, 3000)

        h.postDelayed({ removeOverlay(app, overlay) }, TOTAL_MS - 500)
    }

    // ------------------------------------------------------------ zamknięcie Drifta

    /**
     * Zatrzymanie Drifta, dwustopniowo:
     * 1) prośba do systemu o ubicie procesów w tle (działa, gdy nie ma usługi pierwszoplanowej),
     * 2) kliknięcie "Wymuś zatrzymanie" w Ustawieniach przez ForceStopService.
     *
     * Ekran Ustawień da się obsłużyć tylko przy włączonym i odblokowanym ekranie. Jeśli telefon
     * jest zgaszony lub zablokowany (zwykle tuż po zdjęciu słuchawek), zadanie czeka do odblokowania.
     */
    fun stopDrift(ctx: Context) {
        val app = ctx.applicationContext
        val target = driftApp(app) ?: return
        try {
            app.getSystemService(ActivityManager::class.java).killBackgroundProcesses(target.pkg)
        } catch (_: Exception) {
        }
        if (!ForceStopService.isEnabled(app)) return

        ForceStopService.request(target.pkg, target.label)
        val pm = app.getSystemService(PowerManager::class.java)
        val km = app.getSystemService(KeyguardManager::class.java)
        if (pm.isInteractive && !km.isKeyguardLocked) {
            openAppSettings(app, target.pkg)
        } else {
            ForceStopService.armUnlock()
        }
    }

    /** Otwiera ekran informacji o aplikacji (z niewidocznym okienkiem, by ominąć blokadę startu z tła). */
    fun openAppSettings(app: Context, pkg: String) {
        val overlay = addOverlay(app)
        try {
            app.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
        Handler(Looper.getMainLooper()).postDelayed({ removeOverlay(app, overlay) }, STOP_MS - 500)
    }

    // ------------------------------------------------------------ pomocnicze

    private fun open(ctx: Context, pkg: String) {
        try {
            val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        } catch (_: Exception) {
        }
    }

    private fun pressPlay(ctx: Context) {
        try {
            val am = ctx.getSystemService(AudioManager::class.java)
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY))
        } catch (_: Exception) {
        }
    }
}
