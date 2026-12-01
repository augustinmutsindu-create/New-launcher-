package com.augustart.hamiel

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Hamiel : un lanceur à motifs.
 * - Accueil : horloge, date, favoris en tuiles, bouton « Applis »
 * - Glisser vers le haut : tiroir d'applications avec recherche
 * - Appui long sur le fond : réglages (thème, police, fond animé, bordures, verrouillage)
 * - Appui long sur une tuile : favoris et informations
 */
class MainActivity : Activity() {

    data class App(val label: String, val pkg: String, val icon: Drawable)

    private lateinit var root: FrameLayout
    private lateinit var bg: PatternView
    private lateinit var homeCol: LinearLayout
    private lateinit var clockView: TextView
    private lateinit var dateView: TextView
    private lateinit var favGrid: GridLayout
    private lateinit var detector: GestureDetector

    private var drawer: View? = null
    private var drawerGrid: GridLayout? = null
    private var apps: List<App> = emptyList()
    private val handler = Handler(Looper.getMainLooper())
    private val clockTick = object : Runnable {
        override fun run() {
            refreshClock()
            handler.postDelayed(this, 15000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        bg = PatternView(this)
        homeCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(56), dp(20), dp(24))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(homeCol)
        }
        root = FrameLayout(this)
        root.addView(bg, FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(scroll, FrameLayout.LayoutParams(MATCH, MATCH))
        setContentView(root)

        detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 != null && e1.y - e2.y > dp(100) && abs(vy) > 800f) {
                    openDrawer()
                    return true
                }
                return false
            }

