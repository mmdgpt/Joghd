package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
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
import com.example.notifications.MonthlyReportNotificationManager
import com.example.notifications.ReminderNotificationManager
import com.example.sms.BankSmsInboxSync
import com.example.sms.PendingBankSmsStore
import com.example.sms.PendingBankTransaction
import com.example.ui.components.CategoryFormDialog
import com.example.ui.components.ClassifyBankSmsDialog
import com.example.ui.components.ExpenseDetailDialog
import com.example.ui.components.ExpenseFormDialog
import com.example.ui.components.GroupFormDialog
import com.example.ui.components.JoghdBottomNav
import com.example.ui.components.JoinGroupDialog
import com.example.ui.components.MonthlyWrapUpReportDialog
import com.example.ui.components.PushIntroDialog
import com.example.ui.components.ToastBanner
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PermissionsOnboardingPrefs
import com.example.ui.screens.PermissionsOnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BadRed
import com.example.ui.theme.BgPage
import com.example.ui.theme.Ink
import com.example.ui.theme.InkSoft
import com.example.ui.theme.JoghdTheme
import com.example.ui.theme.Violet
import com.example.util.MonthlyInsightAnalyzer
import com.example.util.computeCategorySummary
import com.example.util.computeMonthSummary
import com.example.util.computeNextReminderTriggerMillis
import com.example.util.getCurrentJalaliMonthKey
import com.example.util.isValidMonthKey
import com.example.util.parseIsoTimestampMillis
import com.example.util.shiftJalaliMonth
import com.example.viewmodel.JoghdViewModel
import com.example.viewmodel.WorkspaceUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val openRemindersTrigger = MutableStateFlow(false)
    private val pendingSmsIdTrigger = MutableStateFlow<String?>(null)
    private val openMonthlyReportMonthTrigger = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ReminderNotificationManager.ensureChannel(applicationContext)
        MonthlyReportNotificationManager.ensureChannel(applicationContext)
        PendingBankSmsStore.refresh(applicationContext)
        handleIncomingIntent(intent)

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
                    openRemindersTrigger = openRemindersTrigger,
                    pendingSmsIdTrigger = pendingSmsIdTrigger,
                    openMonthlyReportMonthTrigger = openMonthlyReportMonthTrigger
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(ReminderNotificationManager.EXTRA_OPEN_REMINDERS, false)) {
            openRemindersTrigger.value = true
        }
        val smsId = intent.getStringExtra(ReminderNotificationManager.EXTRA_PENDING_SMS_ID)
        if (!smsId.isNullOrBlank()) {
            PendingBankSmsStore.refresh(applicationContext)
            pendingSmsIdTrigger.value = smsId
        }
        if (intent.getBooleanExtra(MonthlyReportNotificationManager.EXTRA_OPEN_MONTHLY_REPORT, false)) {
            val targetMonth = intent.getStringExtra(MonthlyReportNotificationManager.EXTRA_MONTHLY_REPORT_MONTH)
                ?.takeIf { isValidMonthKey(it) }
                ?: getCurrentJalaliMonthKey()
            openMonthlyReportMonthTrigger.value = targetMonth
        }
    }
}

