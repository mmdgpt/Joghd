package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JoghdRepository
import com.example.data.RepoResult
import com.example.data.local.JoghdDatabase
import com.example.model.CategoryTone
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.PaymentMethod
import com.example.model.TabPage
import com.example.model.UserProfile
import com.example.model.WorkspaceState
import com.example.util.shiftJalaliMonth
import com.example.util.toPersianDigits
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ToastMessage(
    val message: String,
    val isError: Boolean = false
)

data class ExpenseModalState(
    val open: Boolean = false,
    val defaultCategoryId: String? = null,
    val editing: Expense? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class JoghdViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JoghdRepository(JoghdDatabase.getInstance(application).joghdDao())

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    val workspace: StateFlow<WorkspaceState?> = _currentUserId
        .flatMapLatest { userId ->
            if (userId == null) flowOf(null) else repository.observeWorkspace(userId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _activeTab = MutableStateFlow(TabPage.HOME)
    val activeTab: StateFlow<TabPage> = _activeTab.asStateFlow()

    private val _openCategoryId = MutableStateFlow<String?>(null)
    val openCategoryId: StateFlow<String?> = _openCategoryId.asStateFlow()

    private val _expenseModalState = MutableStateFlow(ExpenseModalState())
    val expenseModalState: StateFlow<ExpenseModalState> = _expenseModalState.asStateFlow()

    private val _showAddCategory = MutableStateFlow(false)
    val showAddCategory: StateFlow<Boolean> = _showAddCategory.asStateFlow()

    private val _detailExpenseId = MutableStateFlow<String?>(null)
    val detailExpenseId: StateFlow<String?> = _detailExpenseId.asStateFlow()

    private val _showPushIntro = MutableStateFlow(false)
    val showPushIntro: StateFlow<Boolean> = _showPushIntro.asStateFlow()

    private val _showMonthlyReceipt = MutableStateFlow(false)
    val showMonthlyReceipt: StateFlow<Boolean> = _showMonthlyReceipt.asStateFlow()

    private val _toast = MutableStateFlow<ToastMessage?>(null)
    val toast: StateFlow<ToastMessage?> = _toast.asStateFlow()

    private var toastJob: Job? = null

    init {
        viewModelScope.launch {
            delay(1100L)
            _showSplash.value = false
        }
    }

    fun skipSplash() {
        _showSplash.value = false
    }

    fun showToast(message: String, isError: Boolean = false) {
        toastJob?.cancel()
        _toast.value = ToastMessage(message, isError)
        toastJob = viewModelScope.launch {
            delay(2800L)
            _toast.value = null
        }
    }

    fun selectTab(tab: TabPage) {
        _openCategoryId.value = null
        _activeTab.value = tab
    }

    fun openCategory(categoryId: String?) {
        _openCategoryId.value = categoryId
    }

    fun openAddExpense(defaultCategoryId: String? = null) {
        val ws = workspace.value ?: return
        if (ws.categories.isEmpty()) {
            _showAddCategory.value = true
        } else {
            _expenseModalState.value = ExpenseModalState(
                open = true,
                defaultCategoryId = defaultCategoryId ?: ws.categories.first().id,
                editing = null
            )
        }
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

    suspend fun register(username: String, password: String, displayName: String): String? {
        return when (val res = repository.registerUser(username, password, displayName)) {
            is RepoResult.Success -> {
                val (uid, name) = res.data
                _currentUserId.value = uid
                _activeTab.value = TabPage.HOME
                _openCategoryId.value = null
                showToast("خوش اومدی $name! حسابت با موفقیت ساخته شد.")
                null
            }
            is RepoResult.Error -> res.message
        }
    }

    suspend fun login(username: String, password: String): String? {
        return when (val res = repository.loginUser(username, password)) {
            is RepoResult.Success -> {
                val (uid, name) = res.data
                _currentUserId.value = uid
                _activeTab.value = TabPage.HOME
                _openCategoryId.value = null
                showToast("خوش برگشتی $name!")
                null
            }
            is RepoResult.Error -> res.message
        }
    }

    fun logout() {
        _currentUserId.value = null
        _openCategoryId.value = null
        _detailExpenseId.value = null
        _expenseModalState.value = ExpenseModalState(open = false)
        _showAddCategory.value = false
        _showPushIntro.value = false
        _showMonthlyReceipt.value = false
        _activeTab.value = TabPage.HOME
        showToast("از حسابت خارج شدی.")
    }

    fun changeMonth(monthKey: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repository.setActiveMonth(uid, monthKey)) {
                is RepoResult.Success -> Unit
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }

    fun copyPrevMonthRecurring() {
        val uid = _currentUserId.value ?: return
        val ws = workspace.value ?: return
        val prevMonth = shiftJalaliMonth(ws.activeMonth, -1)
        viewModelScope.launch {
            when (val res = repository.copyRecurringExpenses(uid, prevMonth, ws.activeMonth)) {
                is RepoResult.Success -> {
                    showToast("${toPersianDigits(res.data)} هزینه ثابت از ماه قبل کپی شد.")
                }
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }

    fun dismissReminder(reminderId: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repository.dismissReminder(uid, reminderId)) {
                is RepoResult.Success -> Unit
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }

    fun saveExpense(
        id: String?,
        categoryId: String,
        title: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        note: String,
        dayOfMonth: Int
    ) {
        val uid = _currentUserId.value ?: return
        val ws = workspace.value ?: return
        viewModelScope.launch {
            if (id != null) {
                when (
                    val res = repository.updateExpense(
                        userId = uid,
                        expenseId = id,
                        categoryId = categoryId,
                        rawTitle = title,
                        amount = amount,
                        paymentMethod = paymentMethod,
                        expenseType = expenseType,
                        rawNote = note,
                        dayOfMonth = dayOfMonth
                    )
                ) {
                    is RepoResult.Success -> {
                        _expenseModalState.value = ExpenseModalState(open = false)
                        showToast("تغییرات خرج ذخیره شد.")
                    }
                    is RepoResult.Error -> showToast(res.message, true)
                }
            } else {
                when (
                    val res = repository.createExpense(
                        userId = uid,
                        categoryId = categoryId,
                        monthKey = ws.activeMonth,
                        rawTitle = title,
                        amount = amount,
                        paymentMethod = paymentMethod,
                        expenseType = expenseType,
                        rawNote = note,
                        dayOfMonth = dayOfMonth
                    )
                ) {
                    is RepoResult.Success -> {
                        _expenseModalState.value = ExpenseModalState(open = false)
                        showToast("خرج در «${res.data}» ثبت شد.")
                    }
                    is RepoResult.Error -> showToast(res.message, true)
                }
            }
        }
    }

    fun deleteExpense(expenseId: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repository.deleteExpense(uid, expenseId)) {
                is RepoResult.Success -> {
                    _detailExpenseId.value = null
                    showToast("خرج با موفقیت حذف شد.")
                }
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }

    fun addCategory(
        name: String,
        emoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        description: String
    ) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (
                val res = repository.createCategory(
                    userId = uid,
                    rawName = name,
                    rawEmoji = emoji,
                    tone = tone,
                    monthlyBudget = monthlyBudget,
                    rawDescription = description
                )
            ) {
                is RepoResult.Success -> {
                    _showAddCategory.value = false
                    showToast("دسته «${res.data.name}» ساخته شد.")
                }
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }

    fun updateCategory(
        categoryId: String,
        name: String,
        emoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        description: String
    ) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (
                val res = repository.updateCategory(
                    userId = uid,
                    categoryId = categoryId,
                    rawName = name,
                    rawEmoji = emoji,
                    tone = tone,
                    monthlyBudget = monthlyBudget,
                    rawDescription = description
                )
            ) {
                is RepoResult.Success -> showToast("تغییرات دسته ذخیره شد.")
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repository.deleteCategory(uid, categoryId)) {
                is RepoResult.Success -> {
                    _openCategoryId.value = null
                    showToast("دسته حذف شد.")
                }
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }

    suspend fun saveProfile(updated: UserProfile): Boolean {
        val uid = _currentUserId.value ?: return false
        return when (val res = repository.updateProfile(uid, updated)) {
            is RepoResult.Success -> {
                showToast("تغییرات پروفایل ذخیره شد.")
                true
            }
            is RepoResult.Error -> {
                showToast(res.message, true)
                false
            }
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Boolean {
        val uid = _currentUserId.value ?: return false
        return when (val res = repository.changePassword(uid, currentPassword, newPassword)) {
            is RepoResult.Success -> {
                showToast("رمز عبور با موفقیت تغییر کرد.")
                true
            }
            is RepoResult.Error -> {
                showToast(res.message, true)
                false
            }
        }
    }

    fun buildExportBackupJson(): String? {
        val ws = workspace.value ?: return null
        return repository.exportBackupJson(ws)
    }

    fun importBackupJson(content: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repository.importBackupJson(uid, content)) {
                is RepoResult.Success -> showToast("فایل پشتیبان با موفقیت بازیابی شد.")
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }

    fun clearAllData() {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            when (val res = repository.clearAllData(uid)) {
                is RepoResult.Success -> {
                    _openCategoryId.value = null
                    showToast("تمام اطلاعات مالی حسابت پاک شد.")
                }
                is RepoResult.Error -> showToast(res.message, true)
            }
        }
    }
}
