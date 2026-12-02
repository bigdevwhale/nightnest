package app.nightnest.ui.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.nightnest.domain.tr

/** Picks a time of day (minutes). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(title: String, minutes: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val state = rememberTimePickerState(minutes / 60 % 24, minutes % 60, is24Hour = true)
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.velvet(22.dp).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = T.h3)
            Spacer(Modifier.height(12.dp))
            TimePicker(
                state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = C.night, selectorColor = C.moonlight, containerColor = C.night2,
                    timeSelectorSelectedContainerColor = C.moonDeep, timeSelectorUnselectedContainerColor = C.night,
                    timeSelectorSelectedContentColor = C.cream, timeSelectorUnselectedContentColor = C.cream2,
                    clockDialSelectedContentColor = C.night, clockDialUnselectedContentColor = C.cream,
                ),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Ghost(tr("Отмена", "Cancel"), Modifier.weight(1f), onClick = onDismiss)
                Btn(tr("Готово", "Done"), Modifier.weight(1f)) { onPick(state.hour * 60 + state.minute) }
            }
        }
    }
}
