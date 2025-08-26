package raf.console.keyboard.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import raf.console.keyboard.data.loadImeList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImePickerSheet(
    onDismiss: () -> Unit,
    onNeedEnableRafBoard: () -> Unit,
    onShowSystemPicker: () -> Unit
) {
    val context = LocalContext.current
    val packageName = context.packageName
    var imeList by remember { mutableStateOf(loadImeList(context)) }

    // обновляем список при возврате на экран
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                imeList = loadImeList(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            "Выберите способ ввода",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),


        )
        Spacer(Modifier.height(8.dp))

        /*imeList.forEach { ime ->
            val isRaf = ime.packageName == packageName
            ListItem(
                headlineContent = { Text(ime.label) },
                supportingContent = {
                    Text(if (isRaf) "RafBoard" else ime.packageName)
                },
                trailingContent = {
                    RadioButton(
                        selected = ime.isDefault,
                        onClick = null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        when {
                            isRaf && !ime.enabled -> onNeedEnableRafBoard()
                            else -> onShowSystemPicker()
                        }
                    }
                    .padding(horizontal = 8.dp)
            )
        }*/

        //Spacer(Modifier.height(8.dp))
        Divider()
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedButton(onClick = onNeedEnableRafBoard) {
                Text("Управление клавиатурами")
            }
            Button(onClick = { onShowSystemPicker() }) {
                Text("Выбрать RafBoard")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
