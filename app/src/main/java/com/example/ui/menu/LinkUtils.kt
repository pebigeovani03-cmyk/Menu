package com.example.ui.menu

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.Menu
import com.example.data.MenuConstraints
import com.example.data.MenuItem

object LinkUtils {
    fun openExternalLink(
        context: Context,
        rawUrl: String,
        onError: (String) -> Unit
    ) {
        val normalized = MenuConstraints.normalizeLinkInput(rawUrl)
        if (normalized.isBlank() || !MenuConstraints.isValidOptionalLink(normalized)) {
            onError("Tautan tidak valid atau masih kosong.")
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            onError("Tidak ditemukan aplikasi untuk membuka tautan ini.")
        }
    }

    fun copyToClipboard(
        context: Context,
        label: String,
        text: String
    ): Boolean {
        val normalized = MenuConstraints.normalizeLinkInput(text)
        if (normalized.isBlank()) return false
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText(label, normalized))
        return true
    }

    fun readFromClipboard(context: Context): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotBlank() }
    }

    fun shareMenuSummary(
        context: Context,
        menu: Menu,
        items: List<MenuItem>
    ) {
        val sb = StringBuilder()
        sb.append(menu.title).append("\n")
        if (menu.description.isNotBlank()) {
            sb.append(menu.description).append("\n")
        }
        if (menu.accessLink.isNotBlank()) {
            sb.append("Tautan Menu: ").append(menu.accessLink).append("\n")
        }
        if (items.isNotEmpty()) {
            sb.append("\nDaftar Item:\n")
            items.forEachIndexed { index, item ->
                sb.append("${index + 1}. ${item.name}")
                if (item.priceLabel.isNotBlank()) {
                    sb.append(" (${item.priceLabel})")
                }
                if (!item.available) {
                    sb.append(" [Habis]")
                }
                sb.append("\n")
                if (item.description.isNotBlank()) {
                    sb.append("   ${item.description}\n")
                }
                if (item.accessLink.isNotBlank()) {
                    sb.append("   Link: ${item.accessLink}\n")
                }
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, menu.title)
            putExtra(Intent.EXTRA_TEXT, sb.toString().trim())
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan ${menu.title}"))
    }
}
