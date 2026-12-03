package app.nightnest.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings as SysSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nightnest.BuildConfig
import app.nightnest.currentLanguage
import app.nightnest.data.HealthSleep
import app.nightnest.data.SleepGuess
import app.nightnest.data.Store
import app.nightnest.domain.Own
import app.nightnest.domain.Step
import app.nightnest.domain.World
import app.nightnest.domain.hm
import app.nightnest.domain.hours
import app.nightnest.domain.tr
import app.nightnest.setLanguage
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Btn
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Chip
import app.nightnest.ui.kit.AddChip
import app.nightnest.ui.kit.Critter
import app.nightnest.ui.kit.OwnChip
import app.nightnest.ui.kit.EggPic
import app.nightnest.ui.kit.Ghost
import app.nightnest.ui.kit.Icon
import app.nightnest.ui.kit.Ic
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Pose
import app.nightnest.ui.kit.Section
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TimeDialog
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.kit.Wrap
import app.nightnest.ui.kit.velvet
import app.nightnest.work.Remind

/** The StillCraft bot: deep links file a bug or an idea for this app, or follow its releases. */
object Community {
    private const val BOT = "https://t.me/ArcaneWhisperBot?start="
    const val SLUG = "nightnest"
    const val BUG = "${BOT}bug_$SLUG"
    const val IDEA = "${BOT}wish_$SLUG"
    const val FOLLOW = "${BOT}f_$SLUG"
    const val CHAT = "https://t.me/+Q4gFEDk8O842OGVi"
    const val SUPPORT = "https://bigdevwhale.github.io/stillcraft/support/"
}

