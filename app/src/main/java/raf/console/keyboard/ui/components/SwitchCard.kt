package raf.console.keyboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun SwitchCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraLarge

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.surfaceVariant)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )

        // Чёрно-белая палитра свитча
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,         // белый кружок
                checkedTrackColor = cs.primary,           // чёрная дорожка
                uncheckedThumbColor = cs.onSurface,       // белый/светлый кружок
                uncheckedTrackColor = cs.outlineVariant,  // светло-серый трек
                checkedBorderColor = cs.primaryContainer,
                uncheckedBorderColor = cs.outline
            )
        )
    }
}
