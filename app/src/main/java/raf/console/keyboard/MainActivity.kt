package raf.console.keyboard

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import raf.console.keyboard.ui.components.ImePickerSheet
import raf.console.keyboard.ui.components.SwitchCard
import raf.console.keyboard.ui.theme.RafBoardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RafBoardTheme { RafBoardApp() } }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Пробрось во ViewModel/CompositionLocal если нужно,
        // либо сделай rememberSaveable + MutableState, чтобы использовать в RafBoardApp.
    }
}

@Composable
fun RafBoardApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isDefault by remember { mutableStateOf(isRafBoardDefault(context)) }
    var showSettings by remember { mutableStateOf(isDefault) }
    var requestPicker by remember { mutableStateOf(false) }

    // 1) Открываем системное окно только по клику
    LaunchedEffect(requestPicker) {
        if (requestPicker) {
            if (!isRafBoardEnabled(context)) openManageKeyboards(context)
            else showInputMethodPicker(context)
            requestPicker = false
        }
    }

    // 2) Контент-обсервер на смену метода ввода
    DisposableEffect(Unit) {
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                val nowDefault = isRafBoardDefault(context)
                if (nowDefault != isDefault) {
                    isDefault = nowDefault
                    showSettings = nowDefault          // ← мгновенный переход на настройки
                }
            }
        }
        // слушаем любые изменения в Settings.Secure
        context.contentResolver.registerContentObserver(
            Settings.Secure.CONTENT_URI, true, observer
        )
        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    // 3) Дополнительно — на случай возврата из системных экранов
    DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val now = isRafBoardDefault(context)
                isDefault = now
                showSettings = now
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    // UI
    if (showSettings) {
        SettingsScreen()
    } else {
        InputMethodChoiceScreen(
            isRafBoardDefault = isDefault,
            onToggleDefault = { requestPicker = true },
            onOpenSettings = { requestPicker = true }
        )
    }
}

@Composable
fun RafBoardAppNav() {
    val nav = rememberNavController()
    val context = LocalContext.current

    // когда RafBoard становится дефолтной — навигируем
    LaunchedEffect(Unit) {
        snapshotFlow { isRafBoardDefault(context) }.collect { def ->
            if (def) nav.navigate("settings") { popUpTo("choice") { inclusive = true } }
        }
    }

    NavHost(nav, startDestination = "choice") {
        composable("choice") {
            InputMethodChoiceScreen(
                isRafBoardDefault = isRafBoardDefault(context),
                onToggleDefault = { showInputMethodPicker(context) },
                onOpenSettings = { openManageKeyboards(context) }
            )
        }
        composable("settings") { SettingsScreen() }
    }
}



/** Выбрана ли наша клавиатура по умолчанию в системе */
fun isRafBoardDefault(context: Context): Boolean {
    val currentIme = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    )
    // Надёжнее искать по имени пакета
    return currentIme?.contains(context.packageName) == true
}

/** Включена ли наша клавиатура в списке доступных */
fun isRafBoardEnabled(context: Context): Boolean {
    val enabledImeList =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_INPUT_METHODS)
            ?: return false
    return enabledImeList.contains(context.packageName)
}

/** Открыть системный экран "Управление клавиатурами" (включение IME) */
fun openManageKeyboards(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    )
}

/** Показать системный пикер выбора метода ввода */
fun showInputMethodPicker(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.showInputMethodPicker()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputMethodChoiceScreen(
    isRafBoardDefault: Boolean,
    onToggleDefault: (Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Способ ввода") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isRafBoardDefault)
                    "RafBoard выбран по умолчанию"
                else
                    "Выберите основной способ ввода",
                style = MaterialTheme.typography.bodyLarge
            )

            SwitchCard(
                title = "Использовать RafBoard по умолчанию",
                checked = isRafBoardDefault,
                onCheckedChange = onToggleDefault
            )

            Button(
                onClick = { openManageKeyboards(context) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) { Text("Открыть настройки клавиатур") }
        }
    }
}

@Composable
fun SettingsScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp)
    ) {
        // 1. Основное
        item { SectionTitle("Основное") }
        item { SettingItem("Языки и раскладки") }
        item { SettingItem("Тема: Светлая / Тёмная / Системная / Акценты / Фоновые фото") }

        // 2. Ввод
        item { SectionTitle("Ввод") }
        listOf(
            "Непрерывный ввод (свайп-печать)",
            "Автозамена",
            "Подсказки и предложения слов",
            "Автоматическая заглавная буква",
            "Пробел = выбор подсказки",
            "Двойной пробел → точка",
            "Автоматическая расстановка знаков",
            "Эмодзи-панель и стикеры",
            "Кнопка поиска эмодзи/гифок"
        ).forEach { label -> item { SettingItem(label) } }

        // 3. Голос и нейросеть
        item { SectionTitle("Голос и нейросеть") }
        listOf(
            "Голосовой ввод (микрофон)",
            "Автоматическая пунктуация при диктовке",
            "Нейросеть: Исправить ошибки",
            "Нейросеть: Улучшить стиль",
            "Нейросеть: Добавить эмодзи"
        ).forEach { label -> item { SettingItem(label) } }

        // 4. Перевод и ассистент
        item { SectionTitle("Перевод и ассистент") }
        listOf(
            "Перевод выделенного текста",
            "Перевод при вводе",
            "Ассистент (AI-подсказки)"
        ).forEach { label -> item { SettingItem(label) } }

        // 5. Конфиденциальность
        item { SectionTitle("Конфиденциальность") }
        listOf(
            "Персонализация и обучение",
            "Удалить добавленные слова",
            "Отправка аудио в облако",
            "Хранение аудиозаписей локально"
        ).forEach { label -> item { SettingItem(label) } }

        // 6. Расширенные настройки
        item { SectionTitle("Расширенные настройки") }
        listOf(
            "Размер клавиатуры",
            "Положение (плавающая / закреплённая)",
            "Режим одной рукой",
            "Вибрация при нажатии",
            "Звук клавиш",
            "Подсветка/анимация при нажатии",
            "Кнопка «123» для быстрой смены",
            "Кнопка переключения языков 🌐",
            "Настройка долгих нажатий"
        ).forEach { label -> item { SettingItem(label) } }

        // 7. Справка и обратная связь
        item { SectionTitle("Справка и обратная связь") }
        listOf(
            "О клавиатуре (версия, лицензии)",
            "Оценить приложение",
            "Отправить отзыв/сообщить о проблеме"
        ).forEach { label -> item { SettingItem(label) } }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(vertical = 12.dp)
    )
}

@Composable
fun SettingItem(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
    }
}
