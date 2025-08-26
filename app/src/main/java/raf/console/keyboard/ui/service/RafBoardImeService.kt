package raf.console.keyboard.ui.service

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.speech.RecognizerIntent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.*
import raf.console.keyboard.data.Layouts
import raf.console.keyboard.ime.KeyboardRootSlim
import raf.console.keyboard.ime.ShiftState
import raf.console.keyboard.ui.theme.RafBoardTheme

class RafBoardImeService : InputMethodService() {

    // ссылка на state текущей раскладки из композиции
    private var layoutIdState: MutableState<String>? = null

    // владельцы для Compose в IME
    private var viewTreeOwner: ImeViewTreeOwner? = null
    private var rootContainer: FrameLayout? = null

    // джоб долгого удаления
    private var deleteJob: Job? = null

    override fun onCreateInputView(): View {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        // 1) lifecycle owner для окна IME
        val owner = ImeViewTreeOwner()

        // 2) цепляем его на decorView IME-окна
        val decor = window?.window?.decorView
        decor?.setViewTreeLifecycleOwner(owner)
        decor?.setViewTreeSavedStateRegistryOwner(owner)
        decor?.setViewTreeViewModelStoreOwner(owner)

        // 3) корневой контейнер
        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
        }

        // 4) ComposeView
        val compose = ComposeView(this).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnLifecycleDestroyed(owner.lifecycle)
            )
            setContent {
                RafBoardTheme {
                    // текущая раскладка
                    val layoutId = remember {
                        mutableStateOf(
                            prefs.getString(PREF_LAYOUT_ID, Layouts.defaultId) ?: Layouts.defaultId
                        )
                    }
                    LaunchedEffect(Unit) { layoutIdState = layoutId }

                    // видимость панелей
                    val showTopToolbar = remember { mutableStateOf(true) }
                    val showTopActions = remember { mutableStateOf(true) }
                    val showNumberRow  = remember { mutableStateOf(true) }

                    // shift
                    val shift = remember { mutableStateOf(ShiftState.Off) }

                    // встроенный «bottom sheet» для языков
                    var showLangSheet by remember { mutableStateOf(false) }
                    val allLayouts = remember { Layouts.allForPicker() }

                    val layout = Layouts.byId(layoutId.value)

                    // применяем верхний регистр только LTR (латиница/кириллица)
                    val uiRows = remember(layoutId.value, shift.value) {
                        if (!layout.isRtl && (shift.value == ShiftState.OneShot || shift.value == ShiftState.Caps))
                            layout.rows.map { row -> row.map { it.uppercase() } }
                        else layout.rows
                    }

                    val hasShift = layout.id !in listOf("ar", "he", "ota")

                    Box(Modifier.fillMaxWidth()) {
                        KeyboardRootSlim(
                            title = "${layout.displayName} • RafBoard",
                            rows = uiRows,
                            isRtl = layout.isRtl,
                            showTopToolbar = showTopToolbar.value,
                            showTopActions = showTopActions.value,
                            showNumberRow = showNumberRow.value,

                            // ввод символа
                            onCommit = { ch ->
                                currentInputConnection?.commitText(ch, 1)
                                if (shift.value == ShiftState.OneShot && ch.any { it.isLetter() }) {
                                    shift.value = ShiftState.Off // авто-сброс после первой буквы
                                }
                            },

                            // backspace (tap / long)
                            onDelete = { sendBackspace(currentInputConnection) },
                            onDeleteLong = {
                                deleteJob?.cancel()
                                deleteJob = acceleratedDelete(currentInputConnection)
                            },

                            // пробел c локализованной подписью
                            spaceLabel = layout.spaceLabel,
                            onSpace = { currentInputConnection?.commitText(" ", 1) },

                            // enter — всегда новая строка
                            onEnter = { currentInputConnection?.commitText("\n", 1) },

                            // shift
                            shiftState = shift.value,
                            onShiftClick = {
                                shift.value = when (shift.value) {
                                    ShiftState.Off     -> ShiftState.OneShot
                                    ShiftState.OneShot -> ShiftState.Caps
                                    ShiftState.Caps    -> ShiftState.Off
                                }
                            },

                            // языки
                            onLangClick = {
                                val next = Layouts.nextId(layoutId.value)
                                layoutId.value = next
                                prefs.edit().putString(PREF_LAYOUT_ID, next).apply()
                            },
                            onLangLongClick = { showLangSheet = true },

                            // голос
                            onMicClick = { launchGoogleVoice() },

                            // прочее
                            onSettingsClick = { /* TODO */ },
                            onEmojiClick = { /* TODO */ },
                            hasShift = hasShift
                        )

                        // встраиваемый оверлей выбора языка (НЕ Dialog)
                        LanguagePickerOverlay(
                            visible = showLangSheet,
                            items = allLayouts.map { it.displayName to it.id },
                            current = layoutId.value,
                            onSelect = { id ->
                                layoutId.value = id
                                prefs.edit().putString(PREF_LAYOUT_ID, id).apply()
                                showLangSheet = false
                            },
                            onDismiss = { showLangSheet = false }
                        )
                    }
                }
            }
        }

        root.addView(compose)
        viewTreeOwner = owner
        rootContainer = root
        return root
    }

    override fun onDestroy() {
        super.onDestroy()
        deleteJob?.cancel()
        viewTreeOwner?.destroy()
        viewTreeOwner = null
        rootContainer = null
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // подхватываем системный subtype (язык)
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val subtypeLocale = imm.currentInputMethodSubtype?.locale ?: ""
        val mappedId = mapSubtypeToLayoutId(subtypeLocale)
        if (mappedId != null) {
            layoutIdState?.value = mappedId
            getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(PREF_LAYOUT_ID, mappedId).apply()
        }
    }

    override fun onCurrentInputMethodSubtypeChanged(subtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(subtype)
        val mappedId = mapSubtypeToLayoutId(subtype?.locale ?: "")
        if (mappedId != null) {
            layoutIdState?.value = mappedId
            getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(PREF_LAYOUT_ID, mappedId).apply()
        }
    }

    /* ---------------- helpers ---------------- */

    private fun sendBackspace(ic: InputConnection?) {
        ic?.deleteSurroundingText(1, 0)
    }

    /** Ускоренное удаление: символы → слова → предложения → абзацы → всё */
    private fun acceleratedDelete(ic: InputConnection?): Job? {
        ic ?: return null
        return CoroutineScope(Dispatchers.Main.immediate).launch {
            var phase = 0
            val start = System.currentTimeMillis()
            var delayMs = 90L
            while (isActive) {
                when (phase) {
                    0 -> ic.deleteSurroundingText(1, 0)                 // символы
                    1 -> deleteWord(ic)                                  // слова
                    2 -> deleteSentence(ic)                              // предложения
                    3 -> deleteParagraph(ic)                             // абзацы
                    else -> {
                        ic.deleteSurroundingText(Int.MAX_VALUE, Int.MAX_VALUE) // всё
                        cancel()
                    }
                }
                delay(delayMs)
                val elapsed = System.currentTimeMillis() - start
                phase = when {
                    elapsed > 2600 -> 4
                    elapsed > 1600 -> 3
                    elapsed > 900  -> 2
                    elapsed > 400  -> 1
                    else -> 0
                }
                delayMs = when (phase) {
                    0 -> 70
                    1 -> 110
                    2 -> 150
                    3 -> 190
                    else -> 0
                }
            }
        }
    }

    private fun deleteWord(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(120, 0) ?: return
        val toDel = before.takeLastWhile { !it.isWhitespace() }.length.coerceAtLeast(1)
        ic.deleteSurroundingText(toDel, 0)
    }

    private fun deleteSentence(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(500, 0) ?: return
        val breakIdx = listOf('.', '!', '?').map { before.lastIndexOf(it) }.maxOrNull() ?: -1
        val toDel = (before.length - breakIdx - 1).coerceAtLeast(1)
        ic.deleteSurroundingText(toDel, 0)
    }

    private fun deleteParagraph(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(1000, 0) ?: return
        val breakIdx = maxOf(before.lastIndexOf('\n'), before.lastIndexOf('\r'))
        val toDel = (before.length - (if (breakIdx >= 0) breakIdx else 0)).coerceAtLeast(1)
        ic.deleteSurroundingText(toDel, 0)
    }

    /** locale → id раскладки */
    private fun mapSubtypeToLayoutId(locale: String): String? = when {
        locale.startsWith("en", true)  -> "en"
        locale.startsWith("ru", true)  -> "ru"
        locale.startsWith("tt", true)  -> "tt"
        locale.startsWith("ar", true)  -> "ar"
        locale.startsWith("he", true)  -> "he"
        locale.startsWith("ota", true) -> "ota"   // Старотатарский
        else -> null
    }

    /** Google Voice Typing */
    private fun launchGoogleVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    companion object {
        private const val PREFS = "rafboard_prefs"
        private const val PREF_LAYOUT_ID = "pref_layout_id"
    }
}

