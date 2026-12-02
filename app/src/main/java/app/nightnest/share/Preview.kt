package app.nightnest.share

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.nightnest.data.Store
import app.nightnest.domain.World
import app.nightnest.domain.tr
import app.nightnest.ui.kit.C
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Btn
import app.nightnest.ui.kit.Ghost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The postcard as it will be sent, shown first; sharing is a deliberate second tap. */
@Composable
fun PostcardPreview(w: World, store: Store) {
    val post = Ui.postcard
    AnimatedVisibility(post != null, enter = fadeIn(), exit = fadeOut()) {
        val p = post ?: return@AnimatedVisibility
        val ctx = LocalContext.current
        val today = store.today()
        BackHandler { Ui.postcard = null }
        val bmp by produceState<Bitmap?>(null, p, w) {
            value = withContext(Dispatchers.Default) { Card.draw(ctx, w, p, today) }
        }
        Box(
            Modifier.fillMaxSize().background(Color(0xE6080B18))
                .clickable(remember { MutableInteractionSource() }, null) { Ui.postcard = null },
        ) {
            Column(
                Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.weight(1f, fill = false).aspectRatio(1080f / 1350f)
                        .clip(RoundedCornerShape(16.dp)).background(C.night)
                        .border(1.dp, C.edge, RoundedCornerShape(16.dp))
                        .clickable(remember { MutableInteractionSource() }, null) {},
                ) {
                    bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Ghost(tr("Закрыть", "Close"), Modifier.weight(1f)) { Ui.postcard = null }
                    Btn(tr("Поделиться", "Share"), Modifier.weight(1f), enabled = bmp != null) {
                        bmp?.let { Card.share(ctx, it, Card.caption(w, p, today)) }
                    }
                }
            }
        }
    }
}
