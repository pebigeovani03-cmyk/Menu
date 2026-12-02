package com.example.ui.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Menu
import com.example.data.MenuConstraints
import com.example.data.MenuThemeTag

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MenuEditorSheet(
    editingMenu: Menu?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, accessLink: String, themeTag: MenuThemeTag) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(editingMenu?.id) { mutableStateOf(editingMenu?.title ?: "") }
    var description by remember(editingMenu?.id) { mutableStateOf(editingMenu?.description ?: "") }
    var accessLink by remember(editingMenu?.id) { mutableStateOf(editingMenu?.accessLink ?: "") }
    var themeTag by remember(editingMenu?.id) {
        mutableStateOf(MenuThemeTag.fromRaw(editingMenu?.themeTag ?: MenuThemeTag.WARM.name))
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.RestaurantMenu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (editingMenu == null) "Buat Menu Baru" else "Edit Menu",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= MenuConstraints.MAX_MENU_TITLE) {
                        title = it
                        validationError = null
                    }
                },
                label = { Text("Nama Menu *") },
                placeholder = { Text("Misal: Menu Kafe Utama / Katalog Jasa") },
                singleLine = true,
                supportingText = { Text("${title.length}/${MenuConstraints.MAX_MENU_TITLE}") },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= MenuConstraints.MAX_DESCRIPTION) {
                        description = it
                    }
                },
                label = { Text("Deskripsi Singkat") },
                placeholder = { Text("Jelaskan isi atau catatan menu ini") },
                minLines = 2,
                maxLines = 4,
                supportingText = { Text("${description.length}/${MenuConstraints.MAX_DESCRIPTION}") },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_description_input")
            )

            OutlinedTextField(
                value = accessLink,
                onValueChange = {
                    if (it.length <= MenuConstraints.MAX_ACCESS_LINK) {
                        accessLink = it
                        validationError = null
                    }
                },
                label = { Text("Sisipkan Link Akses Menu (Opsional)") },
                placeholder = { Text("https://toko.id/menu atau wa.me/...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                LinkUtils.readFromClipboard(context)?.let { clip ->
                                    accessLink = clip.take(MenuConstraints.MAX_ACCESS_LINK)
                                    validationError = null
                                }
                            },
                            modifier = Modifier.testTag("paste_menu_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Tempel tautan dari papan klip"
                            )
                        }
                        if (accessLink.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    LinkUtils.openExternalLink(context, accessLink) { err ->
                                        validationError = err
                                    }
                                },
                                modifier = Modifier.testTag("test_menu_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Uji buka tautan menu"
                                )
                            }
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_link_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Nuansa Kartu Menu",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MenuThemeTag.entries.forEach { tag ->
                        FilterChip(
                            selected = themeTag == tag,
                            onClick = { themeTag = tag },
                            label = { Text(tag.label) }
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        if (trimmedTitle.isEmpty()) {
                            validationError = "Nama menu wajib diisi."
                            return@Button
                        }
                        if (!MenuConstraints.isValidOptionalLink(accessLink)) {
                            validationError = "Format tautan tidak valid. Contoh: https://contoh.com"
                            return@Button
                        }
                        onSave(trimmedTitle, description.trim(), accessLink, themeTag)
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_menu_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (editingMenu == null) "Simpan Menu" else "Perbarui")
                    }
                }
            }
        }
    }
}
