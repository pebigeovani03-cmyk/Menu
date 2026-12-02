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
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Fastfood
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.MenuConstraints
import com.example.data.MenuItem

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MenuItemEditorSheet(
    editingItem: MenuItem?,
    existingCategories: List<String>,
    defaultSortOrder: Long,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        category: String,
        priceLabel: String,
        accessLink: String,
        available: Boolean,
        sortOrder: Long
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(editingItem?.id) { mutableStateOf(editingItem?.name ?: "") }
    var description by remember(editingItem?.id) { mutableStateOf(editingItem?.description ?: "") }
    var category by remember(editingItem?.id) { mutableStateOf(editingItem?.category ?: "Utama") }
    var priceLabel by remember(editingItem?.id) { mutableStateOf(editingItem?.priceLabel ?: "") }
    var accessLink by remember(editingItem?.id) { mutableStateOf(editingItem?.accessLink ?: "") }
    var available by remember(editingItem?.id) { mutableStateOf(editingItem?.available ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val categoryOptions = remember(existingCategories) {
        (MenuConstraints.DEFAULT_CATEGORIES + existingCategories).distinct()
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Fastfood,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (editingItem == null) "Tambah Item Menu" else "Edit Item Menu",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= MenuConstraints.MAX_ITEM_NAME) {
                        name = it
                        validationError = null
                    }
                },
                label = { Text("Nama Item *") },
                placeholder = { Text("Misal: Kopi Susu Gula Aren / Form Pemesanan") },
                singleLine = true,
                supportingText = { Text("${name.length}/${MenuConstraints.MAX_ITEM_NAME}") },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("item_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = priceLabel,
                    onValueChange = {
                        if (it.length <= MenuConstraints.MAX_PRICE_LABEL) {
                            priceLabel = it
                        }
                    },
                    label = { Text("Harga / Label") },
                    placeholder = { Text("Rp 25.000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("item_price_input")
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = {
                        if (it.length <= MenuConstraints.MAX_CATEGORY) {
                            category = it
                        }
                    },
                    label = { Text("Kategori") },
                    placeholder = { Text("Utama") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("item_category_input")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                categoryOptions.forEach { cat ->
                    FilterChip(
                        selected = category.equals(cat, ignoreCase = true),
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= MenuConstraints.MAX_DESCRIPTION) {
                        description = it
                    }
                },
                label = { Text("Deskripsi / Catatan") },
                placeholder = { Text("Detail singkat item atau petunjuk akses") },
                minLines = 2,
                maxLines = 3,
                supportingText = { Text("${description.length}/${MenuConstraints.MAX_DESCRIPTION}") },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("item_description_input")
            )

            OutlinedTextField(
                value = accessLink,
                onValueChange = {
                    if (it.length <= MenuConstraints.MAX_ACCESS_LINK) {
                        accessLink = it
                        validationError = null
                    }
                },
                label = { Text("Sisipkan Link Akses Item (URL)") },
                placeholder = { Text("https://... atau tautan pemesanan/dokumen") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AddLink,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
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
                            modifier = Modifier.testTag("paste_item_link_button")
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
                                modifier = Modifier.testTag("test_item_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Uji buka tautan item"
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
                    .testTag("item_link_input")
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (available) "Status: Tersedia" else "Status: Habis / Nonaktif",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Bisa diubah cepat kapan saja dari daftar menu",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = available,
                        onCheckedChange = { available = it },
                        modifier = Modifier.testTag("item_available_switch")
                    )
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
                        val trimmedName = name.trim()
                        if (trimmedName.isEmpty()) {
                            validationError = "Nama item wajib diisi."
                            return@Button
                        }
                        if (!MenuConstraints.isValidOptionalLink(accessLink)) {
                            validationError = "Format tautan tidak valid. Contoh: https://contoh.com"
                            return@Button
                        }
                        val order = editingItem?.sortOrder ?: defaultSortOrder
                        onSave(
                            trimmedName,
                            description.trim(),
                            category.trim().ifEmpty { "Umum" },
                            priceLabel.trim(),
                            accessLink,
                            available,
                            order
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_item_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (editingItem == null) "Tambahkan" else "Simpan")
                    }
                }
            }
        }
    }
}