@Composable
fun SettingsScreen(store: Store, w: World) {
    val ctx = LocalContext.current
    val s = w.settings
    var editing by remember { mutableStateOf<String?>(null) }
    fun open(url: String) = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(store.export().toByteArray()) } }
            .onSuccess { Ui.toast = tr("Копия гнезда сохранена", "A copy of the nest is saved") }
    }
    val notes = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val health = remember { HealthSleep(ctx) }
    val askHealth = rememberLauncherForActivityResult(HealthSleep.requestContract()) { got ->
        if (HealthSleep.READ in got) store.settings { it.copy(health = true) }
        else Ui.toast = tr("Health Connect не разрешил читать сон", "Health Connect didn't allow reading sleep")
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull().orEmpty()
        Ui.toast = if (store.import(text)) tr("Гнездо восстановлено", "The nest is restored") else tr("Это не копия гнезда", "That isn't a copy of the nest")
    }

    Box(Modifier.fillMaxSize().background(C.night)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 18.dp)) {
            TopBar(tr("Настройки", "Settings")) { Ui.back() }
            app.nightnest.ui.kit.Tip("settings", app.nightnest.domain.tr("Всё хранится только на телефоне. Меняете телефон – сохраните копию гнезда внизу.", "Everything stays on this phone. Changing phones? Save a copy of the nest below."))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Section(tr("Вечерний ритуал", "Evening ritual"))
                RitualRow(s) { Ui.go(app.nightnest.ui.Screen.Ritual) }

                Section(tr("Режим сна", "Your sleep"))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Ghost(tr("Отбой ", "Bed ") + hm(s.bedMin), Modifier.weight(1f)) { editing = "bed" }
                    Ghost(tr("Подъём ", "Up ") + hm(s.wakeMin), Modifier.weight(1f)) { editing = "wake" }
                }
                Text(tr("Сколько вам нужно сна", "How much sleep you need"), style = T.small, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                Wrap(gap = 6.dp) { for (m in listOf(390, 420, 450, 480, 510, 540)) Chip(hours(m), s.target == m) { store.settings { it.copy(target = m) } } }

                Section(tr("Жизнь сейчас", "Life right now"))
                Mode("normal", tr("Обычная", "Ordinary"), tr("Ровная ночь – когда ложитесь в своё время.", "A steady night is going to bed at your usual time."), s.mode) { store.settings { st -> st.copy(mode = it) } }
                Mode("shift", tr("Сменный график", "Shift work"), tr("Время отбоя не важно: ровной считается ночь нужной длины.", "Bedtime doesn't matter: a steady night is one of the right length."), s.mode) { store.settings { st -> st.copy(mode = it) } }
                Mode("baby", tr("Малыш дома", "A little one at home"), tr("Рваные ночи – ничья не вина: туман почти не поднимается, трудными считаются только совсем плохие ночи.", "Broken nights are nobody's fault: hardly any fog, only the worst nights count as hard."), s.mode) { store.settings { st -> st.copy(mode = it) } }

                Section(tr("Что мешает спать", "What gets in the way of sleep"))
                Text(tr("Утром можно отметить, что повлияло на ночь. Если чего-то нет в списке, добавьте – утром или здесь.", "In the morning you can note what touched the night. If something is missing, add it – there or here."),
                    style = T.tiny, modifier = Modifier.padding(bottom = 6.dp))
                Wrap(gap = 6.dp) {
                    for (k in s.ownFactors) OwnChip(Own.text(k), false, {}) { store.removeOwnFactor(k) }
                    AddChip(tr("добавить причину", "add a reason"), tr("Например, температура", "E.g. a fever")) { store.addOwnFactor(it) }
                }

                Section(tr("Подсказки", "Reminders"))
                Toggle(tr("Напомнить вечером", "Remind me in the evening"), tr("За полчаса до отбоя – один раз", "Half an hour before bed – once"), s.remind) {
                    store.settings { st -> st.copy(remind = it) }
                    Remind.schedule(ctx, store.now())
                    if (it && android.os.Build.VERSION.SDK_INT >= 33) notes.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
                Toggle(tr("Угадывать сон по экрану", "Guess sleep from the screen"),
                    tr("Утром время подставится само: самый долгий перерыв, когда экран был выключен. Нужен доступ к истории использования; ничего не покидает телефон.", "In the morning the times fill in by themselves: the longest stretch with the screen off. Needs usage access; nothing leaves the phone."),
                    s.auto) { on ->
                    store.settings { it.copy(auto = on) }
                    if (on && !SleepGuess.allowed(ctx)) runCatching { ctx.startActivity(Intent(SysSettings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
                Toggle(tr("Сон из Health Connect", "Sleep from Health Connect"),
                    tr("Утром время возьмётся из того, что записали часы, браслет или приложение сна: Samsung Health, Mi Fitness, Zepp Life, Fitbit, Sleep as Android. Читается только сон; ничего не покидает телефон.",
                        "In the morning the times come from what a watch, a band or a sleep app recorded: Samsung Health, Mi Fitness, Zepp Life, Fitbit, Sleep as Android. Only sleep is read; nothing leaves the phone."),
                    s.health) { on ->
                    if (!on) store.settings { it.copy(health = false) }
                    else when {
                        health.available -> askHealth.launch(setOf(HealthSleep.READ))
                        health.installable -> {
                            Ui.toast = tr("Сначала установите или обновите Health Connect", "Install or update Health Connect first")
                            runCatching { ctx.startActivity(health.storeIntent()) }
                        }
                        else -> Ui.toast = tr("На этом телефоне нет Health Connect", "There's no Health Connect on this phone")
                    }
                }

                Section(tr("Язык", "Language"))
                Wrap(gap = 6.dp) {
                    val cur = currentLanguage()
                    Chip(tr("Как в телефоне", "As the phone"), cur.isEmpty()) { setLanguage("") }
                    Chip("Русский", cur == "ru") { setLanguage("ru") }
                    Chip("English", cur == "en") { setLanguage("en") }
                }

                Section(tr("Копия гнезда", "A copy of the nest"))
                Line(Ic.EXPORT, tr("Сохранить в файл", "Save to a file"), tr("Все ночи, сны и жильцы", "All nights, dreams and residents")) { exporter.launch("nightnest.json") }
                Line(Ic.IMPORT, tr("Восстановить из файла", "Restore from a file"), tr("Заменит нынешнее гнездо", "Replaces the current nest")) { importer.launch(arrayOf("application/json", "*/*")) }

                Section("StillCraft")
                Line(Ic.BUG, tr("Сообщить об ошибке", "Report a bug")) { open(Community.BUG) }
                Line(Ic.IDEA, tr("Предложить идею", "Suggest an idea")) { open(Community.IDEA) }
                Line(Ic.BELL, tr("Следить за обновлениями", "Follow updates")) { open(Community.FOLLOW) }
                Line(Ic.CHAT, tr("Чат StillCraft в Telegram", "StillCraft chat on Telegram")) { open(Community.CHAT) }
                Line(Ic.HEART, tr("Поддержать «Ночное гнездо»", "Support Nightnest")) { open(Community.SUPPORT) }
                Text(tr("Ночное гнездо ", "Nightnest ") + BuildConfig.VERSION_NAME + tr(" · всё хранится только на телефоне", " · everything stays on your phone"),
                    style = T.tiny, modifier = Modifier.padding(vertical = 18.dp).fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
        editing?.let { which ->
            TimeDialog(if (which == "bed") tr("Обычное время отбоя", "Usual bedtime") else tr("Обычное время подъёма", "Usual wake time"), if (which == "bed") s.bedMin else s.wakeMin, { editing = null }) { m ->
                store.settings { if (which == "bed") it.copy(bedMin = m) else it.copy(wakeMin = m) }
                Remind.schedule(ctx, store.now())
                editing = null
            }
        }
    }
}

/** The ritual at a glance: the pictures of its steps and how many; opens the ritual page. */
@Composable
private fun RitualRow(s: app.nightnest.domain.Settings, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x44101528)).border(1.dp, C.edge, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (k in s.ritual.take(6)) app.nightnest.ui.kit.StepIcon(k, s.ownIcons, 30.dp)
                if (s.ritual.size > 6) Text("+${s.ritual.size - 6}", style = T.small, modifier = Modifier.align(Alignment.CenterVertically))
            }
            Text(
                if (s.ritual.isEmpty()) tr("Шаги не выбраны – выберите или добавьте новые", "No steps chosen – pick some or add new ones")
                else tr("Шагов: ${s.ritual.size} · настроить ритуал", "${s.ritual.size} steps · set up the ritual"),
                style = T.tiny, modifier = Modifier.padding(top = 6.dp),
            )
        }
        Icon(Ic.RIGHT, C.cream2, 18.dp)
    }
}

@Composable
private fun Mode(key: String, title: String, text: String, cur: String, onPick: (String) -> Unit) {
    val on = key == cur
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(if (on) C.moonDeep.copy(alpha = 0.35f) else C.night2)
        .clickable { onPick(key) }.padding(12.dp)) {
        Text(title + if (on) " ✓" else "", style = T.uiM)
        Text(text, style = T.tiny)
    }
}

