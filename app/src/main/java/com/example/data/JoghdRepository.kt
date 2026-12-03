package com.example.data

import com.example.data.local.ActivityEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.JoghdDao
import com.example.data.local.UserEntity
import com.example.model.ActivityIconType
import com.example.model.ActivityItem
import com.example.model.ActivityStatus
import com.example.model.BackupCategoryDto
import com.example.model.BackupExpenseDto
import com.example.model.BackupPayload
import com.example.model.Category
import com.example.model.CategoryTone
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.PaymentMethod
import com.example.model.UserProfile
import com.example.model.WorkspaceState
import com.example.util.MAX_SAFE_AMOUNT
import com.example.util.PasswordHasher
import com.example.util.formatToman
import com.example.util.getCurrentJalaliMonthKey
import com.example.util.getMonthLabel
import com.example.util.isValidLuhnCard
import com.example.util.isValidMonthKey
import com.example.util.normalizeCardNumber
import com.example.util.normalizeUsername
import com.example.util.nowIsoTimestamp
import com.example.util.validatePassword
import com.example.util.validateUsername
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

sealed class RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>()
    data class Error(val message: String) : RepoResult<Nothing>()
}

class JoghdRepository(private val dao: JoghdDao) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeWorkspace(userId: String): Flow<WorkspaceState?> {
        return combine(
            dao.observeUser(userId),
            dao.observeCategories(userId),
            dao.observeExpenses(userId),
            dao.observeActivities(userId)
        ) { user, categories, expenses, activities ->
            if (user == null) {
                null
            } else {
                WorkspaceState(
                    profile = UserProfile(
                        name = user.name,
                        username = user.username,
                        avatarId = user.avatarId,
                        card = user.card,
                        monthlyBudget = user.monthlyBudget,
                        pushEnabled = user.pushEnabled
                    ),
                    activeMonth = user.activeMonth,
                    dismissedReminderIds = user.dismissedReminderIdsCsv
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
                    categories = categories.map { it.toDomain() },
                    expenses = expenses.map { it.toDomain() },
                    activities = activities.map { it.toDomain() }
                )
            }
        }
    }

    suspend fun registerUser(
        rawUsername: String,
        password: String,
        rawDisplayName: String
    ): RepoResult<Pair<String, String>> = withContext(Dispatchers.IO) {
        val displayName = rawDisplayName.trim()
        if (displayName.length < 2 || displayName.length > 60) {
            return@withContext RepoResult.Error("نام نمایشی باید بین ۲ تا ۶۰ کاراکتر باشد.")
        }
        val (userOk, userErr) = validateUsername(rawUsername)
        if (!userOk) {
            return@withContext RepoResult.Error(userErr ?: "نام کاربری معتبر نیست.")
        }
        val (passOk, passErr) = validatePassword(password)
        if (!passOk) {
            return@withContext RepoResult.Error(passErr ?: "رمز عبور معتبر نیست.")
        }
        val username = normalizeUsername(rawUsername)
        if (dao.findUserByUsername(username) != null) {
            return@withContext RepoResult.Error("این نام کاربری قبلاً ثبت شده؛ نام کاربری دیگری انتخاب کن.")
        }

        val hashRecord = PasswordHasher.hashPassword(password)
        val userId = "usr_${UUID.randomUUID()}"
        val entity = UserEntity(
            id = userId,
            username = username,
            passwordSalt = hashRecord.salt,
            passwordHash = hashRecord.hash,
            name = displayName,
            avatarId = 1,
            card = "",
            monthlyBudget = 0L,
            pushEnabled = true,
            activeMonth = getCurrentJalaliMonthKey(),
            dismissedReminderIdsCsv = "",
            createdAt = nowIsoTimestamp()
        )
        dao.insertUser(entity)
        RepoResult.Success(userId to displayName)
    }

    suspend fun loginUser(
        rawUsername: String,
        password: String
    ): RepoResult<Pair<String, String>> = withContext(Dispatchers.IO) {
        if (rawUsername.trim().isEmpty() || password.isEmpty()) {
            return@withContext RepoResult.Error("نام کاربری و رمز عبور را وارد کن.")
        }
        val username = normalizeUsername(rawUsername)
        val user = dao.findUserByUsername(username)
            ?: return@withContext RepoResult.Error("نام کاربری یا رمز عبور اشتباه است.")
        val valid = PasswordHasher.verifyPassword(password, user.passwordSalt, user.passwordHash)
        if (!valid) {
            return@withContext RepoResult.Error("نام کاربری یا رمز عبور اشتباه است.")
        }
        RepoResult.Success(user.id to user.name)
    }

    suspend fun changePassword(
        userId: String,
        currentPassword: String,
        newPassword: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        if (currentPassword.isEmpty()) {
            return@withContext RepoResult.Error("رمز عبور فعلی را وارد کن.")
        }
        val (passOk, passErr) = validatePassword(newPassword)
        if (!passOk) {
            return@withContext RepoResult.Error(passErr ?: "رمز عبور معتبر نیست.")
        }
        val user = dao.findUserById(userId)
            ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
        if (!PasswordHasher.verifyPassword(currentPassword, user.passwordSalt, user.passwordHash)) {
            return@withContext RepoResult.Error("رمز عبور فعلی نادرست است.")
        }
        val newHash = PasswordHasher.hashPassword(newPassword)
        dao.updateUser(user.copy(passwordSalt = newHash.salt, passwordHash = newHash.hash))
        RepoResult.Success(Unit)
    }

    suspend fun setActiveMonth(userId: String, activeMonth: String): RepoResult<Unit> =
        withContext(Dispatchers.IO) {
            if (!isValidMonthKey(activeMonth)) {
                return@withContext RepoResult.Error("فرمت ماه نامعتبر است.")
            }
            val user = dao.findUserById(userId)
                ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
            dao.updateUser(user.copy(activeMonth = activeMonth))
            RepoResult.Success(Unit)
        }

    suspend fun updateProfile(userId: String, updated: UserProfile): RepoResult<Unit> =
        withContext(Dispatchers.IO) {
            val name = updated.name.trim()
            if (name.isEmpty() || name.length > 60) {
                return@withContext RepoResult.Error("نام نمایشی باید بین ۱ تا ۶۰ کاراکتر باشد.")
            }
            if (updated.avatarId !in 1..9) {
                return@withContext RepoResult.Error("آواتار انتخاب‌شده معتبر نیست.")
            }
            if (updated.monthlyBudget < 0L || updated.monthlyBudget > MAX_SAFE_AMOUNT) {
                return@withContext RepoResult.Error("مبلغ بودجه ماهانه معتبر نیست.")
            }
            val card = normalizeCardNumber(updated.card)
            if (card.isNotEmpty() && (card.length != 16 || !isValidLuhnCard(card))) {
                return@withContext RepoResult.Error("شماره کارت ۱۶ رقمی معتبر نیست.")
            }
            val user = dao.findUserById(userId)
                ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
            val budgetChanged = user.monthlyBudget != updated.monthlyBudget
            dao.updateUser(
                user.copy(
                    name = name,
                    avatarId = updated.avatarId,
                    card = card,
                    monthlyBudget = updated.monthlyBudget,
                    pushEnabled = updated.pushEnabled
                )
            )
            if (budgetChanged) {
                dao.insertActivity(
                    ActivityEntity(
                        id = "act-${UUID.randomUUID()}",
                        userId = userId,
                        icon = ActivityIconType.BUDGET.wireKey,
                        summary = "سقف بودجه ماهانه ${getMonthLabel(user.activeMonth)} تنظیم شد",
                        detail = "سقف بودجه کل ماه: ${formatToman(updated.monthlyBudget)} تومان",
                        financialLabel = "${formatToman(updated.monthlyBudget)} تومان",
                        status = ActivityStatus.CREDIT.wireKey,
                        categoryId = null,
                        expenseId = null,
                        monthKey = user.activeMonth,
                        createdAt = nowIsoTimestamp()
                    )
                )
            }
            RepoResult.Success(Unit)
        }

    suspend fun createCategory(
        userId: String,
        rawName: String,
        rawEmoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        rawDescription: String
    ): RepoResult<Category> = withContext(Dispatchers.IO) {
        val name = rawName.trim()
        if (name.isEmpty() || name.length > 60) {
            return@withContext RepoResult.Error("نام دسته باید بین ۱ تا ۶۰ کاراکتر باشد.")
        }
        if (monthlyBudget < 0L || monthlyBudget > MAX_SAFE_AMOUNT) {
            return@withContext RepoResult.Error("بودجه ماهانه دسته معتبر نیست.")
        }
        val user = dao.findUserById(userId)
            ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
        val emoji = rawEmoji.trim().take(8).ifEmpty { "🏠" }
        val description = rawDescription.trim().take(200).ifEmpty { null }
        val nowIso = nowIsoTimestamp()
        val entity = CategoryEntity(
            id = "cat-${UUID.randomUUID()}",
            userId = userId,
            name = name,
            emoji = emoji,
            tone = tone.wireKey,
            monthlyBudget = monthlyBudget,
            description = description,
            createdAt = nowIso
        )
        dao.insertCategory(entity)
        dao.insertActivity(
            ActivityEntity(
                id = "act-${UUID.randomUUID()}",
                userId = userId,
                icon = ActivityIconType.CATEGORY.wireKey,
                summary = "دسته جدید «$name» ساخته شد",
                detail = "سقف بودجه ماهانه: ${formatToman(monthlyBudget)} تومان",
                financialLabel = "${formatToman(monthlyBudget)} تومان",
                status = ActivityStatus.CREDIT.wireKey,
                categoryId = entity.id,
                expenseId = null,
                monthKey = user.activeMonth,
                createdAt = nowIso
            )
        )
        RepoResult.Success(entity.toDomain())
    }

    suspend fun updateCategory(
        userId: String,
        categoryId: String,
        rawName: String,
        rawEmoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        rawDescription: String
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val name = rawName.trim()
        if (name.isEmpty() || name.length > 60) {
            return@withContext RepoResult.Error("نام دسته معتبر نیست.")
        }
        if (monthlyBudget < 0L || monthlyBudget > MAX_SAFE_AMOUNT) {
            return@withContext RepoResult.Error("بودجه ماهانه دسته معتبر نیست.")
        }
        val user = dao.findUserById(userId)
            ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
        val existing = dao.getCategoryById(categoryId, userId)
            ?: return@withContext RepoResult.Error("دسته مورد نظر یافت نشد.")
        val emoji = rawEmoji.trim().take(8).ifEmpty { existing.emoji }
        val description = rawDescription.trim().take(200).ifEmpty { null }
        dao.updateCategory(
            existing.copy(
                name = name,
                emoji = emoji,
                tone = tone.wireKey,
                monthlyBudget = monthlyBudget,
                description = description
            )
        )
        dao.insertActivity(
            ActivityEntity(
                id = "act-${UUID.randomUUID()}",
                userId = userId,
                icon = ActivityIconType.BUDGET.wireKey,
                summary = "بودجه دسته «$name» به‌روزرسانی شد",
                detail = "سقف جدید ماهانه: ${formatToman(monthlyBudget)} تومان",
                financialLabel = null,
                status = null,
                categoryId = categoryId,
                expenseId = null,
                monthKey = user.activeMonth,
                createdAt = nowIsoTimestamp()
            )
        )
        RepoResult.Success(Unit)
    }

    suspend fun deleteCategory(userId: String, categoryId: String): RepoResult<Unit> =
        withContext(Dispatchers.IO) {
            val user = dao.findUserById(userId)
                ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
            val target = dao.getCategoryById(categoryId, userId)
                ?: return@withContext RepoResult.Error("دسته مورد نظر یافت نشد.")
            dao.deleteExpensesByCategory(categoryId, userId)
            dao.deleteCategory(categoryId, userId)
            dao.insertActivity(
                ActivityEntity(
                    id = "act-${UUID.randomUUID()}",
                    userId = userId,
                    icon = ActivityIconType.DELETE.wireKey,
                    summary = "دسته «${target.name}» حذف شد",
                    detail = "تمام مخارج مرتبط با این دسته پاک شدند",
                    financialLabel = null,
                    status = null,
                    categoryId = null,
                    expenseId = null,
                    monthKey = user.activeMonth,
                    createdAt = nowIsoTimestamp()
                )
            )
            RepoResult.Success(Unit)
        }

    suspend fun createExpense(
        userId: String,
        categoryId: String,
        monthKey: String,
        rawTitle: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        rawNote: String,
        dayOfMonth: Int
    ): RepoResult<String> = withContext(Dispatchers.IO) {
        val title = rawTitle.trim()
        if (title.isEmpty() || title.length > 120) {
            return@withContext RepoResult.Error("عنوان خرج باید بین ۱ تا ۱۲۰ کاراکتر باشد.")
        }
        if (amount <= 0L || amount > MAX_SAFE_AMOUNT) {
            return@withContext RepoResult.Error("مبلغ خرج باید عدد صحیح بزرگ‌تر از صفر باشد.")
        }
        if (dayOfMonth !in 1..31) {
            return@withContext RepoResult.Error("روز ماه معتبر نیست.")
        }
        val user = dao.findUserById(userId)
            ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
        val category = dao.getCategoryById(categoryId, userId)
            ?: return@withContext RepoResult.Error("دسته‌بندی انتخاب‌شده معتبر نیست.")

        val resolvedMonth = if (isValidMonthKey(monthKey)) monthKey else user.activeMonth
        val nowIso = nowIsoTimestamp()
        val expenseId = "exp-${UUID.randomUUID()}"
        dao.insertExpense(
            ExpenseEntity(
                id = expenseId,
                userId = userId,
                categoryId = categoryId,
                monthKey = resolvedMonth,
                title = title,
                amount = amount,
                paymentMethod = paymentMethod.wireKey,
                expenseType = expenseType.wireKey,
                note = rawNote.trim().take(200).ifEmpty { null },
                dayOfMonth = dayOfMonth,
                createdAt = nowIso
            )
        )
        dao.insertActivity(
            ActivityEntity(
                id = "act-${UUID.randomUUID()}",
                userId = userId,
                icon = ActivityIconType.EXPENSE.wireKey,
                summary = "خرج جدید ثبت شد",
                detail = "$title · ${paymentMethod.label}",
                financialLabel = "−${formatToman(amount)} تومان",
                status = ActivityStatus.DEBT.wireKey,
                categoryId = categoryId,
                expenseId = expenseId,
                monthKey = resolvedMonth,
                createdAt = nowIso
            )
        )
        RepoResult.Success(category.name)
    }

    suspend fun updateExpense(
        userId: String,
        expenseId: String,
        categoryId: String,
        rawTitle: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        rawNote: String,
        dayOfMonth: Int
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val title = rawTitle.trim()
        if (title.isEmpty() || title.length > 120) {
            return@withContext RepoResult.Error("عنوان خرج معتبر نیست.")
        }
        if (amount <= 0L || amount > MAX_SAFE_AMOUNT) {
            return@withContext RepoResult.Error("مبلغ خرج معتبر نیست.")
        }
        if (dayOfMonth !in 1..31) {
            return@withContext RepoResult.Error("روز ماه معتبر نیست.")
        }
        val existing = dao.getExpenseById(expenseId, userId)
            ?: return@withContext RepoResult.Error("خرج مورد نظر یافت نشد.")
        dao.getCategoryById(categoryId, userId)
            ?: return@withContext RepoResult.Error("دسته‌بندی انتخاب‌شده معتبر نیست.")

        val nowIso = nowIsoTimestamp()
        dao.updateExpense(
            existing.copy(
                categoryId = categoryId,
                title = title,
                amount = amount,
                paymentMethod = paymentMethod.wireKey,
                expenseType = expenseType.wireKey,
                note = rawNote.trim().take(200).ifEmpty { null },
                dayOfMonth = dayOfMonth
            )
        )
        dao.insertActivity(
            ActivityEntity(
                id = "act-${UUID.randomUUID()}",
                userId = userId,
                icon = ActivityIconType.EXPENSE.wireKey,
                summary = "خرج ویرایش شد",
                detail = "$title · ${paymentMethod.label}",
                financialLabel = "−${formatToman(amount)} تومان",
                status = ActivityStatus.DEBT.wireKey,
                categoryId = categoryId,
                expenseId = expenseId,
                monthKey = existing.monthKey,
                createdAt = nowIso
            )
        )
        RepoResult.Success(Unit)
    }

    suspend fun deleteExpense(userId: String, expenseId: String): RepoResult<Unit> =
        withContext(Dispatchers.IO) {
            val target = dao.getExpenseById(expenseId, userId)
                ?: return@withContext RepoResult.Error("خرج مورد نظر یافت نشد.")
            dao.deleteExpense(expenseId, userId)
            dao.clearExpenseReferenceInActivities(expenseId, userId)
            dao.insertActivity(
                ActivityEntity(
                    id = "act-${UUID.randomUUID()}",
                    userId = userId,
                    icon = ActivityIconType.DELETE.wireKey,
                    summary = "یک خرج حذف شد",
                    detail = target.title,
                    financialLabel = "${formatToman(target.amount)} تومان",
                    status = ActivityStatus.NEUTRAL.wireKey,
                    categoryId = target.categoryId,
                    expenseId = null,
                    monthKey = target.monthKey,
                    createdAt = nowIsoTimestamp()
                )
            )
            RepoResult.Success(Unit)
        }

    suspend fun copyRecurringExpenses(
        userId: String,
        sourceMonth: String,
        targetMonth: String
    ): RepoResult<Int> = withContext(Dispatchers.IO) {
        if (!isValidMonthKey(sourceMonth) || !isValidMonthKey(targetMonth)) {
            return@withContext RepoResult.Error("ماه مبدا یا مقصد معتبر نیست.")
        }
        val allExpenses = dao.getExpenses(userId)
        val recurring = allExpenses.filter {
            it.monthKey == sourceMonth && it.expenseType == ExpenseType.RECURRING.wireKey
        }
        if (recurring.isEmpty()) {
            return@withContext RepoResult.Error("در ماه قبل هیچ هزینه ثابت ماهانه‌ای ثبت نشده است.")
        }
        val nowIso = nowIsoTimestamp()
        val cloned = recurring.map { exp ->
            exp.copy(
                id = "exp-${UUID.randomUUID()}",
                monthKey = targetMonth,
                createdAt = nowIso
            )
        }
        dao.insertExpenses(cloned)
        dao.insertActivity(
            ActivityEntity(
                id = "act-${UUID.randomUUID()}",
                userId = userId,
                icon = ActivityIconType.BUDGET.wireKey,
                summary = "مخارج ثابت ماه قبل کپی شدند",
                detail = "${cloned.size} مورد هزینه ثابت به ${getMonthLabel(targetMonth)} منتقل شد",
                financialLabel = null,
                status = null,
                categoryId = null,
                expenseId = null,
                monthKey = targetMonth,
                createdAt = nowIso
            )
        )
        RepoResult.Success(cloned.size)
    }

    suspend fun dismissReminder(userId: String, reminderId: String): RepoResult<Unit> =
        withContext(Dispatchers.IO) {
            val clean = reminderId.trim().take(64)
            if (clean.isEmpty()) return@withContext RepoResult.Error("شناسه یادآور معتبر نیست.")
            val user = dao.findUserById(userId)
                ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
            val existing = user.dismissedReminderIdsCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            existing.add(clean)
            dao.updateUser(user.copy(dismissedReminderIdsCsv = existing.joinToString(",")))
            RepoResult.Success(Unit)
        }

    fun exportBackupJson(workspace: WorkspaceState): String {
        val payload = BackupPayload(
            exportedAt = nowIsoTimestamp(),
            monthlyBudget = workspace.profile.monthlyBudget,
            categories = workspace.categories.map {
                BackupCategoryDto(
                    id = it.id,
                    name = it.name,
                    emoji = it.emoji,
                    tone = it.tone.wireKey,
                    monthlyBudget = it.monthlyBudget,
                    description = it.description,
                    createdAt = it.createdAt
                )
            },
            expenses = workspace.expenses.map {
                BackupExpenseDto(
                    id = it.id,
                    categoryId = it.categoryId,
                    monthKey = it.monthKey,
                    title = it.title,
                    amount = it.amount,
                    paymentMethod = it.paymentMethod.wireKey,
                    expenseType = it.expenseType.wireKey,
                    dayOfMonth = it.dayOfMonth,
                    note = it.note,
                    createdAt = it.createdAt
                )
            }
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(userId: String, fileContent: String): RepoResult<Unit> =
        withContext(Dispatchers.IO) {
            val user = dao.findUserById(userId)
                ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
            val parsed = try {
                json.decodeFromString<BackupPayload>(fileContent)
            } catch (_: Exception) {
                return@withContext RepoResult.Error("فرمت فایل پشتیبان معتبر نیست.")
            }
            if (parsed.categories.size > 100 || parsed.expenses.size > 5000) {
                return@withContext RepoResult.Error("ساختار فایل پشتیبان معتبر نیست.")
            }

            val nowIso = nowIsoTimestamp()
            val sanitizedCategories = mutableListOf<CategoryEntity>()
            val categoryIdSet = mutableSetOf<String>()
            for (c in parsed.categories) {
                val name = c.name.trim().take(60)
                if (name.isEmpty()) continue
                val id = c.id?.trim()?.take(80)?.ifEmpty { null } ?: "cat-${UUID.randomUUID()}"
                val emoji = c.emoji?.trim()?.take(8)?.ifEmpty { null } ?: "🏠"
                val tone = CategoryTone.fromWire(c.tone).wireKey
                val budget = c.monthlyBudget.coerceIn(0L, MAX_SAFE_AMOUNT)
                val desc = c.description?.trim()?.take(200)?.ifEmpty { null }
                val created = c.createdAt?.ifBlank { nowIso } ?: nowIso
                sanitizedCategories.add(
                    CategoryEntity(
                        id = id,
                        userId = userId,
                        name = name,
                        emoji = emoji,
                        tone = tone,
                        monthlyBudget = budget,
                        description = desc,
                        createdAt = created
                    )
                )
                categoryIdSet.add(id)
            }

            val sanitizedExpenses = mutableListOf<ExpenseEntity>()
            for (e in parsed.expenses) {
                if (e.categoryId !in categoryIdSet) continue
                val title = e.title.trim().take(120)
                if (title.isEmpty() || e.amount <= 0L || e.amount > MAX_SAFE_AMOUNT) continue
                if (!isValidMonthKey(e.monthKey)) continue
                val id = e.id?.trim()?.take(80)?.ifEmpty { null } ?: "exp-${UUID.randomUUID()}"
                val method = PaymentMethod.fromWire(e.paymentMethod).wireKey
                val expType = ExpenseType.fromWire(e.expenseType).wireKey
                val day = e.dayOfMonth.coerceIn(1, 31)
                val note = e.note?.trim()?.take(200)?.ifEmpty { null }
                val created = e.createdAt?.ifBlank { nowIso } ?: nowIso
                sanitizedExpenses.add(
                    ExpenseEntity(
                        id = id,
                        userId = userId,
                        categoryId = e.categoryId,
                        monthKey = e.monthKey,
                        title = title,
                        amount = e.amount,
                        paymentMethod = method,
                        expenseType = expType,
                        note = note,
                        dayOfMonth = day,
                        createdAt = created
                    )
                )
            }

            val nextBudget = parsed.monthlyBudget
                ?.takeIf { it in 0L..MAX_SAFE_AMOUNT }
                ?: user.monthlyBudget

            val activity = ActivityEntity(
                id = "act-${UUID.randomUUID()}",
                userId = userId,
                icon = ActivityIconType.BUDGET.wireKey,
                summary = "بازیابی فایل پشتیبان انجام شد",
                detail = "${sanitizedCategories.size} دسته و ${sanitizedExpenses.size} خرج بازیابی شد",
                financialLabel = null,
                status = null,
                categoryId = null,
                expenseId = null,
                monthKey = user.activeMonth,
                createdAt = nowIso
            )
            dao.replaceBackupData(
                user = user.copy(monthlyBudget = nextBudget),
                categories = sanitizedCategories,
                expenses = sanitizedExpenses,
                activity = activity
            )
            RepoResult.Success(Unit)
        }

    suspend fun clearAllData(userId: String): RepoResult<Unit> = withContext(Dispatchers.IO) {
        val user = dao.findUserById(userId)
            ?: return@withContext RepoResult.Error("اطلاعات کاربری یافت نشد.")
        dao.clearUserFinancialData(
            user.copy(
                monthlyBudget = 0L,
                card = "",
                dismissedReminderIdsCsv = ""
            )
        )
        RepoResult.Success(Unit)
    }

    private fun CategoryEntity.toDomain(): Category = Category(
        id = id,
        name = name,
        emoji = emoji,
        tone = CategoryTone.fromWire(tone),
        monthlyBudget = monthlyBudget,
        description = description,
        createdAt = createdAt
    )

    private fun ExpenseEntity.toDomain(): Expense = Expense(
        id = id,
        categoryId = categoryId,
        monthKey = monthKey,
        title = title,
        amount = amount,
        paymentMethod = PaymentMethod.fromWire(paymentMethod),
        expenseType = ExpenseType.fromWire(expenseType),
        note = note,
        dayOfMonth = dayOfMonth,
        createdAt = createdAt
    )

    private fun ActivityEntity.toDomain(): ActivityItem = ActivityItem(
        id = id,
        icon = ActivityIconType.fromWire(icon),
        summary = summary,
        detail = detail,
        financialLabel = financialLabel,
        status = ActivityStatus.fromWire(status),
        categoryId = categoryId,
        expenseId = expenseId,
        monthKey = monthKey,
        createdAt = createdAt
    )
}
