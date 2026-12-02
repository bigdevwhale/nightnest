package app.nightnest.ui.kit

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.nightnest.domain.tr

/** How the nest works, in plain words, behind the «?» on the nest. */
object Help {
    var open by mutableStateOf(false)

    /** Only the core; everything else is told where it's needed, by tips on its own screen. */
    val parts get() = listOf(
        Triple(Ic.EGG, tr("Яйцо каждую ночь", "An egg every night"),
            tr("Вечером кладёте яйцо, утром рассказываете, как спалось, – и кто-то вылупляется.",
                "Lay an egg in the evening, say how you slept in the morning – and someone hatches.")),
        Triple(Ic.MOON, tr("Кто вылупится", "Who hatches"),
            tr("Зависит от ночи: легли вовремя, выспались, провели ритуал, записали сон, легли поздно, но спокойно, или ночь была трудной. У каждой ночи своя семья.",
                "It depends on the night: on time, enough sleep, the ritual, a dream written, late but calm, or a hard night. Each kind of night has its own family.")),
        Triple(Ic.HOME, tr("Без спешки", "No hurry"),
            tr("Никто не голодает и не уходит. Странствия, род и созвездия откроются со временем – с подсказкой там, где понадобятся.",
                "Nobody goes hungry or leaves. Journeys, kin and constellations open in time – with a tip right where you need them.")),
    )
}

@Composable
fun BoxScope.HelpSheet() {
    Sheet(Help.open, { Help.open = false }, scroll = true) {
        Text(tr("Как устроено гнездо", "How the nest works"), style = T.title)
        Spacer(Modifier.height(8.dp))
        for ((ic, title, text) in Help.parts) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                Icon(ic, C.cream, 24.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = T.h3)
                    Text(text, style = T.small.copy(color = C.cream))
                }
            }
        }
    }
}
