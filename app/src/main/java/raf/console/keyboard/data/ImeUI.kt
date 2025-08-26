package raf.console.keyboard.data

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

data class ImeUi(
    val id: String,
    val label: String,
    val packageName: String,
    val enabled: Boolean,
    val isDefault: Boolean
)

fun loadImeList(context: Context): List<ImeUi> {
    val pm = context.packageManager
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

    val enabledIds = (Settings.Secure.getString(
        context.contentResolver, Settings.Secure.ENABLED_INPUT_METHODS
    ) ?: "").split(':').toSet()

    val currentIme = Settings.Secure.getString(
        context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD
    )

    return imm.inputMethodList.map { imi ->
        val appLabel = imi.loadLabel(pm)?.toString().orEmpty()
        val pkg = imi.packageName
        val enabled = enabledIds.any { it.startsWith(imi.id) || it.contains(pkg) }
        ImeUi(
            id = imi.id,
            label = appLabel.ifBlank { pkg },
            packageName = pkg,
            enabled = enabled,
            isDefault = currentIme?.startsWith(imi.id) == true || currentIme?.contains(pkg) == true
        )
    }.sortedWith(
        compareByDescending<ImeUi> { it.isDefault }
            .thenByDescending { it.enabled }
            .thenBy { it.label.lowercase() }
    )
}

fun openManageKeyboards(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
    )
}

fun showInputMethodPicker(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.showInputMethodPicker()
}