            override fun onLongPress(e: MotionEvent) {
                showSettings()
            }
        })
        scroll.setOnTouchListener { _, e ->
            detector.onTouchEvent(e)
            false
        }
    }

    override fun onResume() {
        super.onResume()
        apps = loadApps()
        applyStyle()
        bg.resume()
        handler.post(clockTick)
    }

    override fun onPause() {
        super.onPause()
        bg.stop()
        handler.removeCallbacks(clockTick)
    }

    override fun onBackPressed() {
        if (drawer != null) closeDrawer() else super.onBackPressed()
    }

    // ----- Données et styles -----

    private fun loadApps(): List<App> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { App(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun pal(): IntArray = Style.palette(Style.theme(this))

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun applyStyle() {
        bg.setStyle(Style.theme(this), Style.animated(this), Style.border(this))
        buildHome()
    }

    // ----- Accueil -----

    private fun buildHome() {
        val p = pal()
        val tf = Style.typeface(this)
        homeCol.removeAllViews()

        clockView = TextView(this).apply {
            textSize = 60f
            setTextColor(p[2])
            typeface = tf
        }
        dateView = TextView(this).apply {
            textSize = 16f
            setTextColor(p[1])
            typeface = tf
        }
        homeCol.addView(clockView)
        homeCol.addView(dateView)
        refreshClock()

        favGrid = GridLayout(this).apply {
            columnCount = 4
            setPadding(0, dp(28), 0, 0)
        }
        homeCol.addView(favGrid)

        val byPkg = apps.associateBy { it.pkg }
        for (pkg in Style.favorites(this)) {
            val app = byPkg[pkg] ?: continue
            favGrid.addView(tile(app.label, app.icon, { launch(app.pkg) }, { onFavLong(app) }))
        }
        val allIcon = GradientDrawable().apply {
            setColor(p[1])
            cornerRadius = dp(Style.cornerDp(Style.theme(this@MainActivity))).toFloat()
        }
        favGrid.addView(tile("Applis", allIcon, { openDrawer() }, null))
    }

    private fun refreshClock() {
        if (!::clockView.isInitialized) return
        val now = Date()
        clockView.text = SimpleDateFormat("HH:mm", Locale.FRANCE).format(now)
        dateView.text = SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(now)
            .replaceFirstChar { it.uppercase() }
    }

    private fun tile(label: String, icon: Drawable, onClick: () -> Unit, onLong: (() -> Unit)?): LinearLayout {
        val p = pal()
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(10), dp(6), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.argb(60, Color.red(p[1]), Color.green(p[1]), Color.blue(p[1])))
                cornerRadius = dp(Style.cornerDp(Style.theme(this@MainActivity))).toFloat()
            }
        }
        val img = ImageView(this).apply {
            setImageDrawable(icon)
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
        }
        val text = TextView(this).apply {
            this.text = label
            textSize = 11f
            setTextColor(p[2])
            typeface = Style.typeface(this@MainActivity)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        cell.addView(img)
        cell.addView(text)
        cell.setOnClickListener { onClick() }
        if (onLong != null) {
            cell.setOnLongClickListener {
                onLong()
                true
            }
        }
        cell.layoutParams = GridLayout.LayoutParams().apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
        return cell
    }

    private fun launch(pkg: String) {
        packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
    }

    // ----- Favoris -----

    private fun onFavLong(app: App) {
        if (Style.locked(this)) {
            Toast.makeText(this, "Tuiles verrouillées", Toast.LENGTH_SHORT).show()
            return
        }
        onAppLong(app)
    }

    private fun onAppLong(app: App) {
        val favs = Style.favorites(this)
        val items = arrayOf(
            if (app.pkg in favs) "Retirer des favoris" else "Ajouter aux favoris",
            "Infos de l'application"
        )
        AlertDialog.Builder(this).setTitle(app.label).setItems(items) { _, i ->
            if (i == 0) toggleFavorite(app) else openInfo(app.pkg)
        }.show()
    }

    private fun toggleFavorite(app: App) {
        val favs = Style.favorites(this)
        if (app.pkg in favs) {
            favs.remove(app.pkg)
        } else if (favs.size >= 12) {
            Toast.makeText(this, "Maximum 12 favoris", Toast.LENGTH_SHORT).show()
            return
        } else {
            favs.add(app.pkg)
        }
        Style.saveFavorites(this, favs)
        buildHome()
    }

    private fun openInfo(pkg: String) {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
    }

    // ----- Tiroir d'applications -----

    private fun openDrawer() {
        if (drawer != null) return
        val p = pal()
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(48), dp(16), dp(16))
            setBackgroundColor((p[0] and 0x00FFFFFF) or (0xF2 shl 24))
        }
        val search = EditText(this).apply {
            hint = "Rechercher une appli"
            setSingleLine(true)
            setTextColor(p[2])
            setHintTextColor(Color.argb(140, Color.red(p[2]), Color.green(p[2]), Color.blue(p[2])))
            typeface = Style.typeface(this@MainActivity)
        }
        val grid = GridLayout(this).apply { columnCount = 4 }
        drawerGrid = grid
        val scroll = ScrollView(this).apply { addView(grid) }
        panel.addView(search)
        panel.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderDrawer(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        drawer = panel
        root.addView(panel, FrameLayout.LayoutParams(MATCH, MATCH))
        renderDrawer("")
    }

    private fun renderDrawer(query: String) {
        val grid = drawerGrid ?: return
        grid.removeAllViews()
        val key = query.trim().lowercase(Locale.getDefault())
        for (app in apps.filter { it.label.lowercase(Locale.getDefault()).contains(key) }) {
            grid.addView(tile(app.label, app.icon, {
                launch(app.pkg)
                closeDrawer()
            }, { onAppLong(app) }))
        }
    }

    private fun closeDrawer() {
        drawer?.let { root.removeView(it) }
        drawer = null
        drawerGrid = null
    }

    // ----- Réglages -----

    private fun showSettings() {
        val c = this
        val fontLabel = Style.font(c).let { if (it < 0) "automatique" else Style.fontNames[it] }
        val items = arrayOf(
            "Thème : " + Style.themeNames[Style.theme(c)],
            "Police : $fontLabel",
            "Fond animé : " + yn(Style.animated(c)),
            "Bordures décoratives : " + yn(Style.border(c)),
            "Verrouiller les tuiles : " + yn(Style.locked(c))
        )
        AlertDialog.Builder(this).setTitle("Réglages").setItems(items) { _, i ->
            when (i) {
                0 -> pick("Thème", Style.themeNames, Style.theme(c)) { Style.setTheme(c, it) }
                1 -> pick("Police", arrayOf("Automatique") + Style.fontNames, Style.font(c) + 1) {
                    Style.setFont(c, it - 1)
                }
                2 -> {
                    Style.setAnimated(c, !Style.animated(c))
                    applyStyle()
                }
                3 -> {
                    Style.setBorder(c, !Style.border(c))
                    applyStyle()
                }
                4 -> {
                    Style.setLocked(c, !Style.locked(c))
                    applyStyle()
                }
            }
        }.show()
    }

    private fun pick(title: String, options: Array<String>, current: Int, onPick: (Int) -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(options, current) { d, which ->
            onPick(which)
            d.dismiss()
            applyStyle()
        }.show()
    }

    private fun yn(b: Boolean): String = if (b) "oui" else "non"

    companion object {
        private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    }
}
