import { useEffect, useMemo, useState } from 'react';
import { AlertCircle, CheckCircle2 } from 'lucide-react';
import type {
  CategoryTone,
  Expense,
  ExpenseType,
  PaymentMethod,
  TabPage,
  UserProfile,
  WorkspaceState,
} from './types';
import { api, ApiError } from './utils/api';
import {
  computeCategorySummary,
  computeMonthSummary,
  shiftJalaliMonth,
  toPersianDigits,
} from './utils/finance';
import { SplashScreen } from './components/SplashScreen';
import { AuthScreen } from './components/AuthScreen';
import { BottomNav } from './components/BottomNav';
import { HomePage } from './components/HomePage';
import { CategoriesPage } from './components/CategoriesPage';
import { CategoryDetailPage } from './components/CategoryDetailPage';
import { ActivityPage } from './components/ActivityPage';
import { ProfilePage } from './components/ProfilePage';
import {
  CategoryFormModal,
  ExpenseDetailModal,
  ExpenseFormModal,
  MonthlyReceiptSheet,
  PushIntroModal,
} from './components/Modals';

export default function App() {
  const skipSplashParam = useMemo(() => {
    if (typeof window === 'undefined') return false;
    return new URLSearchParams(window.location.search).get('autostart') === '1';
  }, []);

  const [showSplash, setShowSplash] = useState(!skipSplashParam);
  // Bearer token is held strictly in React memory (never localStorage/sessionStorage)
  const [token, setToken] = useState<string | null>(null);
  const [workspace, setWorkspace] = useState<WorkspaceState | null>(null);
  const [activeTab, setActiveTab] = useState<TabPage>('home');
  const [openCategoryId, setOpenCategoryId] = useState<string | null>(null);

  // Modal states
  const [expenseModalState, setExpenseModalState] = useState<{
    open: boolean;
    defaultCategoryId?: string;
    editing?: Expense | null;
  }>({ open: false });
  const [showAddCategory, setShowAddCategory] = useState(false);
  const [detailExpenseId, setDetailExpenseId] = useState<string | null>(null);
  const [showPushIntro, setShowPushIntro] = useState(false);
  const [showMonthlyReceipt, setShowMonthlyReceipt] = useState(false);

  // Toast feedback
  const [toast, setToast] = useState<{ message: string; isError?: boolean } | null>(null);

  const showToast = (message: string, isError = false) => {
    setToast({ message, isError });
  };

  useEffect(() => {
    if (!toast) return;
    const timer = window.setTimeout(() => setToast(null), 2800);
    return () => window.clearTimeout(timer);
  }, [toast]);

  useEffect(() => {
    if (!showSplash) return;
    const timer = window.setTimeout(() => setShowSplash(false), 1100);
    return () => window.clearTimeout(timer);
  }, [showSplash]);

  const handleApiError = (err: unknown, fallbackMessage: string) => {
    if (err instanceof ApiError) {
      if (err.status === 401) {
        setToken(null);
        setWorkspace(null);
        setOpenCategoryId(null);
        setActiveTab('home');
      }
      showToast(err.message, true);
      return;
    }
    showToast(fallbackMessage, true);
  };

  // Derived data when authenticated
  const monthSummary = useMemo(() => {
    if (!workspace) return null;
    return computeMonthSummary(
      workspace.categories,
      workspace.expenses,
      workspace.activeMonth,
      workspace.profile.monthlyBudget
    );
  }, [workspace]);

  const monthExpenses = useMemo(() => {
    if (!workspace) return [];
    return workspace.expenses
      .filter((e) => e.monthKey === workspace.activeMonth)
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  }, [workspace]);

  const prevMonthKey = useMemo(
    () => (workspace ? shiftJalaliMonth(workspace.activeMonth, -1) : ''),
    [workspace]
  );

  const prevMonthRecurringCount = useMemo(() => {
    if (!workspace) return 0;
    return workspace.expenses.filter(
      (e) => e.monthKey === prevMonthKey && e.expenseType === 'recurring'
    ).length;
  }, [workspace, prevMonthKey]);

  const monthActivities = useMemo(() => {
    if (!workspace) return [];
    return workspace.activities
      .filter((a) => a.monthKey === workspace.activeMonth)
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  }, [workspace]);

  const openCategory = useMemo(
    () => workspace?.categories.find((c) => c.id === openCategoryId) ?? null,
    [workspace, openCategoryId]
  );

  const openCategorySummary = useMemo(() => {
    if (!workspace || !openCategory) return null;
    return computeCategorySummary(openCategory, workspace.expenses, workspace.activeMonth);
  }, [workspace, openCategory]);

  const openCategoryExpenses = useMemo(() => {
    if (!openCategory) return [];
    return monthExpenses.filter((e) => e.categoryId === openCategory.id);
  }, [openCategory, monthExpenses]);

  const detailExpense = useMemo(
    () => workspace?.expenses.find((e) => e.id === detailExpenseId) ?? null,
    [workspace, detailExpenseId]
  );

  /* ================= Handlers ================= */
  const handleAuthenticated = (
    newToken: string,
    newWorkspace: WorkspaceState,
    isNewAccount: boolean
  ) => {
    setToken(newToken);
    setWorkspace(newWorkspace);
    setActiveTab('home');
    setOpenCategoryId(null);
    showToast(
      isNewAccount
        ? `خوش اومدی ${newWorkspace.profile.name}! حسابت با موفقیت ساخته شد.`
        : `خوش برگشتی ${newWorkspace.profile.name}!`
    );
  };

  const handleChangeMonth = async (monthKey: string) => {
    if (!token) return;
    try {
      const res = await api.setActiveMonth(token, monthKey);
      setWorkspace(res.workspace);
    } catch (err) {
      handleApiError(err, 'تغییر ماه انجام نشد.');
    }
  };

  const handleCopyPrevRecurring = async () => {
    if (!token || !workspace) return;
    try {
      const res = await api.copyRecurringExpenses(token, prevMonthKey, workspace.activeMonth);
      setWorkspace(res.workspace);
      showToast(`${toPersianDigits(res.copiedCount)} هزینه ثابت از ماه قبل کپی شد.`);
    } catch (err) {
      handleApiError(err, 'کپی مخارج ثابت انجام نشد.');
    }
  };

  const handleDismissReminder = async (reminderId: string) => {
    if (!token) return;
    try {
      const res = await api.dismissReminder(token, reminderId);
      setWorkspace(res.workspace);
    } catch (err) {
      handleApiError(err, 'بستن یادآور انجام نشد.');
    }
  };

  const handleSaveExpense = async (payload: {
    id?: string;
    categoryId: string;
    title: string;
    amount: number;
    paymentMethod: PaymentMethod;
    expenseType: ExpenseType;
    note: string;
    dayOfMonth: number;
  }) => {
    if (!token || !workspace) return;
    try {
      if (payload.id) {
        const res = await api.updateExpense(token, payload.id, {
          categoryId: payload.categoryId,
          title: payload.title,
          amount: payload.amount,
          paymentMethod: payload.paymentMethod,
          expenseType: payload.expenseType,
          note: payload.note,
          dayOfMonth: payload.dayOfMonth,
        });
        setWorkspace(res.workspace);
        showToast('تغییرات خرج ذخیره شد.');
      } else {
        const res = await api.createExpense(token, {
          categoryId: payload.categoryId,
          monthKey: workspace.activeMonth,
          title: payload.title,
          amount: payload.amount,
          paymentMethod: payload.paymentMethod,
          expenseType: payload.expenseType,
          note: payload.note,
          dayOfMonth: payload.dayOfMonth,
        });
        setWorkspace(res.workspace);
        const cat = res.workspace.categories.find((c) => c.id === payload.categoryId);
        showToast(`خرج در «${cat?.name ?? 'دسته'}» ثبت شد.`);
      }
      setExpenseModalState({ open: false });
    } catch (err) {
      handleApiError(err, 'ثبت خرج انجام نشد.');
    }
  };

  const handleDeleteExpense = async (expenseId: string) => {
    if (!token) return;
    try {
      const res = await api.deleteExpense(token, expenseId);
      setWorkspace(res.workspace);
      setDetailExpenseId(null);
      showToast('خرج با موفقیت حذف شد.');
    } catch (err) {
      handleApiError(err, 'حذف خرج انجام نشد.');
    }
  };

  const handleAddCategory = async (payload: {
    name: string;
    emoji: string;
    tone: CategoryTone;
    monthlyBudget: number;
    description: string;
  }) => {
    if (!token) return;
    try {
      const res = await api.createCategory(token, payload);
      setWorkspace(res.workspace);
      setShowAddCategory(false);
      showToast(`دسته «${payload.name}» ساخته شد.`);
    } catch (err) {
      handleApiError(err, 'ساخت دسته انجام نشد.');
    }
  };

  const handleUpdateCategory = async (
    categoryId: string,
    updates: {
      name: string;
      emoji: string;
      tone: CategoryTone;
      monthlyBudget: number;
      description: string;
    }
  ) => {
    if (!token) return;
    try {
      const res = await api.updateCategory(token, categoryId, updates);
      setWorkspace(res.workspace);
      showToast('تغییرات دسته ذخیره شد.');
    } catch (err) {
      handleApiError(err, 'ویرایش دسته انجام نشد.');
    }
  };

  const handleDeleteCategory = async (categoryId: string) => {
    if (!token) return;
    try {
      const res = await api.deleteCategory(token, categoryId);
      setWorkspace(res.workspace);
      setOpenCategoryId(null);
      showToast('دسته حذف شد.');
    } catch (err) {
      handleApiError(err, 'حذف دسته انجام نشد.');
    }
  };

  const handleSaveProfile = async (updated: UserProfile) => {
    if (!token) return;
    try {
      const res = await api.updateProfile(token, updated);
      setWorkspace(res.workspace);
      showToast('تغییرات پروفایل ذخیره شد.');
    } catch (err) {
      handleApiError(err, 'ذخیره پروفایل انجام نشد.');
    }
  };

  const handleChangePassword = async (
    currentPassword: string,
    newPassword: string
  ): Promise<boolean> => {
    if (!token) return false;
    try {
      await api.changePassword(token, { currentPassword, newPassword });
      showToast('رمز عبور با موفقیت تغییر کرد.');
      return true;
    } catch (err) {
      handleApiError(err, 'تغییر رمز عبور انجام نشد.');
      return false;
    }
  };

  const handleExportBackup = () => {
    if (!workspace) return;
    try {
      const backupPayload = {
        exportedAt: new Date().toISOString(),
        monthlyBudget: workspace.profile.monthlyBudget,
        categories: workspace.categories,
        expenses: workspace.expenses,
      };
      const blob = new Blob([JSON.stringify(backupPayload, null, 2)], {
        type: 'application/json',
      });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `joghd-backup-${workspace.activeMonth}.json`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
      showToast('فایل پشتیبان دانلود شد.');
    } catch {
      showToast('خطا در ساخت فایل پشتیبان.', true);
    }
  };

  const handleImportBackup = async (fileContent: string) => {
    if (!token) return;
    try {
      const parsed = JSON.parse(fileContent) as {
        categories?: unknown[];
        expenses?: unknown[];
        monthlyBudget?: number;
      };
      if (!Array.isArray(parsed.categories) || !Array.isArray(parsed.expenses)) {
        showToast('فرمت فایل پشتیبان معتبر نیست.', true);
        return;
      }
      const res = await api.importBackup(token, {
        categories: parsed.categories,
        expenses: parsed.expenses,
        monthlyBudget: typeof parsed.monthlyBudget === 'number' ? parsed.monthlyBudget : undefined,
      });
      setWorkspace(res.workspace);
      showToast('فایل پشتیبان با موفقیت بازیابی شد.');
    } catch (err) {
      handleApiError(err, 'بازیابی فایل پشتیبان ناموفق بود.');
    }
  };

  const handleClearAllData = async () => {
    if (!token) return;
    try {
      const res = await api.clearAllData(token);
      setWorkspace(res.workspace);
      setOpenCategoryId(null);
      showToast('تمام اطلاعات مالی حسابت پاک شد.');
    } catch (err) {
      handleApiError(err, 'پاک‌سازی اطلاعات انجام نشد.');
    }
  };

  const handleLogout = async () => {
    if (token) {
      try {
        await api.logout(token);
      } catch {
        // Proceed with local sign-out even if server logout fails
      }
    }
    setToken(null);
    setWorkspace(null);
    setOpenCategoryId(null);
    setActiveTab('home');
    showToast('از حسابت خارج شدی.');
  };

  /* ================= Render Gates ================= */
  if (showSplash) {
    return <SplashScreen onSkip={() => setShowSplash(false)} />;
  }

  if (!token || !workspace || !monthSummary) {
    return (
      <>
        <AuthScreen onAuthenticated={handleAuthenticated} />
        {toast && (
          <div
            role={toast.isError ? 'alert' : 'status'}
            className={`fixed bottom-6 right-1/2 translate-x-1/2 z-[100] max-w-[calc(100vw-32px)] rounded-[16px] px-4 py-3 text-[13px] font-bold text-white inline-flex items-center gap-2 shadow-[0_10px_28px_rgba(27,42,78,0.25)] ${
              toast.isError ? 'bg-[#B3261E]' : 'bg-[#1B2A4E]'
            }`}
          >
            {toast.isError ? (
              <AlertCircle className="w-4 h-4 shrink-0" />
            ) : (
              <CheckCircle2 className="w-4 h-4 shrink-0 text-[#9FE8C3]" />
            )}
            <span>{toast.message}</span>
          </div>
        )}
      </>
    );
  }

  const reminderId = `rem-${workspace.activeMonth}`;
  const showReminder =
    !workspace.dismissedReminderIds.includes(reminderId) && workspace.categories.length > 0;

  return (
    <div className="min-h-dvh bg-[#F4F5FA] text-[#1B2A4E]">
      <div className="max-w-[768px] mx-auto min-h-dvh bg-[#F4F5FA] shadow-[0_0_0_1px_rgba(27,42,78,0.04)]">
        <main>
          {openCategory && openCategorySummary ? (
            <CategoryDetailPage
              summary={openCategorySummary}
              expenses={openCategoryExpenses}
              activeMonth={workspace.activeMonth}
              onBack={() => setOpenCategoryId(null)}
              onAddExpense={() =>
                setExpenseModalState({ open: true, defaultCategoryId: openCategory.id })
              }
              onOpenExpense={(id) => setDetailExpenseId(id)}
              onUpdateCategory={handleUpdateCategory}
              onDeleteCategory={handleDeleteCategory}
            />
          ) : (
            <>
              {activeTab === 'home' && (
                <HomePage
                  profile={workspace.profile}
                  summary={monthSummary}
                  categories={workspace.categories}
                  recentExpenses={monthExpenses}
                  activeMonth={workspace.activeMonth}
                  prevMonthRecurringCount={prevMonthRecurringCount}
                  showReminder={showReminder}
                  onChangeMonth={handleChangeMonth}
                  onCopyPrevRecurring={handleCopyPrevRecurring}
                  onDismissReminder={() => handleDismissReminder(reminderId)}
                  onOpenProfile={() => setActiveTab('profile')}
                  onOpenCategory={(id) => setOpenCategoryId(id)}
                  onOpenExpense={(id) => setDetailExpenseId(id)}
                  onOpenAllActivities={() => setActiveTab('activity')}
                  onAddExpense={(catId) => {
                    if (workspace.categories.length === 0) {
                      setShowAddCategory(true);
                    } else {
                      setExpenseModalState({
                        open: true,
                        defaultCategoryId: catId ?? workspace.categories[0].id,
                      });
                    }
                  }}
                  onAddCategory={() => setShowAddCategory(true)}
                  onOpenMonthlyReceipt={() => setShowMonthlyReceipt(true)}
                />
              )}

              {activeTab === 'categories' && (
                <CategoriesPage
                  activeMonth={workspace.activeMonth}
                  summaries={monthSummary.categorySummaries}
                  totalBudget={monthSummary.totalBudget}
                  totalSpent={monthSummary.totalSpent}
                  onOpenCategory={(id) => setOpenCategoryId(id)}
                  onAddCategory={() => setShowAddCategory(true)}
                />
              )}

              {activeTab === 'activity' && (
                <ActivityPage
                  activities={monthActivities}
                  categories={workspace.categories}
                  activeMonth={workspace.activeMonth}
                  onOpenExpense={(id) => setDetailExpenseId(id)}
                />
              )}

              {activeTab === 'profile' && (
                <ProfilePage
                  profile={workspace.profile}
                  onSaveProfile={handleSaveProfile}
                  onChangePassword={handleChangePassword}
                  onOpenPushIntro={() => setShowPushIntro(true)}
                  onExportBackup={handleExportBackup}
                  onImportBackup={handleImportBackup}
                  onClearAllData={handleClearAllData}
                  onLogout={handleLogout}
                  onToast={showToast}
                />
              )}

              <BottomNav
                activePage={activeTab}
                onSelectPage={(page) => {
                  setOpenCategoryId(null);
                  setActiveTab(page);
                }}
              />
            </>
          )}
        </main>
      </div>

      {/* Modals & Sheets */}
      {expenseModalState.open && workspace.categories.length > 0 && (
        <ExpenseFormModal
          categories={workspace.categories}
          defaultCategoryId={
            expenseModalState.defaultCategoryId ?? workspace.categories[0].id
          }
          activeMonth={workspace.activeMonth}
          existing={expenseModalState.editing}
          onClose={() => setExpenseModalState({ open: false })}
          onSave={handleSaveExpense}
        />
      )}

      {showAddCategory && (
        <CategoryFormModal
          onClose={() => setShowAddCategory(false)}
          onSave={handleAddCategory}
        />
      )}

      {detailExpense && (
        <ExpenseDetailModal
          expense={detailExpense}
          category={workspace.categories.find((c) => c.id === detailExpense.categoryId)}
          onClose={() => setDetailExpenseId(null)}
          onEdit={() => {
            const toEdit = detailExpense;
            setDetailExpenseId(null);
            setExpenseModalState({
              open: true,
              defaultCategoryId: toEdit.categoryId,
              editing: toEdit,
            });
          }}
          onDelete={() => handleDeleteExpense(detailExpense.id)}
        />
      )}

      {showPushIntro && (
        <PushIntroModal
          onEnable={async () => {
            await handleSaveProfile({ ...workspace.profile, pushEnabled: true });
            setShowPushIntro(false);
          }}
          onSkip={() => setShowPushIntro(false)}
        />
      )}

      {showMonthlyReceipt && (
        <MonthlyReceiptSheet
          userName={workspace.profile.name}
          summary={monthSummary}
          onClose={() => setShowMonthlyReceipt(false)}
          onCopied={() => showToast('متن رسید ماهانه کپی شد.')}
        />
      )}

      {/* Toast Notification */}
      {toast && (
        <div
          role={toast.isError ? 'alert' : 'status'}
          className={`fixed bottom-[102px] right-1/2 translate-x-1/2 z-[100] max-w-[calc(100vw-32px)] rounded-[16px] px-4 py-3 text-[13px] font-bold text-white inline-flex items-center gap-2 shadow-[0_10px_28px_rgba(27,42,78,0.25)] ${
            toast.isError ? 'bg-[#B3261E]' : 'bg-[#1B2A4E]'
          }`}
        >
          {toast.isError ? (
            <AlertCircle className="w-4 h-4 shrink-0" />
          ) : (
            <CheckCircle2 className="w-4 h-4 shrink-0 text-[#9FE8C3]" />
          )}
          <span>{toast.message}</span>
        </div>
      )}
    </div>
  );
}
