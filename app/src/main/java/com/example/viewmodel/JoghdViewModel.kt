package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreRepository
import com.example.model.BackupCategoryDto
import com.example.model.BackupExpenseDto
import com.example.model.BackupPayload
import com.example.model.CategoryTone
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.GroupInvitePreview
import com.example.model.GroupMonthLedger
import com.example.model.PaymentMethod
import com.example.model.SharedExpense
import com.example.model.SharedGroup
import com.example.model.SharedIncome
import com.example.model.TabPage
import com.example.model.UserProfile
import com.example.model.WorkspaceState
import com.example.model.extractInviteCode
import com.example.util.getCurrentJalaliMonthKey
import com.example.util.isValidMonthKey
import com.example.util.nowIsoTimestamp
import com.example.util.shiftJalaliMonth
import com.example.util.toPersianDigits
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class ExpenseModalState(
    val open: Boolean = false,
    val defaultCategoryId: String? = null,
    val editing: Expense? = null
)

data class ToastMessage(
    val message: String,
    val isError: Boolean = false
)

sealed interface WorkspaceUiState {
    data object Loading : WorkspaceUiState
    data class Ready(val workspace: WorkspaceState) : WorkspaceUiState
    data class Error(val message: String) : WorkspaceUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class JoghdViewModel(
    private val repo: FirestoreRepository,
    val currentUserId: String
) : ViewModel() {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    private val _activeTab = MutableStateFlow(TabPage.HOME)
    val activeTab: StateFlow<TabPage> = _activeTab.asStateFlow()

    private val _openCategoryId = MutableStateFlow<String?>(null)
    val openCategoryId: StateFlow<String?> = _openCategoryId.asStateFlow()

    private val _openGroupId = MutableStateFlow<String?>(null)
    val openGroupId: StateFlow<String?> = _openGroupId.asStateFlow()

    private val _groupActiveMonth = MutableStateFlow(getCurrentJalaliMonthKey())
    val groupActiveMonth: StateFlow<String> = _groupActiveMonth.asStateFlow()

    private val _expenseModalState = MutableStateFlow(ExpenseModalState())
    val expenseModalState: StateFlow<ExpenseModalState> = _expenseModalState.asStateFlow()

    private val _showAddCategory = MutableStateFlow(false)
    val showAddCategory: StateFlow<Boolean> = _showAddCategory.asStateFlow()

    private val _showCreateGroup = MutableStateFlow(false)
    val showCreateGroup: StateFlow<Boolean> = _showCreateGroup.asStateFlow()

    private val _showJoinGroup = MutableStateFlow(false)
    val showJoinGroup: StateFlow<Boolean> = _showJoinGroup.asStateFlow()

    private val _joinInviteInput = MutableStateFlow("")
    val joinInviteInput: StateFlow<String> = _joinInviteInput.asStateFlow()

    private val _detailExpenseId = MutableStateFlow<String?>(null)
    val detailExpenseId: StateFlow<String?> = _detailExpenseId.asStateFlow()

    private val _showPushIntro = MutableStateFlow(false)
    val showPushIntro: StateFlow<Boolean> = _showPushIntro.asStateFlow()

    private val _showMonthlyReceipt = MutableStateFlow(false)
    val showMonthlyReceipt: StateFlow<Boolean> = _showMonthlyReceipt.asStateFlow()

    private val _toast = MutableStateFlow<ToastMessage?>(null)
    val toast: StateFlow<ToastMessage?> = _toast.asStateFlow()

    private val _groupsError = MutableStateFlow<String?>(null)
    val groupsError: StateFlow<String?> = _groupsError.asStateFlow()

    private var toastJob: Job? = null

    private fun toUserMessage(e: Throwable, fallback: String): String {
        val fsEx = (e as? FirebaseFirestoreException) ?: (e.cause as? FirebaseFirestoreException)
        return when (fsEx?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "دسترسی به این بخش مجاز نیست. لطفاً دوباره وارد شو."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "اتصال به سرور برقرار نیست. اینترنتت رو بررسی کن."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "مورد درخواستی پیدا نشد."
            else -> {
                val msg = e.message
                if (e is IllegalArgumentException && !msg.isNullOrBlank()) msg else fallback
            }
        }
    }

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                repo.ensureUserInitialized(user).onFailure { err ->
                    showToast(toUserMessage(err, "راه‌اندازی اولیه حساب ناموفق بود."), true)
                }
            }
        }
    }

    val workspaceUiState: StateFlow<WorkspaceUiState> = combine(
        repo.observeUserDoc(currentUserId),
        repo.observeCategories(currentUserId),
        repo.observeExpenses(currentUserId),
        repo.observeActivities(currentUserId)
    ) { userDoc, categories, expenses, activities ->
        if (userDoc == null) {
            WorkspaceUiState.Loading
        } else {
            val activeMonth = if (isValidMonthKey(userDoc.activeMonth)) {
                userDoc.activeMonth
            } else {
                getCurrentJalaliMonthKey()
            }
            WorkspaceUiState.Ready(
                WorkspaceState(
                    profile = userDoc.toDomain(),
                    activeMonth = activeMonth,
                    dismissedReminderIds = userDoc.dismissedReminderIds,
                    categories = categories,
                    expenses = expenses,
                    activities = activities
                )
            )
        }
    }
        .catch { e ->
            emit(WorkspaceUiState.Error(toUserMessage(e, "بارگذاری اطلاعات از سرور ناموفق بود.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorkspaceUiState.Loading
        )

    val groups: StateFlow<List<SharedGroup>> = repo.observeMyGroups(currentUserId)
        .catch { e ->
            _groupsError.value = toUserMessage(e, "بارگذاری گروه‌های مشترک ناموفق بود.")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeGroupLedger: StateFlow<GroupMonthLedger?> = combine(
        _openGroupId,
        _groupActiveMonth
    ) { gid, month -> gid to month }
        .flatMapLatest { (gid, month) ->
            if (gid == null) {
                flowOf(null)
            } else {
                repo.observeGroupMonthLedger(gid, month)
                    .catch { e ->
                        showToast(toUserMessage(e, "خطا در دریافت مخارج و درآمد گروه."), true)
                        emit(GroupMonthLedger(groupId = gid, monthKey = month))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private fun currentWorkspaceOrNull(): WorkspaceState? =
        (workspaceUiState.value as? WorkspaceUiState.Ready)?.workspace

    fun showToast(message: String, isError: Boolean = false) {
        toastJob?.cancel()
        _toast.value = ToastMessage(message, isError)
        toastJob = viewModelScope.launch {
            delay(3000L)
            _toast.value = null
        }
    }

    fun selectTab(tab: TabPage) {
        _activeTab.value = tab
        _openCategoryId.value = null
        _openGroupId.value = null
    }

    fun openCategory(categoryId: String?) {
        _openCategoryId.value = categoryId
    }

    fun openGroup(groupId: String?) {
        _openGroupId.value = groupId
        if (groupId != null) {
            val activeMonth = currentWorkspaceOrNull()?.activeMonth ?: getCurrentJalaliMonthKey()
            _groupActiveMonth.value = activeMonth
        }
    }

    fun changeGroupMonth(delta: Int) {
        _groupActiveMonth.value = shiftJalaliMonth(_groupActiveMonth.value, delta)
    }

    fun setShowCreateGroup(show: Boolean) {
        _showCreateGroup.value = show
    }

    fun openJoinGroupModal(prefillCode: String = "") {
        _joinInviteInput.value = prefillCode
        _showJoinGroup.value = true
    }

    fun closeJoinGroupModal() {
        _showJoinGroup.value = false
        _joinInviteInput.value = ""
    }

    fun updateJoinInviteInput(value: String) {
        _joinInviteInput.value = value
    }

    fun openAddExpense(defaultCategoryId: String? = null) {
        val ws = currentWorkspaceOrNull() ?: return
        if (ws.categories.isEmpty()) {
            _showAddCategory.value = true
            showToast("اول یک دسته بساز تا هزینه‌هات رو در اون ثبت کنی.")
            return
        }
        _expenseModalState.value = ExpenseModalState(
            open = true,
            defaultCategoryId = defaultCategoryId ?: ws.categories.first().id,
            editing = null
        )
    }

    fun openEditExpense(expense: Expense) {
        _detailExpenseId.value = null
        _expenseModalState.value = ExpenseModalState(
            open = true,
            defaultCategoryId = expense.categoryId,
            editing = expense
        )
    }

    fun closeExpenseModal() {
        _expenseModalState.value = ExpenseModalState(open = false)
    }

    fun setShowAddCategory(show: Boolean) {
        _showAddCategory.value = show
    }

    fun openExpenseDetail(expenseId: String?) {
        _detailExpenseId.value = expenseId
    }

    fun setShowPushIntro(show: Boolean) {
        _showPushIntro.value = show
    }

    fun setShowMonthlyReceipt(show: Boolean) {
        _showMonthlyReceipt.value = show
    }

    // ==================== PERSONAL WORKSPACE ACTIONS ====================

    fun changeMonth(monthKey: String) {
        if (!isValidMonthKey(monthKey)) return
        viewModelScope.launch {
            repo.setActiveMonth(monthKey).onFailure {
                showToast(toUserMessage(it, "تغییر ماه ناموفق بود."), true)
            }
        }
    }

    fun dismissReminder(reminderId: String) {
        viewModelScope.launch {
            repo.dismissReminder(reminderId)
        }
    }

    fun copyPrevMonthRecurring() {
        val ws = currentWorkspaceOrNull() ?: return
        viewModelScope.launch {
            repo.copyPrevMonthRecurring(ws.expenses, ws.activeMonth)
                .onSuccess { count ->
                    if (count > 0) {
                        showToast("${toPersianDigits(count)} هزینه ثابت از ماه قبل کپی شد.")
                    } else {
                        showToast("هزینه ثابت جدیدی برای کپی وجود نداشت.")
                    }
                }
                .onFailure {
                    showToast(toUserMessage(it, "کپی هزینه‌های ثابت ناموفق بود."), true)
                }
        }
    }

    fun addCategory(
        name: String,
        emoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        description: String?
    ) {
        val ws = currentWorkspaceOrNull() ?: return
        viewModelScope.launch {
            repo.addCategory(name, emoji, tone, monthlyBudget, description, ws.activeMonth)
                .onSuccess {
                    _showAddCategory.value = false
                    showToast("دسته «${name.trim()}» ساخته شد.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "ساخت دسته ناموفق بود."), true)
                }
        }
    }

    fun updateCategory(
        categoryId: String,
        name: String,
        emoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        description: String?
    ) {
        viewModelScope.launch {
            repo.updateCategory(categoryId, name, emoji, tone, monthlyBudget, description)
                .onSuccess { showToast("تغییرات دسته ذخیره شد.") }
                .onFailure { showToast(toUserMessage(it, "ذخیره تغییرات دسته ناموفق بود."), true) }
        }
    }

    fun deleteCategory(categoryId: String) {
        val ws = currentWorkspaceOrNull() ?: return
        val category = ws.categories.firstOrNull { it.id == categoryId } ?: return
        val relatedIds = ws.expenses.filter { it.categoryId == categoryId }.map { it.id }
        viewModelScope.launch {
            repo.deleteCategory(categoryId, category.name, relatedIds, ws.activeMonth)
                .onSuccess {
                    _openCategoryId.value = null
                    showToast("دسته و هزینه‌های آن حذف شد.")
                }
                .onFailure { showToast(toUserMessage(it, "حذف دسته ناموفق بود."), true) }
        }
    }

    fun saveExpense(
        categoryId: String,
        title: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        dayOfMonth: Int,
        note: String?
    ) {
        val ws = currentWorkspaceOrNull() ?: return
        val editing = _expenseModalState.value.editing
        val catName = ws.categories.firstOrNull { it.id == categoryId }?.name ?: "دسته"
        viewModelScope.launch {
            val result = if (editing != null) {
                repo.updateExpense(
                    expenseId = editing.id,
                    categoryId = categoryId,
                    title = title,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    expenseType = expenseType,
                    dayOfMonth = dayOfMonth,
                    note = note
                )
            } else {
                repo.addExpense(
                    categoryId = categoryId,
                    categoryName = catName,
                    monthKey = ws.activeMonth,
                    title = title,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    expenseType = expenseType,
                    dayOfMonth = dayOfMonth,
                    note = note
                )
            }
            result
                .onSuccess {
                    closeExpenseModal()
                    showToast(if (editing != null) "تغییرات هزینه ذخیره شد." else "هزینه جدید ثبت شد.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "ثبت هزینه ناموفق بود."), true)
                }
        }
    }

    fun deleteExpense(expenseId: String) {
        val ws = currentWorkspaceOrNull() ?: return
        val exp = ws.expenses.firstOrNull { it.id == expenseId } ?: return
        val catName = ws.categories.firstOrNull { it.id == exp.categoryId }?.name ?: "دسته"
        viewModelScope.launch {
            repo.deleteExpense(exp, catName)
                .onSuccess {
                    _detailExpenseId.value = null
                    showToast("هزینه حذف شد.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "حذف هزینه ناموفق بود."), true)
                }
        }
    }

    suspend fun saveProfile(profile: UserProfile): Boolean {
        val memberGroupIds = groups.value.map { it.id }
        val result = repo.saveProfile(profile, memberGroupIds)
        return result.fold(
            onSuccess = {
                showToast("تغییرات پروفایل ذخیره شد.")
                true
            },
            onFailure = {
                showToast(toUserMessage(it, "ذخیره پروفایل ناموفق بود."), true)
                false
            }
        )
    }

    fun buildExportBackupJson(): String? {
        val ws = currentWorkspaceOrNull() ?: return null
        val payload = BackupPayload(
            exportedAt = nowIsoTimestamp(),
            monthlyBudget = ws.profile.monthlyBudget,
            categories = ws.categories.map {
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
            expenses = ws.expenses.map {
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

    fun importBackupJson(rawJson: String) {
        val ws = currentWorkspaceOrNull() ?: return
        viewModelScope.launch {
            try {
                val payload = json.decodeFromString<BackupPayload>(rawJson)
                if (payload.categories.isEmpty()) {
                    showToast("فایل پشتیبان معتبر نیست یا دسته‌ای در آن ثبت نشده.", true)
                    return@launch
                }
                repo.importBackup(payload, ws.activeMonth)
                    .onSuccess { showToast("پشتیبان با موفقیت بازیابی و همگام‌سازی شد.") }
                    .onFailure { showToast(toUserMessage(it, "بازیابی فایل پشتیبان ناموفق بود."), true) }
            } catch (_: Exception) {
                showToast("فرمت فایل پشتیبان معتبر نیست.", true)
            }
        }
    }

    fun clearAllData() {
        val ws = currentWorkspaceOrNull() ?: return
        viewModelScope.launch {
            repo.clearPersonalData(
                categoryIds = ws.categories.map { it.id },
                expenseIds = ws.expenses.map { it.id },
                activityIds = ws.activities.map { it.id }
            )
                .onSuccess {
                    _openCategoryId.value = null
                    showToast("تمام مخارج و دسته‌های شخصی پاک شد.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "پاک‌سازی اطلاعات ناموفق بود."), true)
                }
        }
    }

    // ==================== SHARED GROUPS ACTIONS ====================

    fun createGroup(
        name: String,
        emoji: String,
        tone: CategoryTone,
        description: String?
    ) {
        val ws = currentWorkspaceOrNull() ?: return
        viewModelScope.launch {
            repo.createSharedGroup(
                name = name,
                emoji = emoji,
                tone = tone,
                description = description,
                activeMonth = ws.activeMonth,
                creatorName = ws.profile.name,
                creatorAvatarId = ws.profile.avatarId
            )
                .onSuccess { created ->
                    _showCreateGroup.value = false
                    _activeTab.value = TabPage.GROUPS
                    openGroup(created.id)
                    showToast("گروه «${created.name}» ساخته شد! لینک دعوت آماده اشتراک‌گذاری است.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "ساخت گروه مشترک ناموفق بود."), true)
                }
        }
    }

    suspend fun previewInvite(rawInput: String): Result<GroupInvitePreview?> {
        val code = extractInviteCode(rawInput)
            ?: return Result.failure(IllegalArgumentException("لینک یا کد دعوت معتبر وارد کن (مثلاً JGH4K9)."))
        return repo.lookupGroupInvite(code)
    }

    suspend fun joinGroupWithCode(rawInput: String): String? {
        val ws = currentWorkspaceOrNull() ?: return "پروفایل کاربری هنوز آماده نیست."
        val code = extractInviteCode(rawInput)
            ?: return "لینک یا کد دعوت معتبر نیست. کد ۶ کاراکتری یا لینک کامل دعوت را وارد کن."

        val existingIds = groups.value.map { it.id }.toSet()
        val result = repo.joinGroupByInviteCode(
            inviteCode = code,
            memberName = ws.profile.name,
            memberAvatarId = ws.profile.avatarId,
            currentGroupIds = existingIds
        )
        return result.fold(
            onSuccess = { (groupId, alreadyMember) ->
                closeJoinGroupModal()
                _activeTab.value = TabPage.GROUPS
                openGroup(groupId)
                if (alreadyMember) {
                    showToast("شما از قبل عضو این گروه هستی.")
                } else {
                    showToast("با موفقیت عضو گروه مشترک شدی!")
                }
                null
            },
            onFailure = { err ->
                toUserMessage(err, "عضویت در گروه ناموفق بود. کد دعوت را بررسی کن.")
            }
        )
    }

    fun updateGroupInfo(
        group: SharedGroup,
        name: String,
        emoji: String,
        tone: CategoryTone,
        description: String?
    ) {
        viewModelScope.launch {
            repo.updateSharedGroupInfo(group, name, emoji, tone, description)
                .onSuccess { showToast("تنظیمات گروه ذخیره شد.") }
                .onFailure { showToast(toUserMessage(it, "به‌روزرسانی گروه ناموفق بود."), true) }
        }
    }

    fun leaveGroup(groupId: String) {
        viewModelScope.launch {
            repo.leaveSharedGroup(groupId)
                .onSuccess {
                    _openGroupId.value = null
                    showToast("از گروه مشترک خارج شدی.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "خروج از گروه ناموفق بود."), true)
                }
        }
    }

    fun deleteGroup(group: SharedGroup) {
        viewModelScope.launch {
            repo.deleteSharedGroup(group, _groupActiveMonth.value)
                .onSuccess {
                    _openGroupId.value = null
                    showToast("گروه مشترک حذف شد.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "حذف گروه ناموفق بود."), true)
                }
        }
    }

    fun saveSharedIncome(
        groupId: String,
        existingId: String?,
        title: String,
        amount: Long,
        dayOfMonth: Int,
        note: String?
    ) {
        val ws = currentWorkspaceOrNull() ?: return
        val monthKey = _groupActiveMonth.value
        val income = SharedIncome(
            id = existingId.orEmpty(),
            title = title.trim(),
            amount = amount,
            addedByUid = currentUserId,
            addedByName = ws.profile.name,
            dayOfMonth = dayOfMonth,
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            createdAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.saveSharedIncome(groupId, monthKey, income)
                .onSuccess { showToast(if (existingId != null) "درآمد مشترک ویرایش شد." else "درآمد مشترک ثبت شد.") }
                .onFailure { showToast(toUserMessage(it, "ثبت درآمد مشترک ناموفق بود."), true) }
        }
    }

    fun deleteSharedIncome(groupId: String, incomeId: String) {
        val monthKey = _groupActiveMonth.value
        viewModelScope.launch {
            repo.deleteSharedIncome(groupId, monthKey, incomeId)
                .onSuccess { showToast("درآمد مشترک حذف شد.") }
                .onFailure { showToast(toUserMessage(it, "حذف درآمد مشترک ناموفق بود."), true) }
        }
    }

    fun saveSharedExpense(
        groupId: String,
        existingId: String?,
        title: String,
        amount: Long,
        categoryEmoji: String,
        categoryLabel: String,
        paymentMethod: PaymentMethod,
        dayOfMonth: Int,
        note: String?
    ) {
        val ws = currentWorkspaceOrNull() ?: return
        val monthKey = _groupActiveMonth.value
        val expense = SharedExpense(
            id = existingId.orEmpty(),
            title = title.trim(),
            amount = amount,
            categoryEmoji = categoryEmoji,
            categoryLabel = categoryLabel,
            paidByUid = currentUserId,
            paidByName = ws.profile.name,
            paymentMethod = paymentMethod,
            dayOfMonth = dayOfMonth,
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            createdAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.saveSharedExpense(groupId, monthKey, expense)
                .onSuccess { showToast(if (existingId != null) "هزینه مشترک ویرایش شد." else "هزینه مشترک ثبت شد.") }
                .onFailure { showToast(toUserMessage(it, "ثبت هزینه مشترک ناموفق بود."), true) }
        }
    }

    fun deleteSharedExpense(groupId: String, expenseId: String) {
        val monthKey = _groupActiveMonth.value
        viewModelScope.launch {
            repo.deleteSharedExpense(groupId, monthKey, expenseId)
                .onSuccess { showToast("هزینه مشترک حذف شد.") }
                .onFailure { showToast(toUserMessage(it, "حذف هزینه مشترک ناموفق بود."), true) }
        }
    }
}