@Composable
private fun Toggle(title: String, text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, style = T.uiM); Text(text, style = T.tiny) }
        Spacer(Modifier.width(10.dp))
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = C.moonlight, checkedThumbColor = C.night, uncheckedTrackColor = C.night2, uncheckedThumbColor = C.faint))
    }
}

@Composable
private fun Line(ic: Ic, title: String, sub: String = "", onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(ic, C.cream, 24.dp)
        Spacer(Modifier.width(14.dp))
        Column { Text(title, style = T.ui); if (sub.isNotEmpty()) Text(sub, style = T.tiny) }
    }
}

// ——— the first start ———

@Composable
fun WelcomeScreen(store: Store) {
    var page by remember { mutableIntStateOf(0) }
    var bed by remember { mutableIntStateOf(23 * 60) }
    var wake by remember { mutableIntStateOf(7 * 60) }
    var target by remember { mutableIntStateOf(480) }
    var egg by remember { mutableStateOf("down") }
    var editing by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        Pic("nest_${app.nightnest.domain.Season.of(store.today()).key}", Modifier.fillMaxSize(), scale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(C.night.copy(alpha = 0.2f), C.night.copy(alpha = 0.55f), C.night))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
            Spacer(Modifier.weight(1f))
            Column(Modifier.fillMaxWidth().velvet(22.dp).padding(18.dp)) {
                when (page) {
                    0 -> {
                        Text(tr("Ночное гнездо", "Nightnest"), style = T.big)
                        Spacer(Modifier.height(8.dp))
                        Text(tr("Каждый вечер вы кладёте в гнездо яйцо. Утром рассказываете, как спалось, – и из яйца кто-то вылупляется.", "Every evening you lay an egg in the nest. In the morning you tell it how you slept – and someone hatches."), style = T.body)
                        Spacer(Modifier.height(6.dp))
                        Text(tr("Кто именно – зависит от ночи. Легли вовремя, выспались, провели вечерний ритуал, записали сон – у каждого из этого свои жильцы. Трудная ночь тоже приносит своего, тёплого и вязаного.", "Who it is depends on the night. To bed on time, enough sleep, the evening ritual, a dream written down – each has its own creatures. A hard night brings one too, warm and knitted."), style = T.small.copy(color = C.cream))
                        Spacer(Modifier.height(6.dp))
                        Text(tr("Здесь никто не голодает и не уходит. Гнездо растёт годами.", "Nobody here goes hungry or leaves. The nest grows for years."), style = T.italic)
                    }
                    1 -> {
                        Text(tr("Ваш обычный сон", "Your usual sleep"), style = T.title)
                        Text(tr("Ровной считается ночь, когда вы ложитесь в своё время, ±30 минут. Это можно поменять в любой момент.", "A steady night is going to bed at your usual time, ±30 minutes. You can change it any time."), style = T.small)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Ghost(tr("Отбой ", "Bed ") + hm(bed), Modifier.weight(1f)) { editing = "bed" }
                            Ghost(tr("Подъём ", "Up ") + hm(wake), Modifier.weight(1f)) { editing = "wake" }
                        }
                        Text(tr("Сколько вам нужно сна", "How much sleep you need"), style = T.small, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                        Wrap(gap = 6.dp) { for (m in listOf(420, 450, 480, 510, 540)) Chip(hours(m), target == m) { target = m } }
                    }
                    else -> {
                        Text(tr("Первое яйцо", "The first egg"), style = T.title)
                        Text(tr("С какого начнём? Дальше яйца будут появляться сами.", "Which one first? After this, eggs come by themselves."), style = T.small)
                        Spacer(Modifier.height(12.dp))
                        // who is inside each egg, drawn in full: the first choice should be easy to love
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max)) {
                            for ((k, sp, name, about) in listOf(
                                listOf("down", "featherbed", tr("Пуховичок", "Puffkin"), tr("любит выспаться", "loves a full night")),
                                listOf("glim", "wick", tr("Огонёк", "Glimmer"), tr("за вечерний ритуал", "for an evening ritual")),
                                listOf("night", "stargazer", tr("Полуночник", "Midnighter"), tr("для поздних сов", "for night owls")),
                            )) {
                                val on = egg == k
                                Column(
                                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                                        .background(if (on) C.moonlight.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color(0x22101528))
                                        .border(1.dp, if (on) C.moonlight else C.edge, RoundedCornerShape(16.dp))
                                        .clickable { egg = k }.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Critter(sp, Pose.GROWN, 84.dp, breathe = on)
                                    EggPic(k, 40.dp)
                                    Text(name, style = T.uiM.copy(color = C.cream), modifier = Modifier.padding(top = 4.dp))
                                    Text(about, style = T.tiny, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Btn(if (page < 2) tr("Дальше", "Next") else tr("Положить в гнездо", "Into the nest"), Modifier.fillMaxWidth()) {
                if (page < 2) page++ else {
                    store.settings { it.copy(bedMin = bed, wakeMin = wake, target = target, onboarded = true) }
                    store.firstEgg(egg)
                    Ui.stack = listOf(Screen.Nest)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center) {
                repeat(3) { i -> Box(Modifier.padding(4.dp).size(7.dp).clip(RoundedCornerShape(4.dp)).background(if (i == page) C.silver else C.edge)) }
            }
        }
        editing?.let { which ->
            TimeDialog(if (which == "bed") tr("Обычное время отбоя", "Usual bedtime") else tr("Обычное время подъёма", "Usual wake time"), if (which == "bed") bed else wake, { editing = null }) { m ->
                if (which == "bed") bed = m else wake = m
                editing = null
            }
        }
    }
}
