import {
  Bell,
  ChevronLeft,
  ChevronRight,
  CopyPlus,
  FileText,
  Plus,
  ReceiptText,
  X,
} from 'lucide-react';
import type { Category, Expense, HomeMoodState, MonthSummary, UserProfile } from '../types';
import { CATEGORY_TONE_BG, OWL_ASSETS } from '../data/seed';
import {
  formatRelativePersianDate,
  formatToman,
  getMonthLabel,
  PAYMENT_METHOD_LABELS,
  shiftJalaliMonth,
  toPersianDigits,
} from '../utils/finance';
import { OwlAvatar, OwlMascotImage } from './OwlAvatar';

interface HomePageProps {
  profile: UserProfile;
  summary: MonthSummary;
  categories: Category[];
  recentExpenses: Expense[];
  activeMonth: string;
  prevMonthRecurringCount: number;
  showReminder: boolean;
  onChangeMonth: (monthKey: string) => void;
  onCopyPrevRecurring: () => void;
  onDismissReminder: () => void;
  onOpenProfile: () => void;
  onOpenCategory: (categoryId: string) => void;
  onOpenExpense: (expenseId: string) => void;
  onOpenAllActivities: () => void;
  onAddExpense: (categoryId?: string) => void;
  onAddCategory: () => void;
  onOpenMonthlyReceipt: () => void;
}

const MOOD_COPY: Record<
  HomeMoodState,
  { title: string; image: string }
> = {
  'no-expenses': {
    title: 'پروندهٔ این ماهت هنوز سفیده!',
    image: OWL_ASSETS.healthy,
  },
  settled: {
    title: 'بودجه ماهت کاملاً روبه‌راهه!',
    image: OWL_ASSETS.settled,
  },
  healthy: {
    title: 'جغد حواسش به جیبت هست!',
    image: OWL_ASSETS.healthy,
  },
  warning: {
    title: 'کم‌کم نزدیک سقف بودجه‌ای!',
    image: OWL_ASSETS.overbudget,
  },
  overbudget: {
    title: 'خرجت از بودجه زده بالا!',
    image: OWL_ASSETS.overbudget,
  },
};

