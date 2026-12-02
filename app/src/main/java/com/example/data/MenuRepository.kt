package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MenuRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")
    }

    fun observeMenus(userId: String): Flow<List<Menu>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/menus"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("menus")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Menu::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMenuItems(userId: String, menuId: String): Flow<List<MenuItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        require(menuId.isNotBlank()) { "Menu ID must not be blank." }
        val path = "users/$userId/menus/$menuId/items"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("menus")
                .document(menuId)
                .collection("items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MenuItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<MenuItem> { it.sortOrder }
                            .thenBy { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createMenu(
        title: String,
        description: String,
        accessLink: String,
        themeTag: MenuThemeTag
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanLink = MenuConstraints.normalizeLinkInput(accessLink)

            require(cleanTitle.isNotEmpty() && cleanTitle.length <= MenuConstraints.MAX_MENU_TITLE) {
                "Judul menu harus 1–${MenuConstraints.MAX_MENU_TITLE} karakter."
            }
            require(cleanDesc.length <= MenuConstraints.MAX_DESCRIPTION) {
                "Deskripsi maksimal ${MenuConstraints.MAX_DESCRIPTION} karakter."
            }
            require(MenuConstraints.isValidOptionalLink(cleanLink)) {
                "Format tautan tidak valid. Gunakan http:// atau https://."
            }

            val docRef = db.collection("users").document(uid).collection("menus").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "accessLink" to cleanLink,
                "themeTag" to themeTag.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMenu(
        menuId: String,
        title: String,
        description: String,
        accessLink: String,
        themeTag: MenuThemeTag
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/$menuId"
        return try {
            val uid = requireUserId()
            require(menuId.isNotBlank()) { "Menu ID tidak boleh kosong." }
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanLink = MenuConstraints.normalizeLinkInput(accessLink)

            require(cleanTitle.isNotEmpty() && cleanTitle.length <= MenuConstraints.MAX_MENU_TITLE) {
                "Judul menu harus 1–${MenuConstraints.MAX_MENU_TITLE} karakter."
            }
            require(cleanDesc.length <= MenuConstraints.MAX_DESCRIPTION) {
                "Deskripsi maksimal ${MenuConstraints.MAX_DESCRIPTION} karakter."
            }
            require(MenuConstraints.isValidOptionalLink(cleanLink)) {
                "Format tautan tidak valid. Gunakan http:// atau https://."
            }

            val docRef = db.collection("users").document(uid)
                .collection("menus").document(menuId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "accessLink" to cleanLink,
                    "themeTag" to themeTag.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMenu(menuId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/$menuId"
        return try {
            val uid = requireUserId()
            require(menuId.isNotBlank()) { "Menu ID tidak boleh kosong." }
            val menuRef = db.collection("users").document(uid)
                .collection("menus").document(menuId)
            docPath = menuRef.path

            // Delete child items in batches before removing the parent menu document
            val itemsSnap = menuRef.collection("items").get().await()
            val chunks = itemsSnap.documents.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            menuRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMenuItem(
        menuId: String,
        name: String,
        description: String,
        category: String,
        priceLabel: String,
        accessLink: String,
        available: Boolean,
        sortOrder: Long
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/$menuId/items"
        return try {
            val uid = requireUserId()
            require(menuId.isNotBlank()) { "Menu ID tidak boleh kosong." }
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            val cleanCategory = category.trim().ifEmpty { "Umum" }
            val cleanPrice = priceLabel.trim()
            val cleanLink = MenuConstraints.normalizeLinkInput(accessLink)
            val clampedOrder = sortOrder.coerceIn(0L, MenuConstraints.MAX_SORT_ORDER)

            require(cleanName.isNotEmpty() && cleanName.length <= MenuConstraints.MAX_ITEM_NAME) {
                "Nama item harus 1–${MenuConstraints.MAX_ITEM_NAME} karakter."
            }
            require(cleanDesc.length <= MenuConstraints.MAX_DESCRIPTION) {
                "Deskripsi maksimal ${MenuConstraints.MAX_DESCRIPTION} karakter."
            }
            require(cleanCategory.length <= MenuConstraints.MAX_CATEGORY) {
                "Kategori maksimal ${MenuConstraints.MAX_CATEGORY} karakter."
            }
            require(cleanPrice.length <= MenuConstraints.MAX_PRICE_LABEL) {
                "Harga/label maksimal ${MenuConstraints.MAX_PRICE_LABEL} karakter."
            }
            require(MenuConstraints.isValidOptionalLink(cleanLink)) {
                "Format tautan tidak valid. Gunakan http:// atau https://."
            }

            val docRef = db.collection("users").document(uid)
                .collection("menus").document(menuId)
                .collection("items").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "menuId" to menuId,
                "name" to cleanName,
                "description" to cleanDesc,
                "category" to cleanCategory,
                "priceLabel" to cleanPrice,
                "accessLink" to cleanLink,
                "available" to available,
                "sortOrder" to clampedOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMenuItem(
        menuId: String,
        itemId: String,
        name: String,
        description: String,
        category: String,
        priceLabel: String,
        accessLink: String,
        available: Boolean,
        sortOrder: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/$menuId/items/$itemId"
        return try {
            val uid = requireUserId()
            require(menuId.isNotBlank() && itemId.isNotBlank()) { "ID menu dan item tidak boleh kosong." }
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            val cleanCategory = category.trim().ifEmpty { "Umum" }
            val cleanPrice = priceLabel.trim()
            val cleanLink = MenuConstraints.normalizeLinkInput(accessLink)
            val clampedOrder = sortOrder.coerceIn(0L, MenuConstraints.MAX_SORT_ORDER)

            require(cleanName.isNotEmpty() && cleanName.length <= MenuConstraints.MAX_ITEM_NAME) {
                "Nama item harus 1–${MenuConstraints.MAX_ITEM_NAME} karakter."
            }
            require(cleanDesc.length <= MenuConstraints.MAX_DESCRIPTION) {
                "Deskripsi maksimal ${MenuConstraints.MAX_DESCRIPTION} karakter."
            }
            require(cleanCategory.length <= MenuConstraints.MAX_CATEGORY) {
                "Kategori maksimal ${MenuConstraints.MAX_CATEGORY} karakter."
            }
            require(cleanPrice.length <= MenuConstraints.MAX_PRICE_LABEL) {
                "Harga/label maksimal ${MenuConstraints.MAX_PRICE_LABEL} karakter."
            }
            require(MenuConstraints.isValidOptionalLink(cleanLink)) {
                "Format tautan tidak valid. Gunakan http:// atau https://."
            }

            val docRef = db.collection("users").document(uid)
                .collection("menus").document(menuId)
                .collection("items").document(itemId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "category" to cleanCategory,
                    "priceLabel" to cleanPrice,
                    "accessLink" to cleanLink,
                    "available" to available,
                    "sortOrder" to clampedOrder,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleItemAvailability(
        menuId: String,
        itemId: String,
        available: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/$menuId/items/$itemId"
        return try {
            val uid = requireUserId()
            require(menuId.isNotBlank() && itemId.isNotBlank()) { "ID menu dan item tidak boleh kosong." }
            val docRef = db.collection("users").document(uid)
                .collection("menus").document(menuId)
                .collection("items").document(itemId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(menuId: String, itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menus/$menuId/items/$itemId"
        return try {
            val uid = requireUserId()
            require(menuId.isNotBlank() && itemId.isNotBlank()) { "ID menu dan item tidak boleh kosong." }
            val docRef = db.collection("users").document(uid)
                .collection("menus").document(menuId)
                .collection("items").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
