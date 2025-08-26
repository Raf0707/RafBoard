package raf.console.keyboard.ime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** UI-состояние Shift */
enum class ShiftState { Off, OneShot, Caps }

/** Компактная «плоская» клавиатура */
@Composable
fun KeyboardRootSlim(
    title: String,                         // "Русский • RafBoard"
    rows: List<List<String>>,              // 3 буквенных ряда (с учётом верхнего регистра)
    isRtl: Boolean,

    // верхние панели
    showTopToolbar: Boolean,
    showTopActions: Boolean,
    showNumberRow: Boolean,

    // Ввод
    onCommit: (String) -> Unit,
    onDelete: () -> Unit,
    onDeleteLong: () -> Unit,
    onSpace: () -> Unit,
    spaceLabel: String,
    onEnter: () -> Unit,

    // Shift
    shiftState: ShiftState,
    onShiftClick: () -> Unit,

    // Языки
    onLangClick: () -> Unit,
    onLangLongClick: () -> Unit,

    // Прочее
    onMicClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onEmojiClick: () -> Unit,

    // Кастомизация: скрывать Shift для языков без заглавных
    hasShift: Boolean = true,

    // Доп. символы ряда пробела (по макету)
    onDot: () -> Unit = { onCommit(".") },
    onSlash: () -> Unit = { onCommit("/") },
    onSymbols: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    Surface(color = cs.surface, contentColor = cs.onSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            // заголовок
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                textAlign = TextAlign.Start
            )

            // верхние панели (упрощённо)
            if (showTopToolbar) {
                AccessoryBar(
                    items = listOf(
                        Icons.Rounded.ContentCut to "Cut",
                        Icons.Rounded.ContentCopy to "Copy",
                        Icons.Rounded.ContentPaste to "Paste",
                        Icons.Rounded.FormatBold to "Bold",
                        Icons.Rounded.ChevronLeft to "<",
                        Icons.Rounded.ChevronRight to ">"
                    )
                )
                Spacer(Modifier.height(4.dp))
            }
            if (showTopActions) {
                AccessoryBar(
                    items = listOf(
                        Icons.Rounded.Translate to "Translate",
                        Icons.Rounded.Search to "Search",
                        Icons.Rounded.Settings to "Settings",
                        Icons.Rounded.TagFaces to "Emoji"
                    ),
                    onItemClick = { label ->
                        when (label) {
                            "Settings"  -> onSettingsClick()
                            "Emoji"     -> onEmojiClick()
                            else        -> Unit
                        }
                    }
                )
                Spacer(Modifier.height(2.dp))
            }

            // числовой ряд
            if (showNumberRow) {
                KeyRowFlat("1234567890".map { it.toString() }, isRtl) { onCommit(it) }
                Spacer(Modifier.height(2.dp))
            }

            // буквенные ряды: в ПОСЛЕДНЕМ ряду — Shift (опционально) слева и Backspace справа
            rows.forEachIndexed { index, row ->
                if (index == rows.lastIndex) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Shift (если нужен для языка)
                        if (hasShift) {
                            val shiftSelected = shiftState != ShiftState.Off
                            val shiftIcon =
                                if (shiftState == ShiftState.Caps) Icons.Rounded.KeyboardCapslock
                                else Icons.Rounded.ArrowUpward

                            OutlinedAction(
                                icon = shiftIcon,
                                weight = 1.2f,
                                onClick = onShiftClick,
                                selected = shiftSelected
                            )
                        }

                        // буквы
                        val letters = if (isRtl) row.asReversed() else row
                        letters.forEach { label ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { onCommit(label) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Backspace
                        OutlinedAction(
                            icon = Icons.Rounded.Backspace,
                            weight = 1.2f,
                            onClick = onDelete,
                            onLongClick = onDeleteLong
                        )
                    }
                } else {
                    KeyRowFlat(row, isRtl) { onCommit(it) }
                    Spacer(Modifier.height(2.dp))
                }
            }

            Spacer(Modifier.height(2.dp))

            // Ряд пробела по макету: [#1?] [🌐] [ . ] [ ПРОБЕЛ ] [ / ] [ 🎙 ] [ ⏎ ]
            SpaceRowLine(
                spaceLabel = spaceLabel,
                onSymbols = onSymbols,
                onLangClick = onLangClick,
                onLangLong = onLangLongClick,
                onDot = onDot,
                onSpace = onSpace,
                onSlash = onSlash,
                onMic = onMicClick,
                onEnter = onEnter
            )
        }
    }
}

/* ---------- Вспомогательные блоки ---------- */

@Composable
private fun AccessoryBar(
    items: List<Pair<ImageVector, String>>,
    onItemClick: (String) -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (icon, label) ->
            AccessoryCell(
                icon = icon,
                contentDescription = label,
                onClick = { onItemClick(label) }
            )
        }
    }
}

@Composable
private fun RowScope.AccessoryCell(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceVariant,
        contentColor = cs.onSurface,
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable { onClick() }
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
        }
    }
}

/** Универсальный ряд букв (равномерное распределение) */
@Composable
private fun KeyRowFlat(
    letters: List<String>,
    isRtl: Boolean,
    onCommit: (String) -> Unit
) {
    val row = if (isRtl) letters.asReversed() else letters
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        row.forEach { label ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onCommit(label) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/** Ряд пробела: [#1?] [🌐] [ . ] [ ПРОБЕЛ ] [ / ] [ 🎙 ] [ ⏎ ] */
@Composable
private fun SpaceRowLine(
    spaceLabel: String,
    onSymbols: () -> Unit,
    onLangClick: () -> Unit,
    onLangLong: () -> Unit,
    onDot: () -> Unit,
    onSpace: () -> Unit,
    onSlash: () -> Unit,
    onMic: () -> Unit,
    onEnter: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedAction(text = "#1?", weight = 1.1f, onClick = onSymbols)
        OutlinedAction(
            icon = Icons.Rounded.Language, weight = 1.1f,
            onClick = onLangClick, onLongClick = onLangLong
        )
        OutlinedAction(text = ".", weight = 1.1f, onClick = onDot)
        FilledAction(text = spaceLabel, weight = 3f, onClick = onSpace)
        OutlinedAction(text = "/", weight = 1.1f, onClick = onSlash)
        OutlinedAction(icon = Icons.Rounded.Mic, weight = 1.1f, onClick = onMic)
        OutlinedAction(icon = Icons.Rounded.SubdirectoryArrowLeft, weight = 1.1f, onClick = onEnter)
    }
}

/* ------------------ Action-кнопки ------------------ */

@Composable
private fun RowScope.FilledAction(
    text: String,
    weight: Float,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.primary,
        contentColor = cs.onPrimary,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .clickable { onClick() }
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.OutlinedAction(
    icon: ImageVector? = null,
    text: String? = null,
    weight: Float,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val bg = if (selected) cs.primaryContainer else cs.surface
    val fg = if (selected) cs.onPrimaryContainer else cs.onSurface

    Surface(
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, cs.outline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { onLongClick?.invoke() }
            )
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                icon != null && !text.isNullOrBlank() -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, contentDescription = text, modifier = Modifier.size(18.dp))
                        Text(text)
                    }
                }
                icon != null -> Icon(icon, contentDescription = text, modifier = Modifier.size(18.dp))
                else -> Text(text.orEmpty())
            }
        }
    }
}


private fun onCommitComma(onSpace: () -> Unit) {
    // сюда можно подключить currentInputConnection, но пока просто заглушка
    onSpace.invoke()
}

private fun onCommitDot(onSpace: () -> Unit) {
    onSpace.invoke()
}
