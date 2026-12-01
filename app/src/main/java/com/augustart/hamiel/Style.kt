package com.augustart.hamiel

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface

/** Réglages et styles du lanceur Hamiel. */
object Style {
    val themeNames = arrayOf("Géométrique", "Naturel", "Religieux")
    val fontNames = arrayOf("Nette", "Arrondie", "Classique", "Fine")
    private const val PREFS = "hamiel"

    private fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun theme(c: Context): Int = prefs(c).getInt("theme", 0)
    fun setTheme(c: Context, v: Int) = prefs(c).edit().putInt("theme", v).apply()

    fun animated(c: Context): Boolean = prefs(c).getBoolean("animated", true)
    fun setAnimated(c: Context, v: Boolean) = prefs(c).edit().putBoolean("animated", v).apply()

    fun border(c: Context): Boolean = prefs(c).getBoolean("border", true)
    fun setBorder(c: Context, v: Boolean) = prefs(c).edit().putBoolean("border", v).apply()

    fun locked(c: Context): Boolean = prefs(c).getBoolean("locked", false)
    fun setLocked(c: Context, v: Boolean) = prefs(c).edit().putBoolean("locked", v).apply()

    /** -1 = police du thème, sinon index dans fontNames. */
    fun font(c: Context): Int = prefs(c).getInt("font", -1)
    fun setFont(c: Context, v: Int) = prefs(c).edit().putInt("font", v).apply()

    fun favorites(c: Context): MutableList<String> {
        val s = prefs(c).getString("favs", "") ?: ""
        return s.split(",").filter { it.isNotBlank() }.toMutableList()
    }

    fun saveFavorites(c: Context, list: List<String>) {
        prefs(c).edit().putString("favs", list.joinToString(",")).apply()
    }

    /** Couleurs : [fond, accent, texte]. */
    fun palette(theme: Int): IntArray = when (theme) {
        1 -> intArrayOf(Color.parseColor("#0F2A1D"), Color.parseColor("#3FA66B"), Color.parseColor("#E8F5E9"))
        2 -> intArrayOf(Color.parseColor("#1B1530"), Color.parseColor("#D4AF37"), Color.parseColor("#FFF8E1"))
        else -> intArrayOf(Color.parseColor("#101827"), Color.parseColor("#38BDF8"), Color.parseColor("#F1F5F9"))
    }

    fun typeface(c: Context): Typeface {
        val f = font(c)
        val idx = if (f >= 0) f else when (theme(c)) {
            1 -> 1
            2 -> 2
            else -> 0
        }
        return when (idx) {
            1 -> Typeface.create("casual", Typeface.NORMAL)
            2 -> Typeface.create("serif", Typeface.NORMAL)
            3 -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            else -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
    }

    /** Arrondi des tuiles selon le thème, en dp. */
    fun cornerDp(theme: Int): Int = when (theme) {
        0 -> 0
        1 -> 28
        else -> 14
    }
}
