package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreRepository
import com.example.data.GoogleAuthHelper
import com.example.data.GoogleSignInOutcome
import com.example.model.ExpenseType
import com.example.model.GroupMonthLedger
import com.example.model.TabPage
import com.example.model.extractInviteCode
import com.example.ui.components.CategoryFormDialog
import com.example.ui.components.ExpenseDetailDialog
import com.example.ui.components.ExpenseFormDialog
import com.example.ui.components.GroupFormDialog
import com.example.ui.components.JoghdBottomNav
import com.example.ui.components.JoinGroupDialog
import com.example.ui.components.MonthlyReceiptDialog
import com.example.ui.components.PushIntroDialog
import com.example.ui.components.ToastBanner
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BadRed
import com.example.ui.theme.BgPage
import com.example.ui.theme.Ink
import com.example.ui.theme.InkSoft
import com.example.ui.theme.JoghdTheme
import com.example.ui.theme.Violet
import com.example.util.computeCategorySummary
import com.example.util.computeMonthSummary
import com.example.util.parseIsoTimestampMillis
import com.example.util.shiftJalaliMonth
import com.example.viewmodel.JoghdViewModel
import com.example.viewmodel.WorkspaceUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val pendingInviteCodeFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractInviteFromIntent(intent)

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
                JoghdRoot(
                    activity = this,
                    pendingInviteCodeFlow = pendingInviteCodeFlow,
                    onConsumePendingInvite = { pendingInviteCodeFlow.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractInviteFromIntent(intent)
    }

    private fun extractInviteFromIntent(intent: Intent?) {
        val dataString = intent?.dataString ?: return
        val code = extractInviteCode(dataString)
        if (!code.isNullOrBlank()) {
            pendingInviteCodeFlow.value = code
        }
    }
}

@Composable
private fun JoghdRoot(
    activity: Activity,
    pendingInviteCodeFlow: MutableStateFlow<String?>,
    onConsumePendingInvite: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val repo = remember(context) { FirestoreRepository(context.applicationContext) }

    var showSplash by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val currentUser by GoogleAuthHelper.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val pendingInviteCode by pendingInviteCodeFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        // Attempt silent auto sign-in while splash animates
        val autoJob = launch {
            if (Firebase.auth.currentUser == null) {
                GoogleAuthHelper.attemptAutoSignIn(activity)
            }
        }
        delay(1500L)
        autoJob.join()
        showSplash = false
    }

    if (showSplash) {
        SplashScreen()
        return
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            isLoading = isSigningIn,
            errorMessage = authError,
            pendingInviteCode = pendingInviteCode,
            onGoogleSignInClick = {
                if (isSigningIn) return@AuthScreen
                isSigningIn = true
                authError = null
                scope.launch {
                    when (val outcome = GoogleAuthHelper.signInWithGoogle(activity)) {
                        is GoogleSignInOutcome.Success -> {
                            authError = null
                        }
                        GoogleSignInOutcome.Cancelled -> {
                            // User closed sheet; reset silently
                        }
                        is GoogleSignInOutcome.Failure -> {
                            authError = outcome.message
                        }
                    }
                    isSigningIn = false
                }
            }
        )
        return
    }

    // Scope ViewModel & Firestore listeners strictly to authenticated UID
    val uid = signedInUser.uid
    key(uid) {
        val viewModel: JoghdViewModel = viewModel(
            key = uid,
            factory = viewModelFactory {
                initializer { JoghdViewModel(repo = repo, currentUserId = uid) }
            }
        )
        JoghdAuthenticatedApp(
            viewModel = viewModel,
            pendingInviteCode = pendingInviteCode,
            onConsumePendingInvite = onConsumePendingInvite,
            onSignOut = {
                scope.launch {
                    GoogleAuthHelper.signOut(context)
                }
            }
        )
    }
}