/* ---------- ViewTree owner для Compose в IME ---------- */
private class ImeViewTreeOwner :
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val vmStore = ViewModelStore()

    init {
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = vmStore

    fun destroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        vmStore.clear()
    }
}

/* ---------- Встроенный оверлей выбора языка (НЕ Dialog) ---------- */
@Composable
private fun LanguagePickerOverlay(
    visible: Boolean,
    items: List<Pair<String, String>>, // displayName to id
    current: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    // полупрозрачная подложка + панель снизу
    Box(Modifier.fillMaxWidth()) {
        // затемнение и клик снаружи — закрыть
        AnimatedVisibility(
            visible = visible,
            enter = fadeInSpec(),
            exit  = fadeOutSpec()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable { onDismiss() }
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ) { fullHeight -> fullHeight },
            exit = slideOutVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing)
            ) { fullHeight -> fullHeight }
        ) {
            Surface(
                tonalElevation = 2.dp,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        "Выберите язык",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 8.dp)
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        items(items) { (name, id) ->
                            ListItem(
                                headlineContent = { Text(name) },
                                trailingContent = {
                                    if (id == current) Icon(Icons.Rounded.Check, null)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(id)
                                    }
                            )
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

/* анимации появления/исчезновения подложки */
@Composable private fun fadeInSpec() =
    androidx.compose.animation.fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing))
@Composable private fun fadeOutSpec() =
    androidx.compose.animation.fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