@Composable
private fun JoghdRoot(
    activity: Activity,
    openRemindersTrigger: MutableStateFlow<Boolean>,
    pendingSmsIdTrigger: MutableStateFlow<String?>,
    openMonthlyReportMonthTrigger: MutableStateFlow<String?>
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val repo = remember(context) { FirestoreRepository(context.applicationContext) }

    var showSplash by remember { mutableStateOf(true) }
    var showInitialPermissions by remember {
        mutableStateOf(!PermissionsOnboardingPrefs.isCompleted(context))
    }
    var showPermissionsRevisit by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var hasNotificationPerm by remember {
        mutableStateOf(ReminderNotificationManager.hasNotificationPermission(context))
    }
    var hasSmsPerms by remember {
        mutableStateOf(ReminderNotificationManager.hasAllSmsPermissions(context))
    }
    var isIgnoringBattery by remember {
        mutableStateOf(ReminderNotificationManager.isIgnoringBatteryOptimizations(context))
    }

    fun refreshAllPermissions() {
        hasNotificationPerm = ReminderNotificationManager.hasNotificationPermission(context)
        hasSmsPerms = ReminderNotificationManager.hasAllSmsPermissions(context)
        isIgnoringBattery = ReminderNotificationManager.isIgnoringBatteryOptimizations(context)
        if (ReminderNotificationManager.hasSmsReceivePermission(context) &&
            !PendingBankSmsStore.isEnabled(context) &&
            (showInitialPermissions || showPermissionsRevisit)
        ) {
            PendingBankSmsStore.setEnabled(context, true)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshAllPermissions()
    }

    val onboardingSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshAllPermissions()
    }

    val onboardingNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshAllPermissions()
        if (!granted && !ReminderNotificationManager.hasNotificationPermission(context)) {
            runCatching {
                onboardingSettingsLauncher.launch(
                    ReminderNotificationManager.buildAppNotificationSettingsIntent(context)
                )
            }
        }
    }

    val onboardingSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val receiveGranted = ReminderNotificationManager.hasSmsReceivePermission(context)
        if (receiveGranted) {
            PendingBankSmsStore.setEnabled(context, true)
            scope.launch {
                withContext(Dispatchers.IO) {
                    BankSmsInboxSync.syncMissedBankSms(context, notifyIfFound = false)
                }
            }
        }
        refreshAllPermissions()
    }

    val onboardingBatchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (ReminderNotificationManager.hasSmsReceivePermission(context)) {
            PendingBankSmsStore.setEnabled(context, true)
        }
        refreshAllPermissions()
        if (!ReminderNotificationManager.isIgnoringBatteryOptimizations(context)) {
            runCatching {
                onboardingSettingsLauncher.launch(
                    ReminderNotificationManager.buildBatteryOptimizationIntent(context)
                )
            }
        }
    }

    val currentUser by GoogleAuthHelper.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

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

    if (showInitialPermissions || showPermissionsRevisit) {
        val isRevisit = !showInitialPermissions && showPermissionsRevisit
        PermissionsOnboardingScreen(
            hasNotificationPermission = hasNotificationPerm,
            hasSmsPermissions = hasSmsPerms,
            isIgnoringBatteryOptimizations = isIgnoringBattery,
            isRevisitMode = isRevisit,
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    onboardingNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    runCatching {
                        onboardingSettingsLauncher.launch(
                            ReminderNotificationManager.buildAppNotificationSettingsIntent(context)
                        )
                    }
                }
            },
            onRequestSmsPermissions = {
                onboardingSmsLauncher.launch(
                    arrayOf(
                        Manifest.permission.RECEIVE_SMS,
                        Manifest.permission.READ_SMS
                    )
                )
            },
            onRequestBatteryExemption = {
                runCatching {
                    onboardingSettingsLauncher.launch(
                        ReminderNotificationManager.buildBatteryOptimizationIntent(context)
                    )
                }
            },
            onRequestNextMissing = {
                val missingRuntime = buildList {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPerm) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (!ReminderNotificationManager.hasSmsReceivePermission(context)) {
                        add(Manifest.permission.RECEIVE_SMS)
                    }
                    if (!ReminderNotificationManager.hasSmsReadPermission(context)) {
                        add(Manifest.permission.READ_SMS)
                    }
                }
                if (missingRuntime.isNotEmpty()) {
                    onboardingBatchLauncher.launch(missingRuntime.toTypedArray())
                } else if (!isIgnoringBattery) {
                    runCatching {
                        onboardingSettingsLauncher.launch(
                            ReminderNotificationManager.buildBatteryOptimizationIntent(context)
                        )
                    }
                } else if (!hasNotificationPerm) {
                    runCatching {
                        onboardingSettingsLauncher.launch(
                            ReminderNotificationManager.buildAppNotificationSettingsIntent(context)
                        )
                    }
                }
            },
            onOpenAppSettings = {
                runCatching {
                    onboardingSettingsLauncher.launch(
                        ReminderNotificationManager.buildAppDetailsIntent(context)
                    )
                }
            },
            onComplete = {
                PermissionsOnboardingPrefs.markCompleted(context)
                if (ReminderNotificationManager.hasSmsReceivePermission(context)) {
                    PendingBankSmsStore.setEnabled(context, true)
                }
                showInitialPermissions = false
                showPermissionsRevisit = false
            }
        )
        return
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            isLoading = isSigningIn,
            errorMessage = authError,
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
            openRemindersTrigger = openRemindersTrigger,
            pendingSmsIdTrigger = pendingSmsIdTrigger,
            openMonthlyReportMonthTrigger = openMonthlyReportMonthTrigger,
            onOpenPermissionsSetup = {
                refreshAllPermissions()
                showPermissionsRevisit = true
            },
            onSignOut = {
                scope.launch {
                    ReminderNotificationManager.clearAllScheduled(context)
                    MonthlyReportNotificationManager.clearOnSignOut(context)
                    GoogleAuthHelper.signOut(context)
                }
            }
        )
    }
}

