package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ExpenseType
import com.example.model.TabPage
import com.example.ui.components.CategoryFormDialog
import com.example.ui.components.ExpenseDetailDialog
import com.example.ui.components.ExpenseFormDialog
import com.example.ui.components.JoghdBottomNav
import com.example.ui.components.MonthlyReceiptDialog
import com.example.ui.components.PushIntroDialog
import com.example.ui.components.ToastBanner
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BgPage
import com.example.ui.theme.JoghdTheme
import com.example.util.computeCategorySummary
import com.example.util.computeMonthSummary
import com.example.util.parseIsoTimestampMillis
import com.example.util.shiftJalaliMonth
import com.example.viewmodel.JoghdViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            JoghdTheme {
                JoghdApp()
            }
        }
    }
}

@Composable
fun JoghdApp(viewModel: JoghdViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val workspace by viewModel.workspace.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val openCategoryId by viewModel.openCategoryId.collectAsStateWithLifecycle()
    val expenseModalState by viewModel.expenseModalState.collectAsStateWithLifecycle()
    val showAddCategory by viewModel.showAddCategory.collectAsStateWithLifecycle()
    val detailExpenseId by viewModel.detailExpenseId.collectAsStateWithLifecycle()
    val showPushIntro by viewModel.showPushIntro.collectAsStateWithLifecycle()
    val showMonthlyReceipt by viewModel.showMonthlyReceipt.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    // SAF launchers for JSON backup export & import (zero storage permissions required!)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val jsonText = viewModel.buildExportBackupJson() ?: return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonText.toByteArray(Charsets.UTF_8))
            }
            viewModel.showToast("فایل پشتیبان ذخیره شد.")
        } catch (_: Exception) {
            viewModel.showToast("خطا در ذخیره فایل پشتیبان.", true)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }
            if (content != null) {
                viewModel.importBackupJson(content)
            } else {
                viewModel.showToast("خواندن فایل پشتیبان ناموفق بود.", true)
            }
        } catch (_: Exception) {
            viewModel.showToast("خواندن فایل پشتیبان ناموفق بود.", true)
        }
    }

    if (showSplash) {
        SplashScreen(onSkip = viewModel::skipSplash)
        return
    }

    val currentWorkspace = workspace
    if (currentWorkspace == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            AuthScreen(
                onRegister = viewModel::register,
                onLogin = viewModel::login
            )
            ToastBanner(
                toast = toast,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            )
        }
        return
    }

    val monthSummary = remember(currentWorkspace) {
        computeMonthSummary(
            categories = currentWorkspace.categories,
            expenses = currentWorkspace.expenses,
            monthKey = currentWorkspace.activeMonth,
            monthlyBudgetCap = currentWorkspace.profile.monthlyBudget
        )
    }

    val monthExpenses = remember(currentWorkspace) {
        currentWorkspace.expenses
            .filter { it.monthKey == currentWorkspace.activeMonth }
            .sortedByDescending { parseIsoTimestampMillis(it.createdAt) ?: 0L }
    }

    val prevMonthKey = remember(currentWorkspace.activeMonth) {
        shiftJalaliMonth(currentWorkspace.activeMonth, -1)
    }

    val prevMonthRecurringCount = remember(currentWorkspace.expenses, prevMonthKey) {
        currentWorkspace.expenses.count {
            it.monthKey == prevMonthKey && it.expenseType == ExpenseType.RECURRING
        }
    }

    val monthActivities = remember(currentWorkspace) {
        currentWorkspace.activities
            .filter { it.monthKey == currentWorkspace.activeMonth }
            .sortedByDescending { parseIsoTimestampMillis(it.createdAt) ?: 0L }
    }

    val openCategory = remember(currentWorkspace.categories, openCategoryId) {
        currentWorkspace.categories.firstOrNull { it.id == openCategoryId }
    }

    val openCategorySummary = remember(currentWorkspace, openCategory) {
        openCategory?.let {
            computeCategorySummary(it, currentWorkspace.expenses, currentWorkspace.activeMonth)
        }
    }

    val openCategoryExpenses = remember(openCategory, monthExpenses) {
        if (openCategory == null) emptyList()
        else monthExpenses.filter { it.categoryId == openCategory.id }
    }

    val detailExpense = remember(currentWorkspace.expenses, detailExpenseId) {
        currentWorkspace.expenses.firstOrNull { it.id == detailExpenseId }
    }

    val reminderId = "rem-${currentWorkspace.activeMonth}"
    val showReminder = reminderId !in currentWorkspace.dismissedReminderIds &&
        currentWorkspace.categories.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPage)
    ) {
        if (openCategory != null && openCategorySummary != null) {
            CategoryDetailScreen(
                summary = openCategorySummary,
                expenses = openCategoryExpenses,
                activeMonth = currentWorkspace.activeMonth,
                onBack = { viewModel.openCategory(null) },
                onAddExpense = { viewModel.openAddExpense(openCategory.id) },
                onOpenExpense = { viewModel.openExpenseDetail(it) },
                onUpdateCategory = viewModel::updateCategory,
                onDeleteCategory = viewModel::deleteCategory
            )
        } else {
            when (activeTab) {
                TabPage.HOME -> HomeScreen(
                    profile = currentWorkspace.profile,
                    summary = monthSummary,
                    categories = currentWorkspace.categories,
                    recentExpenses = monthExpenses,
                    activeMonth = currentWorkspace.activeMonth,
                    prevMonthRecurringCount = prevMonthRecurringCount,
                    showReminder = showReminder,
                    onChangeMonth = viewModel::changeMonth,
                    onCopyPrevRecurring = viewModel::copyPrevMonthRecurring,
                    onDismissReminder = { viewModel.dismissReminder(reminderId) },
                    onOpenProfile = { viewModel.selectTab(TabPage.PROFILE) },
                    onOpenCategory = { viewModel.openCategory(it) },
                    onOpenExpense = { viewModel.openExpenseDetail(it) },
                    onOpenAllActivities = { viewModel.selectTab(TabPage.ACTIVITY) },
                    onAddExpense = { viewModel.openAddExpense(it) },
                    onAddCategory = { viewModel.setShowAddCategory(true) },
                    onOpenMonthlyReceipt = { viewModel.setShowMonthlyReceipt(true) }
                )

                TabPage.CATEGORIES -> CategoriesScreen(
                    activeMonth = currentWorkspace.activeMonth,
                    summaries = monthSummary.categorySummaries,
                    totalBudget = monthSummary.totalBudget,
                    totalSpent = monthSummary.totalSpent,
                    onOpenCategory = { viewModel.openCategory(it) },
                    onAddCategory = { viewModel.setShowAddCategory(true) }
                )

                TabPage.ACTIVITY -> ActivityScreen(
                    activities = monthActivities,
                    categories = currentWorkspace.categories,
                    activeMonth = currentWorkspace.activeMonth,
                    onOpenExpense = { viewModel.openExpenseDetail(it) }
                )

                TabPage.PROFILE -> ProfileScreen(
                    profile = currentWorkspace.profile,
                    onSaveProfile = viewModel::saveProfile,
                    onChangePassword = viewModel::changePassword,
                    onOpenPushIntro = { viewModel.setShowPushIntro(true) },
                    onExportBackup = {
                        exportLauncher.launch("joghd-backup-${currentWorkspace.activeMonth}.json")
                    },
                    onImportBackup = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onClearAllData = viewModel::clearAllData,
                    onLogout = viewModel::logout,
                    onToast = viewModel::showToast
                )
            }

            JoghdBottomNav(
                activePage = activeTab,
                onSelectPage = viewModel::selectTab,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Modals
        if (expenseModalState.open && currentWorkspace.categories.isNotEmpty()) {
            ExpenseFormDialog(
                categories = currentWorkspace.categories,
                defaultCategoryId = expenseModalState.defaultCategoryId ?: currentWorkspace.categories.first().id,
                activeMonth = currentWorkspace.activeMonth,
                existing = expenseModalState.editing,
                onClose = viewModel::closeExpenseModal,
                onSave = viewModel::saveExpense
            )
        }

        if (showAddCategory) {
            CategoryFormDialog(
                onClose = { viewModel.setShowAddCategory(false) },
                onSave = viewModel::addCategory
            )
        }

        if (detailExpense != null) {
            ExpenseDetailDialog(
                expense = detailExpense,
                category = currentWorkspace.categories.firstOrNull { it.id == detailExpense.categoryId },
                onClose = { viewModel.openExpenseDetail(null) },
                onEdit = { viewModel.openEditExpense(detailExpense) },
                onDelete = { viewModel.deleteExpense(detailExpense.id) }
            )
        }

        if (showPushIntro) {
            PushIntroDialog(
                onEnable = {
                    scope.launch {
                        viewModel.saveProfile(currentWorkspace.profile.copy(pushEnabled = true))
                        viewModel.setShowPushIntro(false)
                    }
                },
                onSkip = { viewModel.setShowPushIntro(false) }
            )
        }

        if (showMonthlyReceipt) {
            MonthlyReceiptDialog(
                userName = currentWorkspace.profile.name,
                summary = monthSummary,
                onClose = { viewModel.setShowMonthlyReceipt(false) },
                onCopied = { viewModel.showToast("متن رسید ماهانه کپی شد.") }
            )
        }

        // Floating Toast
        ToastBanner(
            toast = toast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (openCategory == null) 96.dp else 88.dp)
        )
    }
}