@Composable
private fun JoghdAuthenticatedApp(
    viewModel: JoghdViewModel,
    pendingInviteCode: String?,
    onConsumePendingInvite: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val workspaceUiState by viewModel.workspaceUiState.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val activeGroupLedger by viewModel.activeGroupLedger.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val openCategoryId by viewModel.openCategoryId.collectAsStateWithLifecycle()
    val openGroupId by viewModel.openGroupId.collectAsStateWithLifecycle()
    val groupActiveMonth by viewModel.groupActiveMonth.collectAsStateWithLifecycle()
    val expenseModalState by viewModel.expenseModalState.collectAsStateWithLifecycle()
    val showAddCategory by viewModel.showAddCategory.collectAsStateWithLifecycle()
    val showCreateGroup by viewModel.showCreateGroup.collectAsStateWithLifecycle()
    val showJoinGroup by viewModel.showJoinGroup.collectAsStateWithLifecycle()
    val joinInviteInput by viewModel.joinInviteInput.collectAsStateWithLifecycle()
    val detailExpenseId by viewModel.detailExpenseId.collectAsStateWithLifecycle()
    val showPushIntro by viewModel.showPushIntro.collectAsStateWithLifecycle()
    val showMonthlyReceipt by viewModel.showMonthlyReceipt.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    // Open Join Group modal automatically if app was launched via invite link
    LaunchedEffect(pendingInviteCode, workspaceUiState) {
        if (!pendingInviteCode.isNullOrBlank() && workspaceUiState is WorkspaceUiState.Ready) {
            viewModel.selectTab(TabPage.GROUPS)
            viewModel.openJoinGroupModal(pendingInviteCode)
            onConsumePendingInvite()
        }
    }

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

    when (val state = workspaceUiState) {
        WorkspaceUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgPage),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = Violet, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "در حال همگام‌سازی اطلاعات…",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkSoft
                    )
                }
            }
            return
        }

        is WorkspaceUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgPage)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "خطا در اتصال آنلاین",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        fontSize = 13.sp,
                        color = BadRed,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return
        }

        is WorkspaceUiState.Ready -> {
            val currentWorkspace = state.workspace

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

            val openGroup = remember(groups, openGroupId) {
                groups.firstOrNull { it.id == openGroupId }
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
                when {
                    openGroup != null -> {
                        val ledger = activeGroupLedger ?: GroupMonthLedger(
                            groupId = openGroup.id,
                            monthKey = groupActiveMonth
                        )
                        GroupDetailScreen(
                            group = openGroup,
                            ledger = ledger,
                            activeMonth = groupActiveMonth,
                            currentUserId = viewModel.currentUserId,
                            onBack = { viewModel.openGroup(null) },
                            onChangeMonth = viewModel::changeGroupMonth,
                            onUpdateGroup = { name, emoji, tone, desc ->
                                viewModel.updateGroupInfo(openGroup, name, emoji, tone, desc)
                            },
                            onLeaveGroup = { viewModel.leaveGroup(openGroup.id) },
                            onDeleteGroup = { viewModel.deleteGroup(openGroup) },
                            onSaveIncome = { existingId, title, amount, day, note ->
                                viewModel.saveSharedIncome(openGroup.id, existingId, title, amount, day, note)
                            },
                            onDeleteIncome = { incomeId ->
                                viewModel.deleteSharedIncome(openGroup.id, incomeId)
                            },
                            onSaveExpense = { existingId, title, amount, emoji, label, pay, day, note ->
                                viewModel.saveSharedExpense(
                                    groupId = openGroup.id,
                                    existingId = existingId,
                                    title = title,
                                    amount = amount,
                                    categoryEmoji = emoji,
                                    categoryLabel = label,
                                    paymentMethod = pay,
                                    dayOfMonth = day,
                                    note = note
                                )
                            },
                            onDeleteExpense = { expenseId ->
                                viewModel.deleteSharedExpense(openGroup.id, expenseId)
                            },
                            onToast = viewModel::showToast
                        )
                    }

                    openCategory != null && openCategorySummary != null -> {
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
                    }

                    else -> {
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

                            TabPage.GROUPS -> GroupsScreen(
                                groups = groups,
                                currentUserId = viewModel.currentUserId,
                                onOpenGroup = { viewModel.openGroup(it) },
                                onCreateGroup = { viewModel.setShowCreateGroup(true) },
                                onJoinGroup = { viewModel.openJoinGroupModal() },
                                onCopyInviteLink = { groupName ->
                                    viewModel.showToast("لینک دعوت گروه «$groupName» کپی شد.")
                                }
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
                                onOpenPushIntro = { viewModel.setShowPushIntro(true) },
                                onExportBackup = {
                                    exportLauncher.launch("joghd-backup-${currentWorkspace.activeMonth}.json")
                                },
                                onImportBackup = {
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onClearAllData = viewModel::clearAllData,
                                onLogout = onSignOut,
                                onToast = viewModel::showToast
                            )
                        }

                        JoghdBottomNav(
                            activePage = activeTab,
                            onSelectPage = viewModel::selectTab,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }

                // Modals
                if (expenseModalState.open && currentWorkspace.categories.isNotEmpty()) {
                    ExpenseFormDialog(
                        categories = currentWorkspace.categories,
                        defaultCategoryId = expenseModalState.defaultCategoryId ?: currentWorkspace.categories.first().id,
                        activeMonth = currentWorkspace.activeMonth,
                        existing = expenseModalState.editing,
                        onClose = viewModel::closeExpenseModal,
                        onSave = { _, catId, title, amount, paymentMethod, expenseType, note, dayOfMonth ->
                            viewModel.saveExpense(
                                categoryId = catId,
                                title = title,
                                amount = amount,
                                paymentMethod = paymentMethod,
                                expenseType = expenseType,
                                dayOfMonth = dayOfMonth,
                                note = note.ifBlank { null }
                            )
                        }
                    )
                }

                if (showAddCategory) {
                    CategoryFormDialog(
                        onClose = { viewModel.setShowAddCategory(false) },
                        onSave = viewModel::addCategory
                    )
                }

                if (showCreateGroup) {
                    GroupFormDialog(
                        onClose = { viewModel.setShowCreateGroup(false) },
                        onSave = viewModel::createGroup
                    )
                }

                if (showJoinGroup) {
                    JoinGroupDialog(
                        initialInput = joinInviteInput,
                        onInputChange = viewModel::updateJoinInviteInput,
                        onPreviewInvite = viewModel::previewInvite,
                        onJoinGroup = viewModel::joinGroupWithCode,
                        onClose = viewModel::closeJoinGroupModal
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

                ToastBanner(
                    toast = toast,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (openCategory == null && openGroup == null) 96.dp else 28.dp)
                )
            }
        }
    }
}
