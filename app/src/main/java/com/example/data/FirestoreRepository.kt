package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ActivityIconType
import com.example.model.ActivityItem
import com.example.model.ActivityStatus
import com.example.model.Category
import com.example.model.CategoryTone
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.GroupInvitePreview
import com.example.model.GroupMonthLedger
import com.example.model.PaymentMethod
import com.example.model.PaymentReminder
import com.example.model.ReminderScheduleType
import com.example.model.SharedExpense
import com.example.model.SharedGroup
import com.example.model.SharedIncome
import com.example.model.UserProfile
import com.example.util.formatToman
import com.example.util.getCurrentJalaliDay
import com.example.util.getCurrentJalaliMonthKey
import com.example.util.getMonthLabel
import com.example.util.isValidMonthKey
import com.example.util.normalizeCardNumber
import com.example.util.shiftJalaliMonth
import com.example.util.toPersianDigits
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.security.SecureRandom
import java.util.UUID

class FirestoreRepository(context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)
    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("کاربر وارد حساب نشده است.")

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun categoriesCol(uid: String) = userDocRef(uid).collection("categories")
    private fun expensesCol(uid: String) = userDocRef(uid).collection("expenses")
    private fun activitiesCol(uid: String) = userDocRef(uid).collection("activities")
    private fun remindersCol(uid: String) = userDocRef(uid).collection("reminders")
    private fun groupsCol() = db.collection("groups")
    private fun groupInvitesCol() = db.collection("groupInvites")
    private fun groupMonthDocRef(groupId: String, monthKey: String) =
        groupsCol().document(groupId).collection("months").document(monthKey)

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(14)}"

    fun newSharedExpenseId(): String = newDocId("gexp")

    private suspend fun commitBatchResilient(
        batch: WriteBatch,
        operation: OperationType,
        path: String
    ) {
        val commitTask = batch.commit()
        try {
            // Wait up to 3.5s for server ACK so real rule/auth errors surface immediately.
            // If offline or slow, Firestore has already durably persisted the write locally
            // and updated snapshot listeners, and will sync automatically once online.
            withTimeoutOrNull(3_500L) {
                commitTask.await()
            }
        } catch (e: Exception) {
            handleFirestoreError(e, operation, path)
        }
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(6) {
            repeat(6) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    // ==================== BOOTSTRAP & PERSONAL OBSERVERS ====================

    suspend fun ensureUserInitialized(user: FirebaseUser): Result<Unit> = runCatching {
        val uid = user.uid
        val path = "users/$uid"
        val snap = try {
            userDocRef(uid).get().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
        }
        if (snap.exists()) return@runCatching

        val activeMonth = getCurrentJalaliMonthKey()
        val displayName = user.displayName?.trim()?.takeIf { it.length >= 2 }?.take(60)
            ?: user.email?.substringBefore("@")?.take(60)
            ?: "کاربر جغد"

        val batch = db.batch()
        val profileData = buildMap<String, Any> {
            put("userId", uid)
            put("name", displayName)
            user.email?.trim()?.takeIf { it.isNotEmpty() }?.let { put("email", it.take(120)) }
            put("avatarId", 1)
            put("card", "")
            put("monthlyBudget", 0L)
            put("pushEnabled", true)
            put("activeMonth", activeMonth)
            put("dismissedReminderIds", emptyList<String>())
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        batch.set(userDocRef(uid), profileData)

        // Starter personal categories
        val starters = listOf(
            Triple("خرید و خوراک", "🛒", CategoryTone.EMERALD) to 4_000_000L,
            Triple("رستوران و کافه", "🍽️", CategoryTone.AMBER) to 2_000_000L,
            Triple("رفت‌وآمد", "🚗", CategoryTone.SKY) to 1_500_000L,
            Triple("قبض و اینترنت", "💡", CategoryTone.SLATE) to 1_000_000L
        )
        starters.forEach { (meta, budget) ->
            val catId = newDocId("cat")
            batch.set(
                categoriesCol(uid).document(catId),
                mapOf(
                    "ownerId" to uid,
                    "name" to meta.first,
                    "emoji" to meta.second,
                    "tone" to meta.third.wireKey,
                    "monthlyBudget" to budget,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    fun observeUserDoc(uid: String): Flow<UserProfileDoc?> {
        val path = "users/$uid"
        return userDocRef(uid)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { e -> handleFirestoreError(e, OperationType.GET, path) }
    }

    fun observeCategories(uid: String): Flow<List<Category>> {
        val path = "users/$uid/categories"
        return categoriesCol(uid)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CategoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { e -> handleFirestoreError(e, OperationType.LIST, path) }
    }

    fun observeExpenses(uid: String): Flow<List<Expense>> {
        val path = "users/$uid/expenses"
        return expensesCol(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ExpenseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { e -> handleFirestoreError(e, OperationType.LIST, path) }
    }

    fun observeActivities(uid: String): Flow<List<ActivityItem>> {
        val path = "users/$uid/activities"
        return activitiesCol(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ActivityDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { e -> handleFirestoreError(e, OperationType.LIST, path) }
    }

    fun observeReminders(uid: String): Flow<List<PaymentReminder>> {
        val path = "users/$uid/reminders"
        return remindersCol(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(PaymentReminderDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { e -> handleFirestoreError(e, OperationType.LIST, path) }
    }

    // ==================== PERSONAL WORKSPACE MUTATIONS ====================

    suspend fun saveProfile(
        profile: UserProfile,
        memberGroupIds: List<String>
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid"
        val cleanName = profile.name.trim().take(60).ifEmpty { "کاربر جغد" }
        val cleanCard = normalizeCardNumber(profile.card)
        val safeAvatar = profile.avatarId.coerceIn(1, 9)

        try {
            userDocRef(uid).update(
                mapOf(
                    "name" to cleanName,
                    "avatarId" to safeAvatar,
                    "card" to cleanCard,
                    "monthlyBudget" to profile.monthlyBudget.coerceAtLeast(0L),
                    "pushEnabled" to profile.pushEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }

        // Propagate updated display name & avatar to all shared groups the user belongs to
        memberGroupIds.forEach { gid ->
            runCatching {
                groupsCol().document(gid).update(
                    mapOf(
                        "memberNames.$uid" to cleanName,
                        "memberAvatars.$uid" to safeAvatar,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun setActiveMonth(monthKey: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        if (!isValidMonthKey(monthKey)) return@runCatching
        val path = "users/$uid"
        try {
            userDocRef(uid).update(
                mapOf(
                    "activeMonth" to monthKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun dismissReminder(reminderId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid"
        try {
            userDocRef(uid).update(
                mapOf(
                    "dismissedReminderIds" to FieldValue.arrayUnion(reminderId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun addCategory(
        name: String,
        emoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        description: String?,
        activeMonth: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val catId = newDocId("cat")
        val actId = newDocId("act")
        val cleanName = name.trim().take(48)
        val path = "users/$uid/categories/$catId"

        val catData = buildMap<String, Any> {
            put("ownerId", uid)
            put("name", cleanName)
            put("emoji", emoji.trim().take(12).ifEmpty { "🧾" })
            put("tone", tone.wireKey)
            put("monthlyBudget", monthlyBudget.coerceAtLeast(0L))
            description?.trim()?.takeIf { it.isNotEmpty() }?.let { put("description", it.take(120)) }
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val actData = buildMap<String, Any> {
            put("ownerId", uid)
            put("icon", ActivityIconType.CATEGORY.wireKey)
            put("summary", "دسته «$cleanName» ساخته شد")
            put(
                "detail",
                if (monthlyBudget > 0L) "بودجه ماهانه: ${formatToman(monthlyBudget)} تومان"
                else "بدون سقف بودجه ماهانه"
            )
            if (monthlyBudget > 0L) {
                put("financialLabel", "سقف ${formatToman(monthlyBudget)} تومان")
                put("status", ActivityStatus.NEUTRAL.wireKey)
            }
            put("categoryId", catId)
            put("monthKey", activeMonth)
            put("createdAt", FieldValue.serverTimestamp())
        }

        val batch = db.batch()
        batch.set(categoriesCol(uid).document(catId), catData)
        batch.set(activitiesCol(uid).document(actId), actData)
        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun updateCategory(
        categoryId: String,
        name: String,
        emoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        description: String?
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/categories/$categoryId"
        val updates = mutableMapOf<String, Any>(
            "name" to name.trim().take(48),
            "emoji" to emoji.trim().take(12).ifEmpty { "🧾" },
            "tone" to tone.wireKey,
            "monthlyBudget" to monthlyBudget.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val cleanDesc = description?.trim()?.take(120)
        if (!cleanDesc.isNullOrEmpty()) {
            updates["description"] = cleanDesc
        } else {
            updates["description"] = FieldValue.delete()
        }
        try {
            categoriesCol(uid).document(categoryId).update(updates).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun deleteCategory(
        categoryId: String,
        categoryName: String,
        relatedExpenseIds: List<String>,
        activeMonth: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/categories/$categoryId"
        val batch = db.batch()
        batch.delete(categoriesCol(uid).document(categoryId))
        relatedExpenseIds.take(400).forEach { expId ->
            batch.delete(expensesCol(uid).document(expId))
        }
        val actId = newDocId("act")
        batch.set(
            activitiesCol(uid).document(actId),
            mapOf(
                "ownerId" to uid,
                "icon" to ActivityIconType.DELETE.wireKey,
                "summary" to "دسته «${categoryName.take(48)}» حذف شد",
                "detail" to "به همراه ${toPersianDigits(relatedExpenseIds.size)} هزینه ثبت‌شده",
                "monthKey" to activeMonth,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    suspend fun addExpense(
        categoryId: String,
        categoryName: String,
        monthKey: String,
        title: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        dayOfMonth: Int,
        note: String?,
        groupId: String? = null,
        sharedExpenseId: String? = null
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val expId = newDocId("exp")
        val actId = newDocId("act")
        val cleanTitle = title.trim().take(80)
        val path = "users/$uid/expenses/$expId"

        val expData = buildMap<String, Any> {
            put("ownerId", uid)
            put("categoryId", categoryId)
            put("monthKey", monthKey)
            put("title", cleanTitle)
            put("amount", amount)
            put("paymentMethod", paymentMethod.wireKey)
            put("expenseType", expenseType.wireKey)
            note?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note", it.take(240)) }
            put("dayOfMonth", dayOfMonth.coerceIn(1, 31))
            groupId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("groupId", it.take(64)) }
            sharedExpenseId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("sharedExpenseId", it.take(64)) }
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val actData = buildMap<String, Any> {
            put("ownerId", uid)
            put("icon", ActivityIconType.EXPENSE.wireKey)
            put("summary", "هزینه «$cleanTitle» ثبت شد")
            put("detail", "$categoryName · ${paymentMethod.label}")
            put("financialLabel", "− ${formatToman(amount)} تومان")
            put("status", ActivityStatus.DEBT.wireKey)
            put("categoryId", categoryId)
            put("expenseId", expId)
            put("monthKey", monthKey)
            put("createdAt", FieldValue.serverTimestamp())
        }

        val batch = db.batch()
        batch.set(expensesCol(uid).document(expId), expData)
        batch.set(activitiesCol(uid).document(actId), actData)
        commitBatchResilient(batch, OperationType.CREATE, path)
    }

    suspend fun updateExpense(
        expenseId: String,
        categoryId: String,
        title: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        dayOfMonth: Int,
        note: String?,
        groupId: String? = null,
        sharedExpenseId: String? = null
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/expenses/$expenseId"
        val updates = mutableMapOf<String, Any>(
            "categoryId" to categoryId,
            "title" to title.trim().take(80),
            "amount" to amount,
            "paymentMethod" to paymentMethod.wireKey,
            "expenseType" to expenseType.wireKey,
            "dayOfMonth" to dayOfMonth.coerceIn(1, 31),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val cleanNote = note?.trim()?.take(240)
        if (!cleanNote.isNullOrEmpty()) {
            updates["note"] = cleanNote
        } else {
            updates["note"] = FieldValue.delete()
        }
        val cleanGroupId = groupId?.trim()?.take(64)
        if (!cleanGroupId.isNullOrEmpty()) {
            updates["groupId"] = cleanGroupId
        } else {
            updates["groupId"] = FieldValue.delete()
        }
        val cleanSharedId = sharedExpenseId?.trim()?.take(64)
        if (!cleanSharedId.isNullOrEmpty()) {
            updates["sharedExpenseId"] = cleanSharedId
        } else {
            updates["sharedExpenseId"] = FieldValue.delete()
        }
        val batch = db.batch()
        batch.update(expensesCol(uid).document(expenseId), updates)
        commitBatchResilient(batch, OperationType.UPDATE, path)
    }

    suspend fun deleteExpense(
        expense: Expense,
        categoryName: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/expenses/${expense.id}"
        val actId = newDocId("act")
        val batch = db.batch()
        batch.delete(expensesCol(uid).document(expense.id))
        batch.set(
            activitiesCol(uid).document(actId),
            mapOf(
                "ownerId" to uid,
                "icon" to ActivityIconType.DELETE.wireKey,
                "summary" to "هزینه «${expense.title.take(60)}» حذف شد",
                "detail" to categoryName,
                "financialLabel" to "+ ${formatToman(expense.amount)} تومان",
                "status" to ActivityStatus.CREDIT.wireKey,
                "monthKey" to expense.monthKey,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    suspend fun copyPrevMonthRecurring(
        allExpenses: List<Expense>,
        activeMonth: String
    ): Result<Int> = runCatching {
        val uid = requireUserId()
        val prevMonth = shiftJalaliMonth(activeMonth, -1)
        val prevRecurring = allExpenses.filter {
            it.monthKey == prevMonth && it.expenseType == ExpenseType.RECURRING
        }
        val existingSignatures = allExpenses
            .filter { it.monthKey == activeMonth && it.expenseType == ExpenseType.RECURRING }
            .map { "${it.categoryId}|${it.title}|${it.amount}" }
            .toSet()

        val toCopy = prevRecurring.filterNot {
            "${it.categoryId}|${it.title}|${it.amount}" in existingSignatures
        }
        if (toCopy.isEmpty()) return@runCatching 0

        val batch = db.batch()
        toCopy.take(200).forEach { exp ->
            val expId = newDocId("exp")
            val data = buildMap<String, Any> {
                put("ownerId", uid)
                put("categoryId", exp.categoryId)
                put("monthKey", activeMonth)
                put("title", exp.title.take(80))
                put("amount", exp.amount)
                put("paymentMethod", exp.paymentMethod.wireKey)
                put("expenseType", ExpenseType.RECURRING.wireKey)
                exp.note?.takeIf { it.isNotEmpty() }?.let { put("note", it.take(240)) }
                put("dayOfMonth", exp.dayOfMonth.coerceIn(1, 31))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(expensesCol(uid).document(expId), data)
        }
        val actId = newDocId("act")
        batch.set(
            activitiesCol(uid).document(actId),
            mapOf(
                "ownerId" to uid,
                "icon" to ActivityIconType.BUDGET.wireKey,
                "summary" to "کپی ${toPersianDigits(toCopy.size)} هزینه ثابت از ${getMonthLabel(prevMonth)}",
                "detail" to "برای ${getMonthLabel(activeMonth)}",
                "monthKey" to activeMonth,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/expenses")
        }
        toCopy.size
    }

    suspend fun clearPersonalData(
        categoryIds: List<String>,
        expenseIds: List<String>,
        activityIds: List<String>
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val refs = buildList {
            categoryIds.forEach { add(categoriesCol(uid).document(it)) }
            expenseIds.forEach { add(expensesCol(uid).document(it)) }
            activityIds.forEach { add(activitiesCol(uid).document(it)) }
        }
        refs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            try {
                batch.commit().await()
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            }
        }
    }

    // ==================== SCHEDULED PAYMENT REMINDERS ====================

    suspend fun addReminder(
        title: String,
        amount: Long,
        categoryId: String?,
        scheduleType: ReminderScheduleType,
        dayOfMonth: Int,
        specificDate: String?,
        hour: Int,
        minute: Int,
        note: String?
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val remId = newDocId("rem")
        val path = "users/$uid/reminders/$remId"
        val cleanTitle = title.trim().take(80)
        val data = buildMap<String, Any> {
            put("ownerId", uid)
            put("title", cleanTitle)
            put("amount", amount.coerceAtLeast(0L))
            categoryId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("categoryId", it.take(64)) }
            put("scheduleType", scheduleType.wireKey)
            put("dayOfMonth", dayOfMonth.coerceIn(1, 31))
            if (scheduleType == ReminderScheduleType.SPECIFIC_DATE && !specificDate.isNullOrBlank()) {
                put("specificDate", specificDate.trim())
            }
            put("hour", hour.coerceIn(0, 23))
            put("minute", minute.coerceIn(0, 59))
            put("enabled", true)
            note?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note", it.take(200)) }
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        try {
            remindersCol(uid).document(remId).set(data).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun updateReminder(
        reminderId: String,
        title: String,
        amount: Long,
        categoryId: String?,
        scheduleType: ReminderScheduleType,
        dayOfMonth: Int,
        specificDate: String?,
        hour: Int,
        minute: Int,
        enabled: Boolean,
        note: String?
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/reminders/$reminderId"
        val updates = mutableMapOf<String, Any>(
            "title" to title.trim().take(80),
            "amount" to amount.coerceAtLeast(0L),
            "scheduleType" to scheduleType.wireKey,
            "dayOfMonth" to dayOfMonth.coerceIn(1, 31),
            "hour" to hour.coerceIn(0, 23),
            "minute" to minute.coerceIn(0, 59),
            "enabled" to enabled,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val cleanCat = categoryId?.trim()?.take(64)
        if (!cleanCat.isNullOrEmpty()) {
            updates["categoryId"] = cleanCat
        } else {
            updates["categoryId"] = FieldValue.delete()
        }
        if (scheduleType == ReminderScheduleType.SPECIFIC_DATE && !specificDate.isNullOrBlank()) {
            updates["specificDate"] = specificDate.trim()
        } else {
            updates["specificDate"] = FieldValue.delete()
        }
        val cleanNote = note?.trim()?.take(200)
        if (!cleanNote.isNullOrEmpty()) {
            updates["note"] = cleanNote
        } else {
            updates["note"] = FieldValue.delete()
        }
        try {
            remindersCol(uid).document(reminderId).update(updates).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun toggleReminderEnabled(reminderId: String, enabled: Boolean): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/reminders/$reminderId"
        try {
            remindersCol(uid).document(reminderId).update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun markReminderPaid(
        reminder: PaymentReminder,
        monthKey: String,
        logAsExpense: Boolean,
        targetCategoryId: String?,
        targetCategoryName: String?
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/reminders/${reminder.id}"
        val batch = db.batch()
        val remUpdates = mutableMapOf<String, Any>(
            "lastPaidMonth" to monthKey,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (reminder.scheduleType == ReminderScheduleType.SPECIFIC_DATE) {
            remUpdates["enabled"] = false
        }
        batch.update(remindersCol(uid).document(reminder.id), remUpdates)

        if (logAsExpense && reminder.amount > 0L && !targetCategoryId.isNullOrBlank()) {
            val expId = newDocId("exp")
            val actId = newDocId("act")
            val cleanTitle = reminder.title.trim().take(80)
            val expType = if (reminder.scheduleType == ReminderScheduleType.MONTHLY) {
                ExpenseType.RECURRING
            } else {
                ExpenseType.REGULAR
            }
            val expData = buildMap<String, Any> {
                put("ownerId", uid)
                put("categoryId", targetCategoryId)
                put("monthKey", monthKey)
                put("title", cleanTitle)
                put("amount", reminder.amount)
                put("paymentMethod", PaymentMethod.ONLINE.wireKey)
                put("expenseType", expType.wireKey)
                reminder.note?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note", it.take(240)) }
                put("dayOfMonth", getCurrentJalaliDay())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val actData = buildMap<String, Any> {
                put("ownerId", uid)
                put("icon", ActivityIconType.EXPENSE.wireKey)
                put("summary", "پرداخت یادآور «$cleanTitle» ثبت شد")
                put("detail", "${targetCategoryName ?: "دسته"} · از یادآور پرداخت")
                put("financialLabel", "− ${formatToman(reminder.amount)} تومان")
                put("status", ActivityStatus.DEBT.wireKey)
                put("categoryId", targetCategoryId)
                put("expenseId", expId)
                put("monthKey", monthKey)
                put("createdAt", FieldValue.serverTimestamp())
            }
            batch.set(expensesCol(uid).document(expId), expData)
            batch.set(activitiesCol(uid).document(actId), actData)
        }

        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/reminders/$reminderId"
        try {
            remindersCol(uid).document(reminderId).delete().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    suspend fun recordBankDeposit(
        bankName: String,
        reason: String,
        amount: Long,
        monthKey: String,
        addToMonthlyBudget: Boolean,
        currentMonthlyBudget: Long,
        note: String?
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val actId = newDocId("act")
        val path = "users/$uid/activities/$actId"
        val cleanReason = reason.trim().take(70)
        val cleanBank = bankName.trim().take(36).ifEmpty { "بانک" }
        val detailText = buildString {
            append("واریز پیامکی $cleanBank")
            note?.trim()?.takeIf { it.isNotEmpty() }?.let {
                append(" · ")
                append(it)
            }
        }.take(200)

        val actData = mapOf(
            "ownerId" to uid,
            "icon" to ActivityIconType.BUDGET.wireKey,
            "summary" to "واریز به $cleanBank: «$cleanReason»".take(120),
            "detail" to detailText,
            "financialLabel" to "+ ${formatToman(amount)} تومان".take(80),
            "status" to ActivityStatus.CREDIT.wireKey,
            "monthKey" to monthKey,
            "createdAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.set(activitiesCol(uid).document(actId), actData)
        if (addToMonthlyBudget && amount > 0L) {
            val newCap = (currentMonthlyBudget.coerceAtLeast(0L) + amount)
                .coerceAtMost(1_000_000_000_000L)
            batch.update(
                userDocRef(uid),
                mapOf(
                    "monthlyBudget" to newCap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        commitBatchResilient(batch, OperationType.CREATE, path)
    }

    suspend fun recordGroupDepositActivity(
        bankName: String,
        reason: String,
        groupName: String,
        amount: Long,
        monthKey: String,
        note: String?
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val actId = newDocId("act")
        val path = "users/$uid/activities/$actId"
        val cleanReason = reason.trim().take(70)
        val cleanBank = bankName.trim().take(36).ifEmpty { "بانک" }
        val detailText = buildString {
            append("درآمد گروه «$groupName» · واریز پیامکی $cleanBank")
            note?.trim()?.takeIf { it.isNotEmpty() }?.let {
                append(" · ")
                append(it)
            }
        }.take(200)

        val actData = mapOf(
            "ownerId" to uid,
            "icon" to ActivityIconType.BUDGET.wireKey,
            "summary" to "واریز به گروه «$groupName»: «$cleanReason»".take(120),
            "detail" to detailText,
            "financialLabel" to "+ ${formatToman(amount)} تومان".take(80),
            "status" to ActivityStatus.CREDIT.wireKey,
            "monthKey" to monthKey,
            "createdAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.set(activitiesCol(uid).document(actId), actData)
        commitBatchResilient(batch, OperationType.CREATE, path)
    }

    // ==================== SHARED GROUPS & INVITE LINKS ====================

    fun observeMyGroups(uid: String): Flow<List<SharedGroup>> {
        val path = "groups"
        return groupsCol()
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(SharedGroupDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }.sortedByDescending { it.createdAt }
            }
            .catch { e -> handleFirestoreError(e, OperationType.LIST, path) }
    }

    fun observeGroupMonthLedger(groupId: String, monthKey: String): Flow<GroupMonthLedger> {
        val path = "groups/$groupId/months/$monthKey"
        return groupMonthDocRef(groupId, monthKey)
            .snapshots()
            .map { snapshot ->
                parseGroupMonthLedger(
                    groupId = groupId,
                    monthKey = monthKey,
                    rawData = if (snapshot.exists()) snapshot.data else null
                )
            }
            .catch { e -> handleFirestoreError(e, OperationType.GET, path) }
    }

    suspend fun createSharedGroup(
        name: String,
        emoji: String,
        tone: CategoryTone,
        description: String?,
        activeMonth: String,
        creatorName: String,
        creatorAvatarId: Int,
        monthlyBudget: Long = 0L
    ): Result<SharedGroup> = runCatching {
        val uid = requireUserId()
        val groupId = newDocId("grp")
        val inviteCode = generateInviteCode()
        val cleanName = name.trim().take(50)
        val cleanEmoji = emoji.trim().take(12).ifEmpty { "🏡" }
        val cleanCreatorName = creatorName.trim().take(60).ifEmpty { "کاربر جغد" }
        val safeAvatar = creatorAvatarId.coerceIn(1, 9)
        val safeMonthlyBudget = monthlyBudget.coerceIn(0L, 10_000_000_000_000L)
        val validMonth = if (isValidMonthKey(activeMonth)) activeMonth else getCurrentJalaliMonthKey()

        val groupData = buildMap<String, Any> {
            put("name", cleanName)
            put("emoji", cleanEmoji)
            put("tone", tone.wireKey)
            description?.trim()?.takeIf { it.isNotEmpty() }?.let { put("description", it.take(140)) }
            put("ownerId", uid)
            put("inviteCode", inviteCode)
            put("memberUids", listOf(uid))
            put("memberNames", mapOf(uid to cleanCreatorName))
            put("memberAvatars", mapOf(uid to safeAvatar))
            put("latestMonthKey", validMonth)
            put("latestIncomeTotal", 0L)
            put("latestExpenseTotal", 0L)
            put("monthlyBudget", safeMonthlyBudget)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val inviteData = mapOf(
            "groupId" to groupId,
            "groupName" to cleanName,
            "emoji" to cleanEmoji,
            "ownerId" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.set(groupsCol().document(groupId), groupData)
        batch.set(groupInvitesCol().document(inviteCode), inviteData)
        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "groups/$groupId")
        }

        SharedGroup(
            id = groupId,
            name = cleanName,
            emoji = cleanEmoji,
            tone = tone,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            ownerId = uid,
            inviteCode = inviteCode,
            memberUids = listOf(uid),
            memberNames = mapOf(uid to cleanCreatorName),
            memberAvatars = mapOf(uid to safeAvatar),
            latestMonthKey = validMonth,
            latestIncomeTotal = 0L,
            latestExpenseTotal = 0L,
            monthlyBudget = safeMonthlyBudget,
            createdAt = ""
        )
    }

    suspend fun lookupGroupInvite(inviteCode: String): Result<GroupInvitePreview?> = runCatching {
        requireUserId()
        val normalized = inviteCode.trim().uppercase()
        val path = "groupInvites/$normalized"
        val snap = try {
            groupInvitesCol().document(normalized).get().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
        }
        if (!snap.exists()) return@runCatching null
        snap.toObject(GroupInviteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomain()
    }

    /**
     * Joins a group using a validated invite code.
     * Returns Pair(groupId, alreadyMember).
     */
    suspend fun joinGroupByInviteCode(
        inviteCode: String,
        memberName: String,
        memberAvatarId: Int,
        currentGroupIds: Set<String>
    ): Result<Pair<String, Boolean>> = runCatching {
        val uid = requireUserId()
        val normalized = inviteCode.trim().uppercase()
        val inviteSnap = try {
            groupInvitesCol().document(normalized).get().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "groupInvites/$normalized")
        }

        val invite = inviteSnap.toObject(GroupInviteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: throw IllegalArgumentException("کد عضویت معتبر نیست یا گروه حذف شده است.")

        if (invite.groupId in currentGroupIds) {
            return@runCatching invite.groupId to true
        }

        val cleanName = memberName.trim().take(60).ifEmpty { "کاربر جغد" }
        val safeAvatar = memberAvatarId.coerceIn(1, 9)
        val groupPath = "groups/${invite.groupId}"

        try {
            groupsCol().document(invite.groupId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "memberNames.$uid" to cleanName,
                    "memberAvatars.$uid" to safeAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, groupPath)
        }

        invite.groupId to false
    }

    suspend fun updateSharedGroupInfo(
        group: SharedGroup,
        name: String,
        emoji: String,
        tone: CategoryTone,
        description: String?,
        monthlyBudget: Long = group.monthlyBudget
    ): Result<Unit> = runCatching {
        requireUserId()
        val cleanName = name.trim().take(50)
        val cleanEmoji = emoji.trim().take(12).ifEmpty { "🏡" }
        val safeMonthlyBudget = monthlyBudget.coerceIn(0L, 10_000_000_000_000L)
        val updates = mutableMapOf<String, Any>(
            "name" to cleanName,
            "emoji" to cleanEmoji,
            "tone" to tone.wireKey,
            "monthlyBudget" to safeMonthlyBudget,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val cleanDesc = description?.trim()?.take(140)
        if (!cleanDesc.isNullOrEmpty()) {
            updates["description"] = cleanDesc
        } else {
            updates["description"] = FieldValue.delete()
        }

        val batch = db.batch()
        batch.update(groupsCol().document(group.id), updates)
        batch.update(
            groupInvitesCol().document(group.inviteCode),
            mapOf(
                "groupName" to cleanName,
                "emoji" to cleanEmoji
            )
        )
        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "groups/${group.id}")
        }
    }

    suspend fun updateSharedGroupMonthlyBudget(
        groupId: String,
        monthlyBudget: Long
    ): Result<Unit> = runCatching {
        requireUserId()
        val safeCap = monthlyBudget.coerceIn(0L, 10_000_000_000_000L)
        val path = "groups/$groupId"
        try {
            groupsCol().document(groupId).update(
                mapOf(
                    "monthlyBudget" to safeCap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun transferGroupOwnership(
        group: SharedGroup,
        newOwnerUid: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(uid == group.ownerId) { "فقط مدیر فعلی گروه می‌تواند مدیریت را منتقل کند." }
        require(newOwnerUid != uid) { "شما هم‌اکنون مدیر این گروه هستید." }
        require(newOwnerUid in group.memberUids) { "کاربر انتخاب‌شده عضو این گروه نیست." }

        val path = "groups/${group.id}"
        val batch = db.batch()
        batch.update(
            groupsCol().document(group.id),
            mapOf(
                "ownerId" to newOwnerUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            groupInvitesCol().document(group.inviteCode),
            mapOf("ownerId" to newOwnerUid)
        )
        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun leaveSharedGroup(groupId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val path = "groups/$groupId"
        try {
            groupsCol().document(groupId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(uid),
                    "memberNames.$uid" to FieldValue.delete(),
                    "memberAvatars.$uid" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun deleteSharedGroup(group: SharedGroup, activeMonth: String): Result<Unit> = runCatching {
        requireUserId()
        val path = "groups/${group.id}"
        // Delete active month ledger if it exists (ignore if absent)
        runCatching {
            groupMonthDocRef(group.id, activeMonth).delete().await()
        }
        val batch = db.batch()
        batch.delete(groupInvitesCol().document(group.inviteCode))
        batch.delete(groupsCol().document(group.id))
        try {
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    private fun buildLedgerWritePayload(
        groupId: String,
        monthKey: String,
        ledger: GroupMonthLedger
    ): Pair<Map<String, Any>, Map<String, Any>> {
        val incomesMap = ledger.incomes.associate { it.id to it.toLedgerEntryMap() }
        val expensesMap = ledger.expenses.associate { it.id to it.toLedgerEntryMap() }
        val monthPayload = mapOf(
            "groupId" to groupId,
            "monthKey" to monthKey,
            "incomes" to incomesMap,
            "expenses" to expensesMap,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val groupUpdates = mapOf(
            "latestMonthKey" to monthKey,
            "latestIncomeTotal" to ledger.totalIncome,
            "latestExpenseTotal" to ledger.totalExpense,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return monthPayload to groupUpdates
    }

    private suspend fun mutateGroupMonthLedgerResilient(
        groupId: String,
        monthKey: String,
        operation: OperationType,
        requireExisting: Boolean = false,
        transform: (GroupMonthLedger) -> GroupMonthLedger
    ) {
        val monthRef = groupMonthDocRef(groupId, monthKey)
        val groupRef = groupsCol().document(groupId)
        val path = "groups/$groupId/months/$monthKey"

        var needsOfflineBatchFallback = false
        try {
            val completed = withTimeoutOrNull(4_000L) {
                db.runTransaction { tx ->
                    val snap = tx.get(monthRef)
                    if (requireExisting && !snap.exists()) return@runTransaction
                    val current = parseGroupMonthLedger(
                        groupId = groupId,
                        monthKey = monthKey,
                        rawData = if (snap.exists()) snap.data else null
                    )
                    val updated = transform(current)
                    val (monthPayload, groupUpdates) = buildLedgerWritePayload(groupId, monthKey, updated)
                    tx.set(monthRef, monthPayload)
                    tx.update(groupRef, groupUpdates)
                }.await()
                true
            }
            if (completed == null) {
                needsOfflineBatchFallback = true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                FirebaseFirestoreException.Code.ABORTED -> {
                    needsOfflineBatchFallback = true
                }
                else -> handleFirestoreError(e, operation, path)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, operation, path)
        }

        if (needsOfflineBatchFallback) {
            val cachedSnap = runCatching { monthRef.get(Source.CACHE).await() }.getOrNull()
            if (requireExisting && (cachedSnap == null || !cachedSnap.exists())) {
                return
            }
            val current = parseGroupMonthLedger(
                groupId = groupId,
                monthKey = monthKey,
                rawData = if (cachedSnap != null && cachedSnap.exists()) cachedSnap.data else null
            )
            val updated = transform(current)
            val (monthPayload, groupUpdates) = buildLedgerWritePayload(groupId, monthKey, updated)
            val batch = db.batch()
            batch.set(monthRef, monthPayload)
            batch.update(groupRef, groupUpdates)
            commitBatchResilient(batch, operation, path)
        }
    }

    suspend fun saveSharedIncome(
        groupId: String,
        monthKey: String,
        income: SharedIncome
    ): Result<Unit> = runCatching {
        requireUserId()
        val entryId = income.id.ifBlank { newDocId("inc") }
        val normalized = income.copy(id = entryId)
        mutateGroupMonthLedgerResilient(
            groupId = groupId,
            monthKey = monthKey,
            operation = OperationType.WRITE
        ) { current ->
            val updatedIncomes = current.incomes.filterNot { it.id == entryId } + normalized
            current.copy(incomes = updatedIncomes)
        }
    }

    suspend fun deleteSharedIncome(
        groupId: String,
        monthKey: String,
        incomeId: String
    ): Result<Unit> = runCatching {
        requireUserId()
        mutateGroupMonthLedgerResilient(
            groupId = groupId,
            monthKey = monthKey,
            operation = OperationType.DELETE,
            requireExisting = true
        ) { current ->
            current.copy(incomes = current.incomes.filterNot { it.id == incomeId })
        }
    }

    suspend fun saveSharedExpense(
        groupId: String,
        monthKey: String,
        expense: SharedExpense
    ): Result<Unit> = runCatching {
        requireUserId()
        val entryId = expense.id.ifBlank { newDocId("gexp") }
        val normalized = expense.copy(id = entryId)
        mutateGroupMonthLedgerResilient(
            groupId = groupId,
            monthKey = monthKey,
            operation = OperationType.WRITE
        ) { current ->
            val updatedExpenses = current.expenses.filterNot { it.id == entryId } + normalized
            current.copy(expenses = updatedExpenses)
        }
    }

    suspend fun deleteSharedExpense(
        groupId: String,
        monthKey: String,
        expenseId: String
    ): Result<Unit> = runCatching {
        requireUserId()
        mutateGroupMonthLedgerResilient(
            groupId = groupId,
            monthKey = monthKey,
            operation = OperationType.DELETE,
            requireExisting = true
        ) { current ->
            current.copy(expenses = current.expenses.filterNot { it.id == expenseId })
        }
    }
}
