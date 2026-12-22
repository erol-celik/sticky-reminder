package com.sticky.reminder

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Düzenleyicideki bir metin alanı. Kullanıcı yazmadıkça kayıtlı değeri gösterir; böylece
 * düzenleyici açıkken senkronla gelen değişiklik eski metinle ezilmez.
 */
class FieldDraft {
    private var typed by mutableStateOf<String?>(null)
    private var sent: String? = null

    fun type(text: String) {
        typed = text
    }

    /** Yazılanı bırakır, kayıtlı değere döner. */
    fun reset() {
        typed = null
        sent = null
    }

    fun text(stored: String) = typed ?: stored

    /** Kaydedilecek yeni metin; yazılmamışsa ya da zaten kaydedildiyse null. */
    fun take(stored: String): String? {
        val text = typed ?: return null
        if (text == (sent ?: stored)) return null
        sent = text
        return text
    }
}