export function HomePage({
  profile,
  summary,
  categories,
  recentExpenses,
  activeMonth,
  prevMonthRecurringCount,
  showReminder,
  onChangeMonth,
  onCopyPrevRecurring,
  onDismissReminder,
  onOpenProfile,
  onOpenCategory,
  onOpenExpense,
  onOpenAllActivities,
  onAddExpense,
  onAddCategory,
  onOpenMonthlyReceipt,
}: HomePageProps) {
  const moodInfo = MOOD_COPY[summary.mood];
  const monthLabel = getMonthLabel(activeMonth);
  const categoryMap = new Map(categories.map((c) => [c.id, c]));

  const hasCategories = categories.length > 0;
  const topCategories = summary.categorySummaries.filter((c) => c.spent > 0).slice(0, 4);

  return (
    <div className="w-full max-w-[768px] mx-auto px-4 pt-5 pb-32">
      {/* Header matching mh-home-header */}
      <header className="flex items-center justify-between gap-3 min-h-[56px] mb-4">
        <div className="min-w-0">
          <h1 className="text-[20px] sm:text-[22px] font-extrabold leading-snug text-[#1B2A4E] truncate">
            صفحه دخل و خرج {profile.name}
          </h1>
          <div className="mt-1 flex items-center gap-1.5 text-[12px] text-[#646B84]">
            <span>مدیریت مخارج ماهانه</span>
            <span aria-hidden="true">·</span>
            <span>{monthLabel}</span>
          </div>
        </div>

        <button
          type="button"
          onClick={onOpenProfile}
          aria-label="باز کردن پروفایل"
          className="rounded-full focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#5B3FD6] shrink-0"
        >
          <OwlAvatar avatarId={profile.avatarId} size="lg" />
        </button>
      </header>

      {/* Dynamic Jalali Month Stepper (supports any month/year) */}
      <div
        role="group"
        aria-label="انتخاب ماه"
        className="flex items-center justify-between gap-2 rounded-[20px] bg-white p-1.5 mb-4 shadow-[0_1px_3px_rgba(27,42,78,0.06)]"
      >
        <button
          type="button"
          onClick={() => onChangeMonth(shiftJalaliMonth(activeMonth, -1))}
          aria-label="ماه قبل"
          className="min-w-[44px] min-h-[42px] px-3 rounded-[14px] text-[#646B84] hover:bg-[#F4F5FA] hover:text-[#1B2A4E] inline-flex items-center gap-1 text-[13px] font-bold transition-colors"
        >
          <ChevronRight className="w-4 h-4" />
          <span className="hidden sm:inline">ماه قبل</span>
        </button>

        <strong className="text-[15px] font-extrabold text-[#1B2A4E] text-center">
          {monthLabel}
        </strong>

        <button
          type="button"
          onClick={() => onChangeMonth(shiftJalaliMonth(activeMonth, 1))}
          aria-label="ماه بعد"
          className="min-w-[44px] min-h-[42px] px-3 rounded-[14px] text-[#646B84] hover:bg-[#F4F5FA] hover:text-[#1B2A4E] inline-flex items-center gap-1 text-[13px] font-bold transition-colors"
        >
          <span className="hidden sm:inline">ماه بعد</span>
          <ChevronLeft className="w-4 h-4" />
        </button>
      </div>

      {/* Dismissible alert banner when recurring bills or near-limit warnings exist */}
      {showReminder && hasCategories && (summary.overBudgetCategories.length > 0 || summary.recurringTotal > 0) && (
        <section
          aria-label="یادآور ماهانه"
          className="mb-4 rounded-[24px] bg-white px-4 py-3.5 flex items-center gap-3 shadow-[0_1px_3px_rgba(27,42,78,0.06)]"
        >
          <span className="w-12 h-12 rounded-[16px] bg-[#EEE9FF] text-[#5B3DF5] flex items-center justify-center shrink-0">
            <Bell className="w-6 h-6" />
          </span>
          <div className="flex-1 min-w-0 text-right">
            <h2 className="text-[15px] font-extrabold text-[#1B2A4E] leading-snug">
              {summary.overBudgetCategories.length > 0
                ? `هشدار بودجه در ${toPersianDigits(summary.overBudgetCategories.length)} دسته`
                : `مخارج ثابت ${monthLabel}`}
            </h2>
            <p className="text-[12px] text-[#646B84] leading-relaxed mt-0.5">
              {summary.overBudgetCategories.length > 0
                ? `دسته «${summary.overBudgetCategories[0].category.name}» از سقف بودجه ماهانه عبور کرده است.`
                : `تا الان ${formatToman(summary.recurringTotal)} تومان هزینه ثابت ماهانه ثبت شده است.`}
            </p>
          </div>
          <button
            type="button"
            onClick={onDismissReminder}
            aria-label="بستن یادآور"
            className="w-11 h-11 rounded-full flex items-center justify-center text-[#646B84] hover:bg-[#F4F5FA] shrink-0"
          >
            <X className="w-5 h-5" />
          </button>
        </section>
      )}

      {!hasCategories ? (
        /* Clean empty state for brand-new accounts */
        <section className="flex flex-col items-center justify-center text-center py-10 px-4">
          <div className="w-52 h-52 rounded-full bg-[radial-gradient(circle_at_50%_45%,#D8C7F6_0%,#F4F5FA_72%)] flex items-center justify-center mb-3">
            <OwlMascotImage
              src={OWL_ASSETS.healthy}
              alt="جغد منتظر اولین دسته"
              blend="lavender"
              className="w-48 h-48"
            />
          </div>
          <h2 className="text-[25px] font-extrabold text-[#1B2A4E] leading-tight">
            هنوز هیچ خرجی
            <br />
            زیر نظر جغد نیست!
          </h2>
          <p className="mt-3 max-w-[310px] text-[14px] leading-7 text-[#454C66]">
            اولین دسته‌بندی خرج‌هات (مثل خانه، خوراک یا رفت‌وآمد) رو بساز تا مدیریت بودجه {monthLabel} شروع بشه.
          </p>
          <div className="mt-6 flex flex-col sm:flex-row items-center gap-2.5 w-full max-w-[340px]">
            <button
              type="button"
              onClick={onAddCategory}
              className="w-full min-h-[54px] px-6 rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[15px] font-extrabold inline-flex items-center justify-center gap-2 transition-colors"
            >
              <Plus className="w-5 h-5" />
              ساخت اولین دسته
            </button>
          </div>
        </section>
      ) : (
        <>
          {/* Signature Lavender Hero Mood Card matching mh-home-summary */}
          <section
            aria-label="خلاصه مخارج ماهانه"
            className="rounded-[32px] bg-[radial-gradient(circle_at_50%_20%,#D4C1F2_0%,#E4DCFF_52%)] px-4 py-4 sm:p-5 mb-5 text-center"
          >
            <OwlMascotImage
              src={moodInfo.image}
              alt={moodInfo.title}
              blend="lavender"
              className="w-[162px] h-[162px] sm:w-[190px] sm:h-[190px] mx-auto mb-2"
            />

            <h2 className="text-[22px] sm:text-[25px] font-extrabold text-[#1B2A4E] leading-snug">
              {moodInfo.title}
            </h2>

            <p className="mt-1.5 mb-3.5 text-[13px] leading-relaxed text-[#454C66] max-w-[440px] mx-auto">
              {summary.mood === 'no-expenses' ? (
                <>
                  در {monthLabel} هنوز خرجی ثبت نشده. با اولین خرج، حساب‌وکتاب ماه شروع می‌شه.
                </>
              ) : summary.totalBudget === 0 ? (
                <>
                  در {monthLabel} تا الان{' '}
                  <strong className="font-extrabold text-[#1B2A4E] tabular-nums">
                    {formatToman(summary.totalSpent)} تومان
                  </strong>{' '}
                  خرج ثبت کردی. برای کنترل دقیق‌تر، سقف بودجه رو در پروفایل تنظیم کن.
                </>
              ) : summary.remaining >= 0 ? (
                <>
                  در {monthLabel} تا الان{' '}
                  <strong className="font-extrabold text-[#1B2A4E] tabular-nums">
                    {toPersianDigits(summary.percentUsed)}٪
                  </strong>{' '}
                  از بودجه{' '}
                  <strong className="font-extrabold text-[#1B2A4E] tabular-nums">
                    {formatToman(summary.totalBudget)} تومانی
                  </strong>{' '}
                  رو خرج کردی.
                </>
              ) : (
                <>
                  در {monthLabel} به اندازه{' '}
                  <strong className="font-extrabold text-[#C4323A] tabular-nums">
                    {formatToman(Math.abs(summary.remaining))} تومان
                  </strong>{' '}
                  از سقف بودجه ماهانه عبور کردی؛ وقت ترمز گرفتنه!
                </>
              )}
            </p>

            {/* 2-column white metric boxes */}
            <div className="grid grid-cols-2 gap-2.5 text-right">
              <div className="rounded-[20px] bg-white p-3.5 flex flex-col items-start gap-1 min-w-0">
                <span className="text-[12px] sm:text-[13px] font-medium text-[#646B84]">
                  {summary.totalBudget === 0
                    ? 'سقف بودجه ماه'
                    : summary.remaining >= 0
                    ? 'باقی‌مانده بودجه'
                    : 'اضافه خرج ماه'}
                </span>
                <strong
                  className={`text-[19px] sm:text-[24px] font-extrabold tabular-nums leading-tight truncate max-w-full ${
                    summary.totalBudget === 0
                      ? 'text-[#646B84]'
                      : summary.remaining < 0
                      ? 'text-[#C4323A]'
                      : summary.mood === 'warning'
                      ? 'text-[#986000]'
                      : 'text-[#23794F]'
                  }`}
                >
                  {summary.totalBudget === 0
                    ? 'تعیین‌نشده'
                    : formatToman(Math.abs(summary.remaining))}
                </strong>
                <small className="text-[12px] text-[#646B84]">
                  {summary.totalBudget === 0 ? 'از پروفایل تنظیم کن' : 'تومان'}
                </small>
              </div>

              <div className="rounded-[20px] bg-white p-3.5 flex flex-col items-start gap-1 min-w-0">
                <span className="text-[12px] sm:text-[13px] font-medium text-[#646B84]">
                  کل خرج {monthLabel}
                </span>
                <strong className="text-[19px] sm:text-[24px] font-extrabold tabular-nums leading-tight text-[#C4323A] truncate max-w-full">
                  {formatToman(summary.totalSpent)}
                </strong>
                <small className="text-[12px] text-[#646B84]">تومان</small>
              </div>
            </div>

            {/* Budget progress bar */}
            {summary.totalBudget > 0 && (
              <div className="mt-3 px-1">
                <div className="h-2 w-full rounded-full bg-white/75 overflow-hidden">
                  <div
                    className={`h-full rounded-full transition-all duration-300 ${
                      summary.percentUsed > 100
                        ? 'bg-[#C4323A]'
                        : summary.percentUsed >= 85
                        ? 'bg-[#D97706]'
                        : 'bg-[#5B3FD6]'
                    }`}
                    style={{ width: `${Math.min(100, summary.percentUsed)}%` }}
                  />
                </div>
              </div>
            )}

            {/* Primary CTA + Monthly Receipt Trigger */}
            <div className="mt-3.5 grid grid-cols-[1fr_auto] gap-2">
              <button
                type="button"
                onClick={() => onAddExpense()}
                className="w-full min-h-[50px] sm:min-h-[54px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] active:scale-[0.99] text-white text-[14px] sm:text-[15px] font-extrabold inline-flex items-center justify-center gap-2 transition-all whitespace-nowrap"
              >
                <Plus className="w-5 h-5" />
                {summary.expenseCount === 0 ? 'ثبت اولین خرج' : 'ثبت خرج جدید'}
              </button>
              <button
                type="button"
                onClick={onOpenMonthlyReceipt}
                className="min-h-[50px] sm:min-h-[54px] px-3.5 sm:px-4 rounded-[18px] bg-white/90 hover:bg-white text-[#1B2A4E] text-[13px] sm:text-[14px] font-bold inline-flex items-center justify-center gap-1.5 transition-colors whitespace-nowrap"
              >
                <FileText className="w-4 h-4 text-[#5B3FD6]" />
                رسید ماهانه
              </button>
            </div>

            {/* Quick copy recurring expenses from previous month when current month is empty */}
            {summary.expenseCount === 0 && prevMonthRecurringCount > 0 && (
              <button
                type="button"
                onClick={onCopyPrevRecurring}
                className="mt-2.5 w-full min-h-[46px] rounded-[16px] bg-white/85 hover:bg-white text-[#4A2FB8] text-[13px] font-extrabold inline-flex items-center justify-center gap-2 transition-colors"
              >
                <CopyPlus className="w-4 h-4" />
                کپی {toPersianDigits(prevMonthRecurringCount)} هزینه ثابت از ماه قبل به {monthLabel}
              </button>
            )}
          </section>

          {/* White Ledger Card 1: Top spending categories */}
          {topCategories.length > 0 && (
            <section className="rounded-[28px] bg-white px-[18px] py-[19px] mb-[18px] shadow-[0_1px_3px_rgba(27,42,78,0.05)]">
              <div className="flex items-center justify-between gap-2 mb-1">
                <h2 className="text-[19px] font-extrabold text-[#1B2A4E]">
                  بیشترین خرج‌های این ماه
                </h2>
                <span className="text-[12px] text-[#646B84] tabular-nums">
                  میانگین روزانه {formatToman(summary.dailyAverage)} ت
                </span>
              </div>
              <p className="text-[12px] text-[#646B84] mb-3 leading-relaxed">
                با زدن دکمه بنفش، سریع توی همون دسته خرج جدید ثبت کن یا جزئیاتش رو ببین.
              </p>

              <div className="divide-y divide-[#ECEEF5]">
                {topCategories.map((item) => (
                  <div
                    key={item.category.id}
                    className="flex items-center justify-between gap-2.5 py-3 min-h-[68px]"
                  >
                    <button
                      type="button"
                      onClick={() => onOpenCategory(item.category.id)}
                      className="flex items-center gap-3 flex-1 min-w-0 text-right group"
                    >
                      <span
                        className="w-11 h-11 rounded-[14px] flex items-center justify-center text-[22px] shrink-0"
                        style={{ backgroundColor: CATEGORY_TONE_BG[item.category.tone] }}
                      >
                        {item.category.emoji}
                      </span>
                      <span className="flex flex-col min-w-0 flex-1">
                        <strong className="text-[14px] font-extrabold text-[#1B2A4E] group-hover:text-[#5B3FD6] transition-colors truncate">
                          {item.category.name}
                        </strong>
                        <small className="text-[11px] text-[#646B84] mt-0.5 tabular-nums truncate">
                          {item.budget > 0
                            ? `${toPersianDigits(item.percentUsed)}٪ از بودجه · `
                            : ''}
                          {toPersianDigits(item.count)} خرج
                        </small>
                      </span>
                    </button>

                    <div className="flex items-center gap-2.5 shrink-0">
                      <div className="text-left">
                        <strong
                          className={`block text-[15px] font-extrabold tabular-nums ${
                            item.status === 'over' ? 'text-[#C4323A]' : 'text-[#1B2A4E]'
                          }`}
                        >
                          {formatToman(item.spent)}
                        </strong>
                        <small className="block text-[10px] text-[#646B84]">تومان</small>
                      </div>
                      <button
                        type="button"
                        onClick={() => onAddExpense(item.category.id)}
                        aria-label={`ثبت خرج در ${item.category.name}`}
                        className="w-11 h-11 rounded-full bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white flex items-center justify-center transition-colors shrink-0"
                      >
                        <Plus className="w-5 h-5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}

          {/* White Ledger Card 2: Recent expenses */}
          <section className="rounded-[28px] bg-white px-[18px] py-[19px] shadow-[0_1px_3px_rgba(27,42,78,0.05)]">
            <div className="flex items-center justify-between gap-2 mb-2">
              <h2 className="text-[19px] font-extrabold text-[#1B2A4E]">
                خرج‌های اخیر {monthLabel}
              </h2>
              <button
                type="button"
                onClick={onOpenAllActivities}
                className="text-[13px] font-bold text-[#5B3FD6] underline underline-offset-4 hover:text-[#4A2FB8] min-h-[40px] px-1"
              >
                همه فعالیت‌ها
              </button>
            </div>

            {recentExpenses.length === 0 ? (
              <div className="py-6 text-center text-[#646B84]">
                <ReceiptText className="w-8 h-8 mx-auto mb-2 text-[#9EA4B8]" />
                <p className="text-[13px]">هنوز هزینه‌ای برای {monthLabel} ثبت نشده است.</p>
              </div>
            ) : (
              <div className="divide-y divide-[#ECEEF5]">
                {recentExpenses.slice(0, 6).map((exp) => {
                  const cat = categoryMap.get(exp.categoryId);
                  return (
                    <button
                      key={exp.id}
                      type="button"
                      onClick={() => onOpenExpense(exp.id)}
                      className="w-full flex items-center justify-between gap-3 py-3 min-h-[68px] text-right hover:bg-[#F9FAFD] rounded-xl px-1 -mx-1 transition-colors"
                    >
                      <div className="flex items-center gap-3 min-w-0 flex-1">
                        <span
                          className="w-11 h-11 rounded-[14px] flex items-center justify-center text-[20px] shrink-0"
                          style={{
                            backgroundColor: cat ? CATEGORY_TONE_BG[cat.tone] : '#ECE4FF',
                          }}
                        >
                          {cat?.emoji ?? '🧾'}
                        </span>
                        <div className="min-w-0 flex-1">
                          <strong className="block text-[14px] font-extrabold text-[#1B2A4E] truncate">
                            {exp.title}
                          </strong>
                          <small className="block text-[11px] text-[#646B84] mt-0.5 truncate">
                            {cat?.name ?? 'سایر'} · {PAYMENT_METHOD_LABELS[exp.paymentMethod]} ·{' '}
                            {formatRelativePersianDate(exp.createdAt)}
                          </small>
                        </div>
                      </div>

                      <div className="flex items-center gap-1.5 shrink-0">
                        <div className="text-left">
                          <strong className="block text-[14px] font-extrabold text-[#1B2A4E] tabular-nums">
                            {formatToman(exp.amount)}
                          </strong>
                          <small className="block text-[10px] text-[#646B84]">تومان</small>
                        </div>
                        <ChevronLeft className="w-4 h-4 text-[#9EA4B8]" />
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}