@Composable
private fun JoghdAuthenticatedApp(
    viewModel: JoghdViewModel,
    openRemindersTrigger: MutableStateFlow<Boolean>,
    pendingSmsIdTrigger: MutableStateFlow<String?>,
    openMonthlyReportMonthTrigger: MutableStateFlow<String?>,
    onOpenPermissionsSetup: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val workspaceUiState by viewModel.workspaceUiState.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val showRemindersScreen by viewModel.showRemindersScreen.collectAsStateWithLifecycle()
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
    val monthlyReportMonth by viewModel.monthlyReportMonth.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val pendingOpenReminders by openRemindersTrigger.collectAsStateWithLifecycle()
    val pendingSmsId by pendingSmsIdTrigger.collectAsStateWithLifecycle()
    val pendingMonthlyReportMonth by openMonthlyReportMonthTrigger.collectAsStateWithLifecycle()

    val pendingSmsTransactions by PendingBankSmsStore.pendingTransactions.collectAsStateWithLifecycle()
    val smsAutoDetectEnabled by PendingBankSmsStore.autoDetectEnabled.collectAsStateWithLifecycle()
    var activeClassifySms by remember { mutableStateOf<PendingBankTransaction?>(null) }
    var endOfMonthReportEnabled by remember {
        mutableStateOf(MonthlyReportNotificationManager.isFeatureEnabled(context))
    }

    var hasNotificationPermission by remember {
        mutableStateOf(ReminderNotificationManager.hasNotificationPermission(context))
    }
    var hasSmsPermission by remember {
        mutableStateOf(ReminderNotificationManager.hasSmsReceivePermission(context))
    }
    var isIgnoringBatteryOptimizations by remember {
        mutableStateOf(ReminderNotificationManager.isIgnoringBatteryOptimizations(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasNotificationPermission = ReminderNotificationManager.hasNotificationPermission(context)
        hasSmsPermission = ReminderNotificationManager.hasSmsReceivePermission(context)
        isIgnoringBatteryOptimizations = ReminderNotificationManager.isIgnoringBatteryOptimizations(context)
        PendingBankSmsStore.refresh(context)
        scope.launch {
            withContext(Dispatchers.IO) {
                BankSmsInboxSync.syncMissedBankSms(context, notifyIfFound = false)
            }
        }
    }

    LaunchedEffect(pendingOpenReminders) {
        if (pendingOpenReminders) {
            viewModel.openRemindersScreen(true)
            openRemindersTrigger.value = false
        }
    }

    LaunchedEffect(pendingSmsId) {
        val targetId = pendingSmsId
        if (!targetId.isNullOrBlank()) {
            val found = PendingBankSmsStore.getById(context, targetId)
                ?: PendingBankSmsStore.pendingTransactions.value.firstOrNull()
            if (found != null) {
                activeClassifySms = found
            }
            pendingSmsIdTrigger.value = null
        }
    }

    LaunchedEffect(pendingMonthlyReportMonth) {
        val targetMonth = pendingMonthlyReportMonth
        if (!targetMonth.isNullOrBlank()) {
            viewModel.openMonthlyReport(targetMonth)
            openMonthlyReportMonthTrigger.value = null
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || ReminderNotificationManager.hasNotificationPermission(context)
        if (hasNotificationPermission) {
            viewModel.showToast("دسترسی اعلان‌ها فعال شد!")
        } else {
            viewModel.showToast("اجازه ارسال اعلان رد شد. از تنظیمات گوشی می‌توانی فعالش کنی.", true)
        }
    }

    val smsPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasSmsPermission = (results[Manifest.permission.RECEIVE_SMS] == true) ||
            ReminderNotificationManager.hasSmsReceivePermission(context)
        hasNotificationPermission = ReminderNotificationManager.hasNotificationPermission(context)
        if (hasSmsPermission) {
            PendingBankSmsStore.setEnabled(context, true)
            scope.launch {
                withContext(Dispatchers.IO) {
                    BankSmsInboxSync.syncMissedBankSms(context, notifyIfFound = false)
                }
            }
            viewModel.showToast("تشخیص خودکار پیامک بانکی فعال شد!")
        } else {
            PendingBankSmsStore.setEnabled(context, false)
            viewModel.showToast("دسترسی خواندن پیامک دریافتی رد شد.", true)
        }
    }

    val toggleSmsAutoDetect: (Boolean) -> Unit = { enable ->
        if (!enable) {
            PendingBankSmsStore.setEnabled(context, false)
            viewModel.showToast("تشخیص خودکار پیامک بانکی غیرفعال شد.")
        } else {
            val permsToRequest = buildList {
                if (!ReminderNotificationManager.hasSmsReceivePermission(context)) {
                    add(Manifest.permission.RECEIVE_SMS)
                }
                if (!ReminderNotificationManager.hasSmsReadPermission(context)) {
                    add(Manifest.permission.READ_SMS)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !ReminderNotificationManager.hasNotificationPermission(context)
                ) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (permsToRequest.isEmpty()) {
                hasSmsPermission = true
                PendingBankSmsStore.setEnabled(context, true)
                scope.launch {
                    withContext(Dispatchers.IO) {
                        BankSmsInboxSync.syncMissedBankSms(context, notifyIfFound = false)
                    }
                }
                viewModel.showToast("تشخیص خودکار پیامک بانکی فعال شد!")
            } else {
                smsPermissionsLauncher.launch(permsToRequest.toTypedArray())
            }
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = ReminderNotificationManager.hasNotificationPermission(context)
            if (!hasNotificationPermission) {
                viewModel.showToast("اعلان برنامه از تنظیمات سیستم غیرفعال شده است.", true)
            }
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

            val activeReminderCount = remember(reminders) {
                reminders.count { it.enabled }
            }
            val nextUpcomingReminder = remember(reminders) {
                reminders
                    .filter { it.enabled }
                    .mapNotNull { r -> computeNextReminderTriggerMillis(r)?.let { t -> r to t } }
                    .minByOrNull { it.second }
                    ?.first
            }

            val activeMonthReport = remember(
                currentWorkspace.categories,
                currentWorkspace.expenses,
                currentWorkspace.activeMonth,
                currentWorkspace.profile.monthlyBudget,
                currentWorkspace.profile.name
            ) {
                MonthlyInsightAnalyzer.analyzeMonth(
                    categories = currentWorkspace.categories,
                    expenses = currentWorkspace.expenses,
                    monthKey = currentWorkspace.activeMonth,
                    monthlyBudgetCap = currentWorkspace.profile.monthlyBudget,
                    userName = currentWorkspace.profile.name
                )
            }

            // Keep device AlarmManager alarms in sync with Firestore reminders and push preference
            LaunchedEffect(reminders, currentWorkspace.profile.pushEnabled) {
                ReminderNotificationManager.syncAllReminders(
                    context = context.applicationContext,
                    reminders = reminders,
                    pushEnabled = currentWorkspace.profile.pushEnabled
                )
            }

            // Keep end-of-month Jalali wrap-up notification snapshot & alarm up to date
            LaunchedEffect(
                currentWorkspace.categories,
                currentWorkspace.expenses,
                currentWorkspace.profile.monthlyBudget,
                currentWorkspace.profile.name,
                currentWorkspace.profile.pushEnabled,
                endOfMonthReportEnabled
            ) {
                MonthlyReportNotificationManager.syncSnapshotAndSchedule(
                    context = context.applicationContext,
                    categories = currentWorkspace.categories,
                    expenses = currentWorkspace.expenses,
                    monthlyBudgetCap = currentWorkspace.profile.monthlyBudget,
                    userName = currentWorkspace.profile.name,
                    pushEnabled = currentWorkspace.profile.pushEnabled
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgPage)
            ) {
                when {
                    showRemindersScreen -> {
                        RemindersScreen(
                            reminders = reminders,
                            categories = currentWorkspace.categories,
                            pushEnabled = currentWorkspace.profile.pushEnabled,
                            hasNotificationPermission = hasNotificationPermission,
                            onBack = { viewModel.openRemindersScreen(false) },
                            onRequestPermission = requestNotificationPermission,
                            onEnablePushGlobal = {
                                scope.launch {
                                    viewModel.saveProfile(currentWorkspace.profile.copy(pushEnabled = true))
                                }
                            },
                            onSaveReminder = viewModel::saveReminder,
                            onToggleEnabled = viewModel::toggleReminderEnabled,
                            onMarkPaid = viewModel::markReminderPaid,
                            onDeleteReminder = viewModel::deleteReminder
                        )
                    }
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
                            onUpdateGroup = { name, emoji, tone, desc, monthlyBudget ->
                                viewModel.updateGroupInfo(openGroup, name, emoji, tone, desc, monthlyBudget)
                            },
                            onUpdateMonthlyBudget = { newCap ->
                                viewModel.updateGroupMonthlyBudget(openGroup, newCap)
                            },
                            onTransferOwnership = { newOwnerUid ->
                                viewModel.transferGroupOwnership(openGroup, newOwnerUid)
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
                                activeReminderCount = activeReminderCount,
                                nextUpcomingReminder = nextUpcomingReminder,
                                pendingSmsTransactions = pendingSmsTransactions,
                                hasGroups = groups.isNotEmpty(),
                                monthlyReport = activeMonthReport,
                                onChangeMonth = viewModel::changeMonth,
                                onCopyPrevRecurring = viewModel::copyPrevMonthRecurring,
                                onDismissReminder = { viewModel.dismissReminder(reminderId) },
                                onOpenReminders = { viewModel.openRemindersScreen(true) },
                                onOpenPendingSms = { activeClassifySms = it },
                                onOpenProfile = { viewModel.selectTab(TabPage.PROFILE) },
                                onOpenCategory = { viewModel.openCategory(it) },
                                onOpenExpense = { viewModel.openExpenseDetail(it) },
                                onOpenAllActivities = { viewModel.selectTab(TabPage.ACTIVITY) },
                                onAddExpense = { viewModel.openAddExpense(it) },
                                onAddCategory = { viewModel.setShowAddCategory(true) },
                                onCreateGroup = { viewModel.setShowCreateGroup(true) },
                                onJoinGroup = { viewModel.openJoinGroupModal() },
                                onOpenMonthlyReceipt = { viewModel.openMonthlyReport(currentWorkspace.activeMonth) }
                            )

                            TabPage.GROUPS -> GroupsScreen(
                                groups = groups,
                                currentUserId = viewModel.currentUserId,
                                onOpenGroup = { viewModel.openGroup(it) },
                                onCreateGroup = { viewModel.setShowCreateGroup(true) },
                                onJoinGroup = { viewModel.openJoinGroupModal() },
                                onCopyGroupCode = { groupName, code ->
                                    viewModel.showToast("کد عضویت گروه «$groupName» ($code) کپی شد.")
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
                                activeReminderCount = activeReminderCount,
                                smsAutoDetectEnabled = smsAutoDetectEnabled,
                                hasSmsPermission = hasSmsPermission,
                                isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                                pendingSmsCount = pendingSmsTransactions.size,
                                endOfMonthReportEnabled = endOfMonthReportEnabled,
                                onSaveProfile = viewModel::saveProfile,
                                onOpenReminders = { viewModel.openRemindersScreen(true) },
                                onOpenPushIntro = { viewModel.setShowPushIntro(true) },
                                onToggleEndOfMonthReport = { enabled ->
                                    endOfMonthReportEnabled = enabled
                                    MonthlyReportNotificationManager.setFeatureEnabled(
                                        context = context.applicationContext,
                                        enabled = enabled,
                                        pushEnabled = currentWorkspace.profile.pushEnabled || enabled
                                    )
                                    if (enabled && !hasNotificationPermission) {
                                        requestNotificationPermission()
                                    }
                                    viewModel.showToast(
                                        if (enabled) "اعلان گزارش پایان ماه فعال شد!"
                                        else "اعلان گزارش پایان ماه غیرفعال شد."
                                    )
                                },
                                onOpenMonthlyReport = { viewModel.openMonthlyReport(currentWorkspace.activeMonth) },
                                onToggleSmsAutoDetect = toggleSmsAutoDetect,
                                onOpenPermissionsSetup = onOpenPermissionsSetup,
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
                        groups = groups,
                        defaultCategoryId = expenseModalState.defaultCategoryId ?: currentWorkspace.categories.first().id,
                        activeMonth = currentWorkspace.activeMonth,
                        existing = expenseModalState.editing,
                        onCreateGroup = { viewModel.setShowCreateGroup(true) },
                        onClose = viewModel::closeExpenseModal,
                        onSave = { _, catId, grpId, title, amount, paymentMethod, expenseType, note, dayOfMonth ->
                            viewModel.saveExpense(
                                categoryId = catId,
                                groupId = grpId,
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
                    val linkedGroup = groups.firstOrNull { it.id == detailExpense.groupId }
                        ?: groups.firstOrNull { grp -> detailExpense.note?.contains("گروه ${grp.name}") == true }
                    ExpenseDetailDialog(
                        expense = detailExpense,
                        category = currentWorkspace.categories.firstOrNull { it.id == detailExpense.categoryId },
                        group = linkedGroup,
                        onClose = { viewModel.openExpenseDetail(null) },
                        onEdit = { viewModel.openEditExpense(detailExpense) },
                        onDelete = { viewModel.deleteExpense(detailExpense.id) }
                    )
                }

                if (showPushIntro) {
                    PushIntroDialog(
                        onEnable = {
                            if (!hasNotificationPermission) {
                                requestNotificationPermission()
                            }
                            scope.launch {
                                viewModel.saveProfile(currentWorkspace.profile.copy(pushEnabled = true))
                                viewModel.setShowPushIntro(false)
                                viewModel.openRemindersScreen(true)
                            }
                        },
                        onSkip = { viewModel.setShowPushIntro(false) }
                    )
                }

                if (showMonthlyReceipt) {
                    val reportTargetMonth = monthlyReportMonth ?: currentWorkspace.activeMonth
                    val modalReport = remember(
                        currentWorkspace.categories,
                        currentWorkspace.expenses,
                        reportTargetMonth,
                        currentWorkspace.profile.monthlyBudget,
                        currentWorkspace.profile.name
                    ) {
                        MonthlyInsightAnalyzer.analyzeMonth(
                            categories = currentWorkspace.categories,
                            expenses = currentWorkspace.expenses,
                            monthKey = reportTargetMonth,
                            monthlyBudgetCap = currentWorkspace.profile.monthlyBudget,
                            userName = currentWorkspace.profile.name
                        )
                    }
                    MonthlyWrapUpReportDialog(
                        userName = currentWorkspace.profile.name,
                        report = modalReport,
                        endOfMonthNotifEnabled = endOfMonthReportEnabled && currentWorkspace.profile.pushEnabled,
                        onChangeMonth = viewModel::shiftMonthlyReportMonth,
                        onClose = viewModel::closeMonthlyReport,
                        onCopied = { viewModel.showToast("متن گزارش هوشمند ماهانه کپی شد.") }
                    )
                }

                val classifyTarget = activeClassifySms
                if (classifyTarget != null) {
                    ClassifyBankSmsDialog(
                        transaction = classifyTarget,
                        categories = currentWorkspace.categories,
                        groups = groups,
                        onCreateGroup = { viewModel.setShowCreateGroup(true) },
                        onDismiss = { activeClassifySms = null },
                        onIgnoreTransaction = { txId ->
                            PendingBankSmsStore.remove(context, txId)
                            activeClassifySms = null
                            viewModel.showToast("پیامک بانکی نادیده گرفته شد.")
                        },
                        onSaveWithdrawal = { txId, catId, grpId, bankName, reason, amount, payMethod, expType, note, onDone ->
                            viewModel.recordSmsWithdrawal(
                                categoryId = catId,
                                groupId = grpId,
                                bankName = bankName,
                                reason = reason,
                                amount = amount,
                                paymentMethod = payMethod,
                                expenseType = expType,
                                note = note,
                                onSuccess = {
                                    onDone(null)
                                    PendingBankSmsStore.remove(context, txId)
                                    activeClassifySms = null
                                },
                                onError = { err ->
                                    onDone(err)
                                }
                            )
                        },
                        onSaveDeposit = { txId, bankName, reason, amount, addBudget, groupId, note, onDone ->
                            viewModel.recordSmsDeposit(
                                bankName = bankName,
                                reason = reason,
                                amount = amount,
                                addToMonthlyBudget = addBudget,
                                targetGroupId = groupId,
                                note = note,
                                onSuccess = {
                                    onDone(null)
                                    PendingBankSmsStore.remove(context, txId)
                                    activeClassifySms = null
                                },
                                onError = { err ->
                                    onDone(err)
                                }
                            )
                        }
                    )
                }

                if (showCreateGroup) {
                    GroupFormDialog(
                        onClose = { viewModel.setShowCreateGroup(false) },
                        onSave = { name, emoji, tone, desc, monthlyBudget ->
                            viewModel.createGroup(
                                name = name,
                                emoji = emoji,
                                tone = tone,
                                description = desc,
                                monthlyBudget = monthlyBudget,
                                navigateAfterCreate = !expenseModalState.open && activeClassifySms == null
                            )
                        }
                    )
                }

                ToastBanner(
                    toast = toast,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            bottom = if (openCategory == null && openGroup == null && !showRemindersScreen) 96.dp else 28.dp
                        )
                )
            }
        }
    }
}
