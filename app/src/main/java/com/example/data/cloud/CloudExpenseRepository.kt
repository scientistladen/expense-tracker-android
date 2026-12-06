package com.example.data.cloud

import com.example.data.local.AppDatabase
import com.example.data.model.CategoryModel
import com.example.data.model.ExpenseModel
import com.example.data.model.MonthlyIncomeModel
import com.example.data.model.SubcategoryModel
import com.example.data.model.UserProfile
import com.example.data.repository.FinanceDataSource
import com.example.data.repository.MigrationOutcome
import com.example.data.util.DateUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudExpenseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val localDb: AppDatabase? = null
) : FinanceDataSource {

    private val _syncErrors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val syncErrors: Flow<String> = _syncErrors.asSharedFlow()

    private fun reportSyncError(message: String) {
        _syncErrors.tryEmit(message)
    }

    private fun userDoc(userId: String) = db.collection("users").document(userId)
    private fun categoriesCol(userId: String) = userDoc(userId).collection("categories")
    private fun subcategoriesCol(userId: String) = userDoc(userId).collection("subcategories")
    private fun monthlyIncomesCol(userId: String) = userDoc(userId).collection("monthly_incomes")
    private fun expensesCol(userId: String) = userDoc(userId).collection("expenses")

    private fun ensureAuthenticatedOwner(userId: String) {
        val currentUid = auth.currentUser?.uid
        if (currentUid == null || currentUid != userId) {
            throw IllegalStateException("Please sign in with the matching Google account.")
        }
    }

    override fun observeUserProfile(userId: String): Flow<UserProfile?> =
        userDoc(userId)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                if (FirestoreErrorHandler.isPureCoroutineCancellation(error)) throw error
                FirestoreErrorHandler.logFirestoreError(error, OperationType.GET, "users/$userId", auth)
                reportSyncError(FirestoreErrorHandler.friendlyMessage(error))
                emit(null)
            }

    override fun observeCategories(userId: String): Flow<List<CategoryModel>> =
        categoriesCol(userId)
            .orderBy("sortOrder")
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CategoryModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedWith(compareBy<CategoryModel> { it.sortOrder }.thenBy { it.name.lowercase() })
            }
            .catch { error ->
                if (FirestoreErrorHandler.isPureCoroutineCancellation(error)) throw error
                FirestoreErrorHandler.logFirestoreError(error, OperationType.LIST, "users/$userId/categories", auth)
                reportSyncError(FirestoreErrorHandler.friendlyMessage(error))
                emit(emptyList())
            }

    override fun observeSubcategories(userId: String): Flow<List<SubcategoryModel>> =
        subcategoriesCol(userId)
            .orderBy("sortOrder")
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        SubcategoryModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedWith(compareBy<SubcategoryModel> { it.sortOrder }.thenBy { it.name.lowercase() })
            }
            .catch { error ->
                if (FirestoreErrorHandler.isPureCoroutineCancellation(error)) throw error
                FirestoreErrorHandler.logFirestoreError(error, OperationType.LIST, "users/$userId/subcategories", auth)
                reportSyncError(FirestoreErrorHandler.friendlyMessage(error))
                emit(emptyList())
            }

    override fun observeExpensesForMonth(userId: String, yearMonth: Int): Flow<List<ExpenseModel>> =
        expensesCol(userId)
            .whereEqualTo("yearMonth", yearMonth)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        ExpenseModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedWith(
                    compareByDescending<ExpenseModel> { it.dateKey }
                        .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .thenByDescending { it.id }
                )
            }
            .catch { error ->
                if (FirestoreErrorHandler.isPureCoroutineCancellation(error)) throw error
                FirestoreErrorHandler.logFirestoreError(error, OperationType.LIST, "users/$userId/expenses", auth)
                reportSyncError(FirestoreErrorHandler.friendlyMessage(error))
                emit(emptyList())
            }

    override fun observeIncomeForMonth(userId: String, yearMonth: Int): Flow<Int> =
        monthlyIncomesCol(userId)
            .document(yearMonth.toString())
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.toObject(
                    MonthlyIncomeModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.totalIncome ?: 0
            }
            .catch { error ->
                if (FirestoreErrorHandler.isPureCoroutineCancellation(error)) throw error
                FirestoreErrorHandler.logFirestoreError(
                    error,
                    OperationType.GET,
                    "users/$userId/monthly_incomes/$yearMonth",
                    auth
                )
                reportSyncError(FirestoreErrorHandler.friendlyMessage(error))
                emit(0)
            }

    override suspend fun ensureInitializedAndMigrateLocalData(
        userId: String,
        displayName: String,
        email: String
    ): Result<MigrationOutcome> {
        val cleanName = displayName.trim().take(100)
        val cleanEmail = email.trim().take(150)

        return try {
            ensureAuthenticatedOwner(userId)
            val profileSnap = userDoc(userId).get().await()
            val alreadyMigrated = profileSnap.exists() && profileSnap.getBoolean("localMigrated") == true
            if (alreadyMigrated) {
                val existingName = profileSnap.getString("displayName").orEmpty()
                val existingEmail = profileSnap.getString("email").orEmpty()
                if (existingName != cleanName || existingEmail != cleanEmail) {
                    userDoc(userId).update(
                        mapOf(
                            "displayName" to cleanName,
                            "email" to cleanEmail,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(MigrationOutcome.AlreadyMigrated)
            }

            // Never overwrite existing cloud data on a second device even if profile doc was missing.
            val existingCloudCategories = categoriesCol(userId).limit(1).get().await()
            val existingCloudExpenses = expensesCol(userId).limit(1).get().await()
            val existingCloudIncomes = monthlyIncomesCol(userId).limit(1).get().await()
            val hasCloudData = !existingCloudCategories.isEmpty ||
                !existingCloudExpenses.isEmpty ||
                !existingCloudIncomes.isEmpty

            if (hasCloudData) {
                upsertProfileMigrated(userId, profileSnap.exists(), cleanName, cleanEmail)
                return Result.success(MigrationOutcome.CloudRestored)
            }

            // Fresh cloud account: check local Room database for existing device records.
            val database = localDb
            val localCategories = database?.categoryDao()?.getAllCategories()?.first().orEmpty()
            val localSubcategories = database?.subcategoryDao()?.getAllSubcategories()?.first().orEmpty()
            val localExpenses = database?.expenseDao()?.getAllExpensesOnce().orEmpty()
            val localIncomes = database?.monthlyIncomeDao()?.getAllIncomesOnce().orEmpty()

            val hasLocalUserData = localCategories.isNotEmpty() ||
                localExpenses.isNotEmpty() ||
                localIncomes.isNotEmpty()

            if (hasLocalUserData) {
                val writes = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
                val catIdMap = mutableMapOf<Long, String>()
                val subIdMap = mutableMapOf<Long, String>()

                // 1. Categories must be created before subcategories so existsAfter() passes cleanly.
                val catWrites = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
                localCategories.forEach { cat ->
                    val trimmedName = cat.name.trim().take(60)
                    if (trimmedName.isNotEmpty()) {
                        val ref = categoriesCol(userId).document()
                        catIdMap[cat.id] = ref.id
                        catWrites += ref to buildCategoryCreateMap(
                            name = trimmedName,
                            colorHex = cat.colorHex,
                            iconKey = cat.iconKey,
                            active = cat.isActive,
                            sortOrder = cat.sortOrder
                        )
                    }
                }

                // 2. Subcategories
                val subWrites = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
                localSubcategories.forEach { sub ->
                    val mappedCatId = catIdMap[sub.categoryId] ?: return@forEach
                    val trimmedName = sub.name.trim().take(60)
                    if (trimmedName.isNotEmpty()) {
                        val ref = subcategoriesCol(userId).document()
                        subIdMap[sub.id] = ref.id
                        subWrites += ref to buildSubcategoryCreateMap(
                            categoryId = mappedCatId,
                            name = trimmedName,
                            active = sub.isActive,
                            sortOrder = sub.sortOrder
                        )
                    }
                }

                // 3. Monthly Incomes
                val incomeWrites = localIncomes.mapNotNull { inc ->
                    if (inc.yearMonth !in 190001..299912) return@mapNotNull null
                    val ref = monthlyIncomesCol(userId).document(inc.yearMonth.toString())
                    ref to mapOf(
                        "yearMonth" to inc.yearMonth,
                        "totalIncome" to inc.totalIncome.coerceIn(0, MAX_MONEY_AMOUNT),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }

                // 4. Expenses
                val expenseWrites = localExpenses.mapNotNull { exp ->
                    val cleanExpName = exp.name.trim().take(100)
                    if (cleanExpName.isEmpty()) return@mapNotNull null
                    val validDateKey = exp.dateKey.coerceIn(19000101, 29991231)
                    val validYearMonth = DateUtils.yearMonthFromDateKey(validDateKey).coerceIn(190001, 299912)
                    val mappedCatId = exp.categoryId?.let { catIdMap[it] }
                    val mappedSubId = if (mappedCatId != null) exp.subcategoryId?.let { subIdMap[it] } else null
                    val ref = expensesCol(userId).document()
                    ref to buildExpenseCreateMap(
                        name = cleanExpName,
                        taka = exp.taka,
                        comment = exp.comment,
                        paid = exp.isPaid,
                        dateKey = validDateKey,
                        yearMonth = validYearMonth,
                        categoryId = mappedCatId,
                        subcategoryId = mappedSubId
                    )
                }

                writes += catWrites
                writes += subWrites
                writes += incomeWrites
                writes += expenseWrites

                if (writes.size < BATCH_LIMIT) {
                    val batch = db.batch()
                    writes.forEach { (ref, payload) -> batch.set(ref, payload) }
                    if (!profileSnap.exists()) {
                        batch.set(
                            userDoc(userId),
                            buildProfileCreateMap(userId, cleanName, cleanEmail, localMigrated = true)
                        )
                    }
                    batch.commit().await()
                    if (profileSnap.exists()) {
                        upsertProfileMigrated(userId, true, cleanName, cleanEmail)
                    }
                } else {
                    // Commit categories first so subsequent subcategory batches pass existsAfter()
                    commitSetBatches(catWrites)
                    commitSetBatches(subWrites + incomeWrites + expenseWrites)
                    upsertProfileMigrated(userId, profileSnap.exists(), cleanName, cleanEmail)
                }

                return Result.success(
                    MigrationOutcome.UploadedLocalData(
                        expenseCount = expenseWrites.size,
                        incomeMonthCount = incomeWrites.size
                    )
                )
            } else {
                // Brand new device & fresh account: seed starter categories + services
                val batch = db.batch()
                val seededCatIds = mutableMapOf<String, String>()
                AppDatabase.DEFAULT_CATEGORIES.forEach { cat ->
                    val ref = categoriesCol(userId).document()
                    seededCatIds[cat.name] = ref.id
                    batch.set(
                        ref,
                        buildCategoryCreateMap(
                            name = cat.name,
                            colorHex = cat.colorHex,
                            iconKey = cat.iconKey,
                            active = cat.isActive,
                            sortOrder = cat.sortOrder
                        )
                    )
                }
                AppDatabase.DEFAULT_SERVICES_BY_CATEGORY.forEach { (catName, services) ->
                    val parentId = seededCatIds[catName] ?: return@forEach
                    services.forEachIndexed { index, serviceName ->
                        val subRef = subcategoriesCol(userId).document()
                        batch.set(
                            subRef,
                            buildSubcategoryCreateMap(
                                categoryId = parentId,
                                name = serviceName,
                                active = true,
                                sortOrder = index
                            )
                        )
                    }
                }
                if (!profileSnap.exists()) {
                    batch.set(
                        userDoc(userId),
                        buildProfileCreateMap(userId, cleanName, cleanEmail, localMigrated = true)
                    )
                }
                batch.commit().await()
                if (profileSnap.exists()) {
                    upsertProfileMigrated(userId, true, cleanName, cleanEmail)
                }
                return Result.success(MigrationOutcome.SeededDefaults)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "users/$userId", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun insertExpense(
        userId: String,
        name: String,
        taka: Int,
        comment: String,
        paid: Boolean,
        dateKey: Int,
        categoryId: String?,
        subcategoryId: String?
    ): Result<String> {
        val cleanName = name.trim().take(100)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Expense name cannot be empty."))
        }
        return try {
            ensureAuthenticatedOwner(userId)
            val validDateKey = dateKey.coerceIn(19000101, 29991231)
            val yearMonth = DateUtils.yearMonthFromDateKey(validDateKey).coerceIn(190001, 299912)
            val ref = expensesCol(userId).document()
            val payload = buildExpenseCreateMap(
                name = cleanName,
                taka = taka,
                comment = comment,
                paid = paid,
                dateKey = validDateKey,
                yearMonth = yearMonth,
                categoryId = categoryId?.takeIf { it.isNotBlank() },
                subcategoryId = if (!categoryId.isNullOrBlank()) subcategoryId?.takeIf { it.isNotBlank() } else null
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, "users/$userId/expenses", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun updateExpense(
        userId: String,
        id: String,
        name: String,
        taka: Int,
        comment: String,
        paid: Boolean,
        dateKey: Int,
        categoryId: String?,
        subcategoryId: String?
    ): Result<Unit> {
        val cleanName = name.trim().take(100)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Expense name cannot be empty."))
        }
        return try {
            ensureAuthenticatedOwner(userId)
            val validDateKey = dateKey.coerceIn(19000101, 29991231)
            val yearMonth = DateUtils.yearMonthFromDateKey(validDateKey).coerceIn(190001, 299912)
            val cleanCatId = categoryId?.takeIf { it.isNotBlank() }
            val cleanSubId = if (cleanCatId != null) subcategoryId?.takeIf { it.isNotBlank() } else null
            val updates = mapOf<String, Any>(
                "name" to cleanName,
                "taka" to taka.coerceIn(0, MAX_MONEY_AMOUNT),
                "comment" to comment.trim().take(300),
                "paid" to paid,
                "dateKey" to validDateKey,
                "yearMonth" to yearMonth,
                "categoryId" to (cleanCatId ?: FieldValue.delete()),
                "subcategoryId" to (cleanSubId ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            expensesCol(userId).document(id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, "users/$userId/expenses/$id", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun updateExpenseStatus(userId: String, id: String, paid: Boolean): Result<Unit> {
        return try {
            ensureAuthenticatedOwner(userId)
            expensesCol(userId).document(id).update(
                mapOf(
                    "paid" to paid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, "users/$userId/expenses/$id", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun updateAllStatusForMonth(userId: String, yearMonth: Int, paid: Boolean): Result<Unit> {
        return try {
            ensureAuthenticatedOwner(userId)
            val snap = expensesCol(userId).whereEqualTo("yearMonth", yearMonth).get().await()
            val refs = snap.documents.map { it.reference }
            refs.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref ->
                    batch.update(
                        ref,
                        mapOf(
                            "paid" to paid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, "users/$userId/expenses", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun deleteExpenseById(userId: String, id: String): Result<Unit> {
        return try {
            ensureAuthenticatedOwner(userId)
            expensesCol(userId).document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, "users/$userId/expenses/$id", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun clearExpensesForMonth(userId: String, yearMonth: Int): Result<Unit> {
        return try {
            ensureAuthenticatedOwner(userId)
            val snap = expensesCol(userId).whereEqualTo("yearMonth", yearMonth).get().await()
            snap.documents.map { it.reference }.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, "users/$userId/expenses", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun setIncomeForMonth(userId: String, yearMonth: Int, income: Int): Result<Unit> {
        val validYearMonth = yearMonth.coerceIn(190001, 299912)
        val validIncome = income.coerceIn(0, MAX_MONEY_AMOUNT)
        val path = "users/$userId/monthly_incomes/$validYearMonth"
        return try {
            ensureAuthenticatedOwner(userId)
            val ref = monthlyIncomesCol(userId).document(validYearMonth.toString())
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "totalIncome" to validIncome,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "yearMonth" to validYearMonth,
                        "totalIncome" to validIncome,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun insertCategory(
        userId: String,
        name: String,
        colorHex: Long,
        iconKey: String,
        sortOrder: Int,
        initialServiceNames: List<String>
    ): Result<String> {
        val cleanName = name.trim().take(60)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Category name cannot be empty."))
        }
        return try {
            ensureAuthenticatedOwner(userId)
            val batch = db.batch()
            val catRef = categoriesCol(userId).document()
            batch.set(
                catRef,
                buildCategoryCreateMap(
                    name = cleanName,
                    colorHex = colorHex,
                    iconKey = iconKey,
                    active = true,
                    sortOrder = sortOrder
                )
            )
            initialServiceNames
                .map { it.trim().take(60) }
                .filter { it.isNotEmpty() }
                .distinct()
                .forEachIndexed { index, serviceName ->
                    val subRef = subcategoriesCol(userId).document()
                    batch.set(
                        subRef,
                        buildSubcategoryCreateMap(
                            categoryId = catRef.id,
                            name = serviceName,
                            active = true,
                            sortOrder = index
                        )
                    )
                }
            batch.commit().await()
            Result.success(catRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, "users/$userId/categories", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun updateCategory(userId: String, category: CategoryModel): Result<Unit> {
        val cleanName = category.name.trim().take(60)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Category name cannot be empty."))
        }
        return try {
            ensureAuthenticatedOwner(userId)
            categoriesCol(userId).document(category.id).update(
                mapOf(
                    "name" to cleanName,
                    "colorHex" to category.colorHex,
                    "iconKey" to category.iconKey.trim().ifBlank { "category" }.take(40),
                    "active" to category.active,
                    "sortOrder" to category.sortOrder.coerceIn(0, MAX_SORT_ORDER),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(
                e,
                OperationType.UPDATE,
                "users/$userId/categories/${category.id}",
                auth
            )
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun updateCategoryActive(userId: String, id: String, active: Boolean): Result<Unit> {
        return try {
            ensureAuthenticatedOwner(userId)
            categoriesCol(userId).document(id).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, "users/$userId/categories/$id", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun deleteCategoryById(userId: String, id: String): Result<Unit> {
        return try {
            ensureAuthenticatedOwner(userId)
            val childSubs = subcategoriesCol(userId).whereEqualTo("categoryId", id).get().await()
            val linkedExpenses = expensesCol(userId).whereEqualTo("categoryId", id).get().await()

            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            childSubs.documents.forEach { doc ->
                ops += { batch -> batch.delete(doc.reference) }
            }
            linkedExpenses.documents.forEach { doc ->
                ops += { batch ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "categoryId" to FieldValue.delete(),
                            "subcategoryId" to FieldValue.delete(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            ops += { batch -> batch.delete(categoriesCol(userId).document(id)) }

            ops.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, "users/$userId/categories/$id", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun insertSubcategory(
        userId: String,
        categoryId: String,
        name: String,
        sortOrder: Int
    ): Result<String> {
        val cleanName = name.trim().take(60)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Service name cannot be empty."))
        }
        return try {
            ensureAuthenticatedOwner(userId)
            val ref = subcategoriesCol(userId).document()
            ref.set(
                buildSubcategoryCreateMap(
                    categoryId = categoryId,
                    name = cleanName,
                    active = true,
                    sortOrder = sortOrder
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.CREATE, "users/$userId/subcategories", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun updateSubcategory(userId: String, subcategory: SubcategoryModel): Result<Unit> {
        val cleanName = subcategory.name.trim().take(60)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Service name cannot be empty."))
        }
        return try {
            ensureAuthenticatedOwner(userId)
            subcategoriesCol(userId).document(subcategory.id).update(
                mapOf(
                    "name" to cleanName,
                    "active" to subcategory.active,
                    "sortOrder" to subcategory.sortOrder.coerceIn(0, MAX_SORT_ORDER),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(
                e,
                OperationType.UPDATE,
                "users/$userId/subcategories/${subcategory.id}",
                auth
            )
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun updateSubcategoryActive(userId: String, id: String, active: Boolean): Result<Unit> {
        return try {
            ensureAuthenticatedOwner(userId)
            subcategoriesCol(userId).document(id).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, "users/$userId/subcategories/$id", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    override suspend fun deleteSubcategoryById(userId: String, id: String): Result<Unit> {
        return try {
            ensureAuthenticatedOwner(userId)
            val linkedExpenses = expensesCol(userId).whereEqualTo("subcategoryId", id).get().await()
            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            linkedExpenses.documents.forEach { doc ->
                ops += { batch ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "subcategoryId" to FieldValue.delete(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            ops += { batch -> batch.delete(subcategoriesCol(userId).document(id)) }
            ops.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, "users/$userId/subcategories/$id", auth)
            Result.failure(Exception(FirestoreErrorHandler.friendlyMessage(e), e))
        }
    }

    private suspend fun upsertProfileMigrated(
        userId: String,
        exists: Boolean,
        displayName: String,
        email: String
    ) {
        if (exists) {
            userDoc(userId).update(
                mapOf(
                    "displayName" to displayName,
                    "email" to email,
                    "localMigrated" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            userDoc(userId).set(
                buildProfileCreateMap(userId, displayName, email, localMigrated = true)
            ).await()
        }
    }

    private suspend fun commitSetBatches(writes: List<Pair<DocumentReference, Map<String, Any>>>) {
        writes.chunked(BATCH_LIMIT).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
            batch.commit().await()
        }
    }

    private fun buildProfileCreateMap(
        userId: String,
        displayName: String,
        email: String,
        localMigrated: Boolean
    ): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.trim().take(100),
        "email" to email.trim().take(150),
        "localMigrated" to localMigrated,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun buildCategoryCreateMap(
        name: String,
        colorHex: Long,
        iconKey: String,
        active: Boolean,
        sortOrder: Int
    ): Map<String, Any> = mapOf(
        "name" to name.trim().take(60),
        "colorHex" to colorHex,
        "iconKey" to iconKey.trim().ifBlank { "category" }.take(40),
        "active" to active,
        "sortOrder" to sortOrder.coerceIn(0, MAX_SORT_ORDER),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun buildSubcategoryCreateMap(
        categoryId: String,
        name: String,
        active: Boolean,
        sortOrder: Int
    ): Map<String, Any> = mapOf(
        "categoryId" to categoryId,
        "name" to name.trim().take(60),
        "active" to active,
        "sortOrder" to sortOrder.coerceIn(0, MAX_SORT_ORDER),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun buildExpenseCreateMap(
        name: String,
        taka: Int,
        comment: String,
        paid: Boolean,
        dateKey: Int,
        yearMonth: Int,
        categoryId: String?,
        subcategoryId: String?
    ): Map<String, Any> {
        val base = linkedMapOf<String, Any>(
            "name" to name.trim().take(100),
            "taka" to taka.coerceIn(0, MAX_MONEY_AMOUNT),
            "comment" to comment.trim().take(300),
            "paid" to paid,
            "dateKey" to dateKey.coerceIn(19000101, 29991231),
            "yearMonth" to yearMonth.coerceIn(190001, 299912),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!categoryId.isNullOrBlank()) {
            base["categoryId"] = categoryId
            if (!subcategoryId.isNullOrBlank()) {
                base["subcategoryId"] = subcategoryId
            }
        }
        return base
    }

    private companion object {
        const val BATCH_LIMIT = 400
        const val MAX_MONEY_AMOUNT = 1_000_000_000
        const val MAX_SORT_ORDER = 10_000
    }
}
