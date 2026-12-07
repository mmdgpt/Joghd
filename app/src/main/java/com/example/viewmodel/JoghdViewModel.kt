package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreRepository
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
import com.example.model.TabPage
import com.example.model.UserProfile
import com.example.model.WorkspaceState
import com.example.model.normalizeGroupCode
import com.example.util.formatToman
import com.example.util.getCurrentJalaliDay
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

    private val _monthlyReportMonth = MutableStateFlow<String?>(null)
    val monthlyReportMonth: StateFlow<String?> = _monthlyReportMonth.asStateFlow()

    private val _showRemindersScreen = MutableStateFlow(false)
    val showRemindersScreen: StateFlow<Boolean> = _showRemindersScreen.asStateFlow()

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

    val reminders: StateFlow<List<PaymentReminder>> = repo.observeReminders(currentUserId)
        .catch { e ->
            showToast(toUserMessage(e, "بارگذاری یادآورها ناموفق بود."), true)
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
        _showRemindersScreen.value = false
    }

    fun openRemindersScreen(show: Boolean) {
        _showRemindersScreen.value = show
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
        if (groups.value.isEmpty()) {
            _showCreateGroup.value = true
            showToast("اول یک گروه بساز (یا عضو یک گروه شو) تا مخارج رو در اون ثبت کنی.")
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
        _monthlyReportMonth.value = if (show) {
            currentWorkspaceOrNull()?.activeMonth ?: getCurrentJalaliMonthKey()
        } else {
            null
        }
    }

    fun openMonthlyReport(monthKey: String? = null) {
        val target = monthKey?.takeIf { isValidMonthKey(it) }
            ?: currentWorkspaceOrNull()?.activeMonth
            ?: getCurrentJalaliMonthKey()
        _monthlyReportMonth.value = target
        _showMonthlyReceipt.value = true
    }

    fun shiftMonthlyReportMonth(delta: Int) {
        val current = _monthlyReportMonth.value
            ?: currentWorkspaceOrNull()?.activeMonth
            ?: getCurrentJalaliMonthKey()
        _monthlyReportMonth.value = shiftJalaliMonth(current, delta)
    }

    fun closeMonthlyReport() {
        _monthlyReportMonth.value = null
        _showMonthlyReceipt.value = false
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
        groupId: String? = null,
        title: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        dayOfMonth: Int,
        note: String?
    ) {
        val ws = currentWorkspaceOrNull() ?: return
        val editing = _expenseModalState.value.editing
        val targetCat = ws.categories.firstOrNull { it.id == categoryId } ?: ws.categories.firstOrNull()
        val catName = targetCat?.name ?: "دسته"
        val catEmoji = targetCat?.emoji ?: "🧾"

        val targetGroup = groups.value.firstOrNull { it.id == groupId } ?: groups.value.firstOrNull()
        if (targetGroup == null) {
            _showCreateGroup.value = true
            showToast("ساخت و انتخاب گروه برای ثبت هزینه اجباری است.", true)
            return
        }
        val cleanedNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val personalNote = buildString {
            append("گروه ${targetGroup.name}")
            if (cleanedNote != null) {
                append(" · ")
                append(cleanedNote)
            }
        }.take(240)

        if (editing == null) {
            val sharedExpId = repo.newSharedExpenseId()
            viewModelScope.launch {
                repo.addExpense(
                    categoryId = categoryId,
                    categoryName = catName,
                    monthKey = ws.activeMonth,
                    title = title,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    expenseType = expenseType,
                    dayOfMonth = dayOfMonth,
                    note = personalNote,
                    groupId = targetGroup.id,
                    sharedExpenseId = sharedExpId
                )
                    .onSuccess {
                        val sharedExpense = SharedExpense(
                            id = sharedExpId,
                            title = title.trim().take(80),
                            amount = amount,
                            categoryEmoji = catEmoji,
                            categoryLabel = catName,
                            paidByUid = currentUserId,
                            paidByName = ws.profile.name,
                            paymentMethod = paymentMethod,
                            dayOfMonth = dayOfMonth,
                            note = cleanedNote,
                            createdAtMillis = System.currentTimeMillis()
                        )
                        val groupResult = repo.saveSharedExpense(
                            groupId = targetGroup.id,
                            monthKey = ws.activeMonth,
                            expense = sharedExpense
                        )
                        closeExpenseModal()
                        if (groupResult.isSuccess) {
                            showToast("هزینه در دسته «$catName» و هزینه‌های گروه «${targetGroup.name}» ثبت و محاسبه شد.")
                        } else {
                            showToast("هزینه در دسته «$catName» ثبت شد اما همگام‌سازی گروه «${targetGroup.name}» ناموفق بود.", true)
                        }
                    }
                    .onFailure {
                        showToast(toUserMessage(it, "ثبت هزینه ناموفق بود."), true)
                    }
            }
            return
        }

        val oldGroupId = editing.groupId
            ?: groups.value.firstOrNull { editing.note?.contains("گروه ${it.name}") == true }?.id
        val targetSharedExpId = editing.sharedExpenseId?.takeIf { it.isNotBlank() }
            ?: repo.newSharedExpenseId()

        viewModelScope.launch {
            repo.updateExpense(
                expenseId = editing.id,
                categoryId = categoryId,
                title = title,
                amount = amount,
                paymentMethod = paymentMethod,
                expenseType = expenseType,
                dayOfMonth = dayOfMonth,
                note = personalNote,
                groupId = targetGroup.id,
                sharedExpenseId = targetSharedExpId
            )
                .onSuccess {
                    if (!oldGroupId.isNullOrBlank() &&
                        oldGroupId != targetGroup.id &&
                        !editing.sharedExpenseId.isNullOrBlank()
                    ) {
                        repo.deleteSharedExpense(
                            groupId = oldGroupId,
                            monthKey = editing.monthKey,
                            expenseId = editing.sharedExpenseId
                        )
                    }
                    val updatedSharedExpense = SharedExpense(
                        id = targetSharedExpId,
                        title = title.trim().take(80),
                        amount = amount,
                        categoryEmoji = catEmoji,
                        categoryLabel = catName,
                        paidByUid = currentUserId,
                        paidByName = ws.profile.name,
                        paymentMethod = paymentMethod,
                        dayOfMonth = dayOfMonth,
                        note = cleanedNote,
                        createdAtMillis = System.currentTimeMillis()
                    )
                    val groupResult = repo.saveSharedExpense(
                        groupId = targetGroup.id,
                        monthKey = editing.monthKey,
                        expense = updatedSharedExpense
                    )
                    closeExpenseModal()
                    if (groupResult.isSuccess) {
                        showToast("تغییرات هزینه و هزینه‌های گروه «${targetGroup.name}» ذخیره و محاسبه شد.")
                    } else {
                        showToast("تغییرات هزینه ذخیره شد اما به‌روزرسانی گروه «${targetGroup.name}» ناموفق بود.", true)
                    }
                }
                .onFailure {
                    showToast(toUserMessage(it, "ذخیره تغییرات هزینه ناموفق بود."), true)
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
                    if (!exp.groupId.isNullOrBlank() && !exp.sharedExpenseId.isNullOrBlank()) {
                        repo.deleteSharedExpense(
                            groupId = exp.groupId,
                            monthKey = exp.monthKey,
                            expenseId = exp.sharedExpenseId
                        )
                    }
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
        description: String?,
        monthlyBudget: Long = 0L,
        navigateAfterCreate: Boolean = true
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
                creatorAvatarId = ws.profile.avatarId,
                monthlyBudget = monthlyBudget
            )
                .onSuccess { created ->
                    _showCreateGroup.value = false
                    if (navigateAfterCreate) {
                        _activeTab.value = TabPage.GROUPS
                        openGroup(created.id)
                    }
                    showToast("گروه «${created.name}» ساخته شد! کد عضویت: ${created.inviteCode}")
                }
                .onFailure {
                    showToast(toUserMessage(it, "ساخت گروه مشترک ناموفق بود."), true)
                }
        }
    }

    suspend fun previewInvite(rawInput: String): Result<GroupInvitePreview?> {
        val code = normalizeGroupCode(rawInput)
            ?: return Result.failure(IllegalArgumentException("کد ۶ کاراکتری گروه را درست وارد کن (مثلاً JGH4K9)."))
        return repo.lookupGroupInvite(code)
    }

    suspend fun joinGroupWithCode(rawInput: String): String? {
        val ws = currentWorkspaceOrNull() ?: return "پروفایل کاربری هنوز آماده نیست."
        val code = normalizeGroupCode(rawInput)
            ?: return "کد عضویت معتبر نیست. لطفاً کد ۶ کاراکتری گروه را وارد کن."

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
        description: String?,
        monthlyBudget: Long = group.monthlyBudget
    ) {
        viewModelScope.launch {
            repo.updateSharedGroupInfo(group, name, emoji, tone, description, monthlyBudget)
                .onSuccess { showToast("تنظیمات گروه ذخیره شد.") }
                .onFailure { showToast(toUserMessage(it, "به‌روزرسانی گروه ناموفق بود."), true) }
        }
    }

    fun updateGroupMonthlyBudget(group: SharedGroup, monthlyBudget: Long) {
        viewModelScope.launch {
            repo.updateSharedGroupMonthlyBudget(group.id, monthlyBudget)
                .onSuccess {
                    if (monthlyBudget > 0L) {
                        showToast("سقف مخارج ماهانه گروه روی ${formatToman(monthlyBudget)} تومان تنظیم شد.")
                    } else {
                        showToast("سقف مخارج ماهانه گروه برداشته شد.")
                    }
                }
                .onFailure { showToast(toUserMessage(it, "ذخیره سقف مخارج گروه ناموفق بود."), true) }
        }
    }

    fun transferGroupOwnership(group: SharedGroup, newOwnerUid: String) {
        val targetName = group.memberNames[newOwnerUid] ?: "عضو انتخاب‌شده"
        viewModelScope.launch {
            repo.transferGroupOwnership(group, newOwnerUid)
                .onSuccess {
                    showToast("مدیریت گروه «${group.name}» به «$targetName» منتقل شد.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "انتقال مدیریت گروه ناموفق بود."), true)
                }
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

    // ==================== SCHEDULED PAYMENT REMINDERS ====================

    fun saveReminder(
        existingId: String?,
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
    ) {
        viewModelScope.launch {
            val result = if (existingId != null) {
                repo.updateReminder(
                    reminderId = existingId,
                    title = title,
                    amount = amount,
                    categoryId = categoryId,
                    scheduleType = scheduleType,
                    dayOfMonth = dayOfMonth,
                    specificDate = specificDate,
                    hour = hour,
                    minute = minute,
                    enabled = enabled,
                    note = note
                )
            } else {
                repo.addReminder(
                    title = title,
                    amount = amount,
                    categoryId = categoryId,
                    scheduleType = scheduleType,
                    dayOfMonth = dayOfMonth,
                    specificDate = specificDate,
                    hour = hour,
                    minute = minute,
                    note = note
                )
            }
            result
                .onSuccess {
                    showToast(if (existingId != null) "یادآور ویرایش و زمان‌بندی شد." else "یادآور پرداخت زمان‌بندی شد.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "ذخیره یادآور ناموفق بود."), true)
                }
        }
    }

    fun toggleReminderEnabled(reminderId: String, enabled: Boolean) {
        viewModelScope.launch {
            repo.toggleReminderEnabled(reminderId, enabled)
                .onSuccess {
                    showToast(if (enabled) "یادآور فعال شد." else "یادآور متوقف شد.")
                }
                .onFailure {
                    showToast(toUserMessage(it, "تغییر وضعیت یادآور ناموفق بود."), true)
                }
        }
    }

    fun markReminderPaid(reminder: PaymentReminder, logAsExpense: Boolean) {
        val ws = currentWorkspaceOrNull() ?: return
        val currentMonth = getCurrentJalaliMonthKey()
        val chosenCat = ws.categories.firstOrNull { it.id == reminder.categoryId }
            ?: ws.categories.firstOrNull()
        viewModelScope.launch {
            repo.markReminderPaid(
                reminder = reminder,
                monthKey = currentMonth,
                logAsExpense = logAsExpense,
                targetCategoryId = chosenCat?.id,
                targetCategoryName = chosenCat?.name
            )
                .onSuccess {
                    if (logAsExpense && reminder.amount > 0L && chosenCat != null) {
                        showToast("پرداخت «${reminder.title}» ثبت شد و به خرج‌های ماه اضافه شد.")
                    } else {
                        showToast("پرداخت «${reminder.title}» برای این ماه ثبت شد.")
                    }
                }
                .onFailure {
                    showToast(toUserMessage(it, "ثبت وضعیت پرداخت ناموفق بود."), true)
                }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            repo.deleteReminder(reminderId)
                .onSuccess { showToast("یادآور حذف شد.") }
                .onFailure { showToast(toUserMessage(it, "حذف یادآور ناموفق بود."), true) }
        }
    }

    // ==================== BANK SMS CLASSIFICATION ACTIONS ====================

    fun recordSmsWithdrawal(
        categoryId: String,
        groupId: String,
        bankName: String,
        reason: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        note: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val ws = currentWorkspaceOrNull()
        if (ws == null) {
            val msg = "اطلاعات حساب هنوز آماده نیست؛ چند لحظه صبر کن و دوباره بزن."
            onError(msg)
            showToast(msg, true)
            return
        }
        val targetCat = ws.categories.firstOrNull { it.id == categoryId } ?: ws.categories.firstOrNull()
        if (targetCat == null) {
            val msg = "ابتدا از صفحه اصلی یک دسته‌بندی هزینه بساز."
            onError(msg)
            showToast(msg, true)
            return
        }
        val targetGroup = groups.value.firstOrNull { it.id == groupId } ?: groups.value.firstOrNull()
        if (targetGroup == null) {
            val msg = "ابتدا یک گروه بساز و مشخص کن این خرج برای کدام گروه است."
            onError(msg)
            showToast(msg, true)
            return
        }
        val cleanedNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val combinedNote = buildString {
            append("پیامک $bankName · گروه ${targetGroup.name}")
            if (cleanedNote != null) {
                append(" · ")
                append(cleanedNote)
            }
        }.take(240)
        val groupNote = buildString {
            append("پیامک $bankName")
            if (cleanedNote != null) {
                append(" · ")
                append(cleanedNote)
            }
        }.take(240)
        val dayOfMonth = getCurrentJalaliDay()
        val sharedExpId = repo.newSharedExpenseId()

        viewModelScope.launch {
            repo.addExpense(
                categoryId = targetCat.id,
                categoryName = targetCat.name,
                monthKey = ws.activeMonth,
                title = reason.trim().take(80),
                amount = amount,
                paymentMethod = paymentMethod,
                expenseType = expenseType,
                dayOfMonth = dayOfMonth,
                note = combinedNote,
                groupId = targetGroup.id,
                sharedExpenseId = sharedExpId
            )
                .onSuccess {
                    val sharedExpense = SharedExpense(
                        id = sharedExpId,
                        title = reason.trim().take(80),
                        amount = amount,
                        categoryEmoji = targetCat.emoji,
                        categoryLabel = targetCat.name,
                        paidByUid = currentUserId,
                        paidByName = ws.profile.name,
                        paymentMethod = paymentMethod,
                        dayOfMonth = dayOfMonth,
                        note = groupNote,
                        createdAtMillis = System.currentTimeMillis()
                    )
                    val groupResult = repo.saveSharedExpense(
                        groupId = targetGroup.id,
                        monthKey = ws.activeMonth,
                        expense = sharedExpense
                    )
                    onSuccess()
                    if (groupResult.isSuccess) {
                        showToast("برداشت $bankName در دسته «${targetCat.name}» و هزینه‌های گروه «${targetGroup.name}» ثبت و محاسبه شد.")
                    } else {
                        showToast("برداشت $bankName در دسته «${targetCat.name}» ثبت شد اما همگام‌سازی گروه «${targetGroup.name}» ناموفق بود.", true)
                    }
                }
                .onFailure {
                    val msg = toUserMessage(it, "ثبت برداشت بانکی ناموفق بود.")
                    onError(msg)
                    showToast(msg, true)
                }
        }
    }

    fun recordSmsDeposit(
        bankName: String,
        reason: String,
        amount: Long,
        addToMonthlyBudget: Boolean,
        targetGroupId: String?,
        note: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val ws = currentWorkspaceOrNull()
        if (ws == null) {
            val msg = "اطلاعات حساب هنوز آماده نیست؛ چند لحظه صبر کن و دوباره بزن."
            onError(msg)
            showToast(msg, true)
            return
        }
        val monthKey = ws.activeMonth
        val targetGroup = targetGroupId?.takeIf { it.isNotBlank() }?.let { gid ->
            groups.value.firstOrNull { it.id == gid }
        }
        viewModelScope.launch {
            val result = if (!targetGroupId.isNullOrBlank()) {
                val income = SharedIncome(
                    id = "",
                    title = reason.trim().take(80),
                    amount = amount,
                    addedByUid = currentUserId,
                    addedByName = ws.profile.name,
                    dayOfMonth = getCurrentJalaliDay(),
                    note = buildString {
                        append("واریز پیامکی $bankName")
                        note?.trim()?.takeIf { it.isNotEmpty() }?.let {
                            append(" · ")
                            append(it)
                        }
                    }.take(240),
                    createdAtMillis = System.currentTimeMillis()
                )
                repo.saveSharedIncome(targetGroupId, monthKey, income).also { saveRes ->
                    if (saveRes.isSuccess) {
                        repo.recordGroupDepositActivity(
                            bankName = bankName,
                            reason = reason,
                            groupName = targetGroup?.name ?: "مشترک",
                            amount = amount,
                            monthKey = monthKey,
                            note = note
                        )
                    }
                }
            } else {
                repo.recordBankDeposit(
                    bankName = bankName,
                    reason = reason,
                    amount = amount,
                    monthKey = monthKey,
                    addToMonthlyBudget = addToMonthlyBudget,
                    currentMonthlyBudget = ws.profile.monthlyBudget,
                    note = note
                )
            }
            result
                .onSuccess {
                    onSuccess()
                    showToast(
                        if (!targetGroupId.isNullOrBlank()) {
                            "واریز $bankName در درآمد گروه «${targetGroup?.name ?: "مشترک"}» ثبت و محاسبه شد."
                        } else if (addToMonthlyBudget) {
                            "واریز $bankName ثبت شد و به سقف بودجه اضافه شد."
                        } else {
                            "واریز $bankName در تاریخچه فعالیت‌ها ثبت شد."
                        }
                    )
                }
                .onFailure {
                    val msg = toUserMessage(it, "ثبت واریز بانکی ناموفق بود.")
                    onError(msg)
                    showToast(msg, true)
                }
        }
    }
}
