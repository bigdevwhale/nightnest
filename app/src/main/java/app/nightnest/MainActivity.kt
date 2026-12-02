package app.nightnest

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import app.nightnest.data.Demo
import app.nightnest.share.Card
import app.nightnest.domain.Engine
import app.nightnest.domain.Lang
import app.nightnest.domain.Morning
import app.nightnest.domain.tr
import app.nightnest.ui.Root
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Help
import app.nightnest.ui.kit.NestTheme
import app.nightnest.ui.kit.Still
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.DEMO && BuildConfig.DEMO_LANG.isNotEmpty() && AppCompatDelegate.getApplicationLocales().toLanguageTags() != BuildConfig.DEMO_LANG) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(BuildConfig.DEMO_LANG)); return
        }
        Lang.ru = resources.configuration.locales[0].language == "ru"
        Still.on = BuildConfig.SHOTS
        if (BuildConfig.DEMO && store.now().nights.isEmpty()) lifecycleScope.launch {
            val w = withContext(Dispatchers.Default) { Demo.world(store.today()) }
            store.replace(w)
        }
        val t = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(t), navigationBarStyle = SystemBarStyle.dark(t))
        setContent { NestTheme { Root(store) } }
        if (BuildConfig.DEMO) lifecycleScope.launch { openDemo(intent.getStringExtra("open")) } else fromNote(intent)
        if (android.os.Build.VERSION.SDK_INT >= 33 && store.now().settings.remind && store.now().settings.onboarded &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    /** The evening note opens the evening, unless one is already going. */
    private fun fromNote(intent: android.content.Intent?) {
        if (intent?.getStringExtra("open") != "evening") return
        intent.removeExtra("open")
        if (Ui.stack.lastOrNull() != Screen.Evening && store.now().settings.onboarded) Ui.go(Screen.Evening)
    }

    override fun onResume() {
        super.onResume()
        store.tick()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (BuildConfig.DEMO) lifecycleScope.launch { openDemo(intent.getStringExtra("open")) } else fromNote(intent)
    }

    /** Demo builds only, for screenshots: `--es open nest|evening|night|morning|book[:family]|isles|map|sky|chronicle|settings|creature|help`. */
    private suspend fun openDemo(what: String?) {
        if (what == null) return
        kotlinx.coroutines.delay(2500)
        val w = store.now()
        val arg = what.substringAfter(':', "")
        Ui.reset()
        Help.open = false
        when (what.substringBefore(':')) {
            "evening" -> Ui.go(Screen.Evening)
            "night" -> { store.goToBed(); Ui.go(Screen.Night) }
            "morning" -> Ui.go(Screen.Morning)
            "book" -> { Ui.bookPage = arg.ifEmpty { "lune" }; Ui.go(Screen.Book) }
            "isles" -> Ui.go(Screen.Isles)
            "map" -> Ui.go(Screen.Map)
            "sky" -> Ui.go(Screen.Sky)
            "chronicle" -> Ui.go(Screen.Chronicle)
            "stats" -> { Ui.skyTab = 1; Ui.go(Screen.Sky) }
            "card" -> w.creatures.filter { it.free && it.stage == 2 }.maxByOrNull { it.gen }?.let { c ->
                val bmp = Card.creature(this, w, c, store.today())
                java.io.File(getExternalFilesDir(null), "card.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
            "settings" -> Ui.go(Screen.Settings)
            "creature" -> Ui.creature = w.creatures.filter { it.free && it.stage == 2 }.maxByOrNull { it.gen }?.id
            "postcard" -> Ui.postcard = w.creatures.filter { it.free && it.stage == 2 }.maxByOrNull { it.gen }?.id?.let { Card.Post.Of(it) }
            "statscard" -> { Ui.skyTab = 1; Ui.stack = listOf(Screen.Nest, Screen.Sky); Ui.postcard = Card.Post.Nights(30) }
            "nap" -> Ui.napOpen = true
            // a fresh morning with a lucid dream, straight to the hatching
            "hatch" -> {
                val day = store.today()
                if (w.night(day) == null) {
                    store.layEgg(0)
                    val bed = Engine.at(day - 1, 23 * 60 + 10)
                    Ui.report = store.morning(Morning(bed, bed + (8 * 60 + 5) * 60_000L, 5, 4,
                        tr("Полёт над морем – и вдруг стало ясно, что это сон.", "I was flying over the sea and suddenly knew it was a dream."),
                        listOf("SEA", "FLIGHT"), lucid = true), day)
                    Ui.go(Screen.Hatch)
                }
            }
            "finds" -> { Ui.bookPage = "finds"; Ui.stack = listOf(Screen.Nest, Screen.Book) }
            "help" -> Help.open = true
            "welcome" -> Ui.stack = listOf(Screen.Welcome)
        }
    }
}

/** Switches the app language: "" follows the phone, "ru" or "en" pins it. */
fun setLanguage(tag: String) = AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
fun currentLanguage(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
