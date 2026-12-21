package pl.barti.driftbeat

import android.content.Context

/**
 * Wszystkie ustawienia w jednym SharedPreferences. Aplikacja nie ma żadnej bazy ani sieci,
 * a odbiornik Bluetooth musi odczytać ustawienia błyskawicznie, więc to wystarcza.
 */
class Prefs(ctx: Context) {
    val sp = ctx.applicationContext.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    private fun str(key: String) = sp.getString(key, "") ?: ""
    private fun bool(key: String, def: Boolean) = sp.getBoolean(key, def)

    var enabled: Boolean
        get() = bool("enabled", true)
        set(v) { sp.edit().putBoolean("enabled", v).apply() }

    var devName: String
        get() = str("devName")
        set(v) { sp.edit().putString("devName", v).apply() }

    var devAddr: String
        get() = str("devAddr")
        set(v) { sp.edit().putString("devAddr", v).apply() }

    var spotify: Boolean
        get() = bool("spotify", true)
        set(v) { sp.edit().putBoolean("spotify", v).apply() }

    var playSpotify: Boolean
        get() = bool("playSpotify", true)
        set(v) { sp.edit().putBoolean("playSpotify", v).apply() }

    var drift: Boolean
        get() = bool("drift", true)
        set(v) { sp.edit().putBoolean("drift", v).apply() }

    /** Pusty = Drift (com.skin.widgets), a gdy go brak aplikacja z "drift" w nazwie. */
    var driftPkg: String
        get() = str("driftPkg")
        set(v) { sp.edit().putString("driftPkg", v).apply() }

    // Domyślnie wyłączone: Drift ma widgety i wyłącznik czasowy, które po "Wymuś zatrzymanie" przestałyby działać.
    var stopDrift: Boolean
        get() = bool("stopDrift", false)
        set(v) { sp.edit().putBoolean("stopDrift", v).apply() }

    var wakeScreen: Boolean
        get() = bool("wakeScreen", true)
        set(v) { sp.edit().putBoolean("wakeScreen", v).apply() }

    var lastConnect: Long
        get() = sp.getLong("lastConnect", 0L)
        set(v) { sp.edit().putLong("lastConnect", v).apply() }

    var lastEvent: String
        get() = str("lastEvent")
        set(v) { sp.edit().putString("lastEvent", v).apply() }

    var lastRun: Long
        get() = sp.getLong("lastRun", 0L)
        set(v) { sp.edit().putLong("lastRun", v).apply() }
}
