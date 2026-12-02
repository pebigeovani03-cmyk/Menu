package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MenuThemeTag(val label: String) {
    WARM("Hangat"),
    FRESH("Segar"),
    BOLD("Tegas"),
    MINIMAL("Minimalis");

    companion object {
        fun fromRaw(raw: String): MenuThemeTag =
            entries.firstOrNull { it.name == raw } ?: WARM
    }
}

@Keep
@IgnoreExtraProperties
data class Menu(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val accessLink: String = "",
    val themeTag: String = MenuThemeTag.WARM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val menuId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Umum",
    val priceLabel: String = "",
    val accessLink: String = "",
    val available: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object MenuConstraints {
    const val MAX_MENU_TITLE = 80
    const val MAX_DESCRIPTION = 300
    const val MAX_ACCESS_LINK = 500
    const val MAX_ITEM_NAME = 100
    const val MAX_CATEGORY = 40
    const val MAX_PRICE_LABEL = 40
    const val MAX_SORT_ORDER = 1_000_000L

    val DEFAULT_CATEGORIES = listOf(
        "Utama",
        "Minuman",
        "Camilan",
        "Paket",
        "Layanan",
        "Tautan",
        "Umum"
    )

    fun normalizeLinkInput(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }

    fun isValidOptionalLink(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        if (trimmed.length > MAX_ACCESS_LINK) return false
        val normalized = normalizeLinkInput(trimmed)
        val scheme = normalized.substringBefore("://", "").lowercase()
        val hostPart = normalized.substringAfter("://", "")
        return (scheme == "http" || scheme == "https") &&
            hostPart.isNotBlank() &&
            !hostPart.contains(" ")
    }
}
