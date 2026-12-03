import { useState, type FormEvent } from 'react';
import {
  ArrowRight,
  ChevronLeft,
  Plus,
  ReceiptText,
  Trash2,
  X,
} from 'lucide-react';
import type { Category, CategorySummary, CategoryTone, Expense } from '../types';
import { CATEGORY_EMOJI_CHOICES, CATEGORY_TONE_BG } from '../data/seed';
import {
  formatRelativePersianDate,
  formatToman,
  getMonthLabel,
  parseAmountInput,
  PAYMENT_METHOD_LABELS,
  toPersianDigits,
} from '../utils/finance';

interface CategoryDetailPageProps {
  summary: CategorySummary;
  expenses: Expense[];
  activeMonth: string;
  onBack: () => void;
  onAddExpense: () => void;
  onOpenExpense: (expenseId: string) => void;
  onUpdateCategory: (
    categoryId: string,
    updates: { name: string; emoji: string; tone: CategoryTone; monthlyBudget: number; description: string }
  ) => void;
  onDeleteCategory: (categoryId: string) => void;
}

type DetailTab = 'expenses' | 'report' | 'settings';

export function CategoryDetailPage({
  summary,
  expenses,
  activeMonth,
  onBack,
  onAddExpense,
  onOpenExpense,
  onUpdateCategory,
  onDeleteCategory,
}: CategoryDetailPageProps) {
  const { category, spent, budget, remaining, percentUsed, count, status } = summary;
  const [tab, setTab] = useState<DetailTab>('expenses');
  const [confirmDelete, setConfirmDelete] = useState(false);

  // Settings form state
  const [editName, setEditName] = useState(category.name);
  const [editEmoji, setEditEmoji] = useState(category.emoji);
  const [editTone, setEditTone] = useState<CategoryTone>(category.tone);
  const [editBudget, setEditBudget] = useState(toPersianDigits(category.monthlyBudget));
  const [editDesc, setEditDesc] = useState(category.description ?? '');
  const [settingsError, setSettingsError] = useState('');

  const monthLabel = getMonthLabel(activeMonth);

  const largestExpense = expenses.reduce<Expense | null>(
    (max, e) => (!max || e.amount > max.amount ? e : max),
    null
  );
  const recurringAmount = expenses
    .filter((e) => e.expenseType === 'recurring')
    .reduce((acc, e) => acc + e.amount, 0);

  const methodTotals = {
    card: expenses.filter((e) => e.paymentMethod === 'card').reduce((s, e) => s + e.amount, 0),
    online: expenses.filter((e) => e.paymentMethod === 'online').reduce((s, e) => s + e.amount, 0),
    cash: expenses.filter((e) => e.paymentMethod === 'cash').reduce((s, e) => s + e.amount, 0),
  };

  const handleSaveSettings = (e: FormEvent) => {
    e.preventDefault();
    const parsedBudget = parseAmountInput(editBudget);
    if (!editName.trim()) {
      setSettingsError('نام دسته نمی‌تواند خالی باشد.');
      return;
    }
    if (Number.isNaN(parsedBudget) || parsedBudget < 0) {
      setSettingsError('مبلغ بودجه معتبر وارد کن.');
      return;
    }
    setSettingsError('');
    onUpdateCategory(category.id, {
      name: editName.trim(),
      emoji: editEmoji,
      tone: editTone,
      monthlyBudget: parsedBudget,
      description: editDesc.trim(),
    });
  };

  return (
    <div className="min-h-dvh bg-[#F4F5FA] flex flex-col">
      <div className="w-full max-w-[768px] mx-auto px-4 pt-5 pb-28 flex-1 flex flex-col">
        {/* Header matching mh-group-header */}
        <header className="grid grid-cols-[46px_minmax(0,1fr)_46px] items-center gap-2 min-h-[54px] mb-4">
          <button
            type="button"
            onClick={onBack}
            aria-label="بازگشت"
            className="w-11 h-11 rounded-full bg-white text-[#1B2A4E] flex items-center justify-center shadow-[0_1px_3px_rgba(27,42,78,0.08)] hover:bg-[#F9FAFD]"
          >
            <ArrowRight className="w-5 h-5" />
          </button>

          <h1 className="text-center text-[20px] font-extrabold text-[#1B2A4E] truncate">
            {category.emoji} {category.name}
          </h1>

          <button
            type="button"
            onClick={() => setConfirmDelete(true)}
            aria-label={`حذف دسته ${category.name}`}
            className="w-11 h-11 rounded-full bg-white text-[#C4323A] flex items-center justify-center shadow-[0_1px_3px_rgba(27,42,78,0.08)] hover:bg-[#FDE8E9]"
          >
            <Trash2 className="w-5 h-5" />
          </button>
        </header>

        {category.description && (
          <p className="text-[13px] text-[#646B84] mb-3 px-1 leading-relaxed">
            {category.description}
          </p>
        )}

        {/* Balance Card matching mh-group-balance */}
        <section className="rounded-[28px] bg-white p-5 shadow-[0_1px_3px_rgba(27,42,78,0.06)]">
          <div className="flex items-center justify-between gap-2">
            <strong className="text-[15px] font-extrabold text-[#1B2A4E]">
              وضعیت بودجه {monthLabel}:
            </strong>
            <span
              className="w-9 h-9 rounded-xl flex items-center justify-center text-[18px]"
              style={{ backgroundColor: CATEGORY_TONE_BG[category.tone] }}
            >
              {category.emoji}
            </span>
          </div>

          {count === 0 ? (
            <div className="flex items-center gap-2.5 text-[#646B84] my-4">
              <ReceiptText className="w-6 h-6" />
              <strong className="text-[16px] font-bold">هنوز هزینه‌ای ثبت نشده</strong>
            </div>
          ) : (
            <div className="flex items-baseline gap-1.5 my-2.5 tabular-nums">
              <strong
                className={`text-[34px] sm:text-[42px] font-extrabold leading-tight ${
                  remaining < 0 ? 'text-[#C4323A]' : 'text-[#1B2A4E]'
                }`}
              >
                {remaining < 0 ? `−${formatToman(Math.abs(remaining))}` : formatToman(remaining)}
              </strong>
              <span className="text-[14px] font-bold text-[#646B84]">تومان</span>
            </div>
          )}

          <div className="flex items-center justify-between text-[12px] text-[#646B84] tabular-nums mb-2">
            <span className="font-bold text-[#1B2A4E]">
              {status === 'over'
                ? 'بیش از سقف بودجه'
                : status === 'near'
                ? 'نزدیک سقف بودجه'
                : status === 'empty'
                ? `بودجه ماهانه: ${formatToman(budget)} تومان`
                : 'در محدوده بودجه'}
            </span>
            <span>
              خرج‌شده: {formatToman(spent)} از {formatToman(budget)} ت ({toPersianDigits(percentUsed)}٪)
            </span>
          </div>

          {budget > 0 && (
            <div className="h-2 w-full rounded-full bg-[#ECEEF5] overflow-hidden">
              <div
                className={`h-full rounded-full transition-all duration-300 ${
                  status === 'over'
                    ? 'bg-[#C4323A]'
                    : status === 'near'
                    ? 'bg-[#D97706]'
                    : 'bg-[#5B3FD6]'
                }`}
                style={{ width: `${Math.min(100, percentUsed)}%` }}
              />
            </div>
          )}
        </section>

        {/* 3-Tab Segmented Control matching mh-group-tabs */}
        <div
          role="tablist"
          aria-label="بخش‌های دسته"
          className="grid grid-cols-3 gap-0.5 rounded-[19px] bg-[#E6E9F2] p-1 my-3.5"
        >
          {(
            [
              { id: 'expenses', label: 'خرج‌ها' },
              { id: 'report', label: 'گزارش' },
              { id: 'settings', label: 'تنظیمات' },
            ] as const
          ).map((item) => (
            <button
              key={item.id}
              type="button"
              role="tab"
              aria-selected={tab === item.id}
              onClick={() => setTab(item.id)}
              className={`min-h-[44px] rounded-[15px] text-[14px] font-bold transition-all ${
                tab === item.id
                  ? 'bg-white text-[#1B2A4E] shadow-[0_1px_3px_rgba(27,42,78,0.1)]'
                  : 'text-[#646B84] hover:text-[#1B2A4E]'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>

        {/* Tab 1: Expenses List */}
        {tab === 'expenses' && (
          <section className="rounded-[28px] bg-white px-4 py-2 shadow-[0_1px_3px_rgba(27,42,78,0.05)]">
            {expenses.length === 0 ? (
              <div className="py-10 text-center">
                <span className="w-12 h-12 rounded-full bg-[#EEE9FF] text-[#5B3FD6] flex items-center justify-center mx-auto mb-3">
                  <ReceiptText className="w-6 h-6" />
                </span>
                <h2 className="text-[17px] font-extrabold text-[#1B2A4E]">
                  هنوز خرجی تو این دسته ثبت نشده
                </h2>
                <p className="text-[13px] text-[#646B84] mt-1 mb-4">
                  اولین خرج دسته «{category.name}» رو ثبت کن :)
                </p>
                <button
                  type="button"
                  onClick={onAddExpense}
                  className="min-h-[46px] px-5 rounded-[16px] bg-[#5B3FD6] text-white text-[14px] font-bold inline-flex items-center gap-1.5"
                >
                  <Plus className="w-4 h-4" />
                  ثبت اولین خرج
                </button>
              </div>
            ) : (
              <div className="divide-y divide-[#ECEEF5]">
                {expenses.map((exp) => (
                  <button
                    key={exp.id}
                    type="button"
                    onClick={() => onOpenExpense(exp.id)}
                    className="w-full flex items-center justify-between gap-3 py-3.5 min-h-[70px] text-right hover:bg-[#F9FAFD] rounded-xl px-1 -mx-1 transition-colors"
                  >
                    <div className="min-w-0 flex-1">
                      <strong className="block text-[15px] font-extrabold text-[#1B2A4E] truncate">
                        {exp.title}
                      </strong>
                      <small className="block text-[12px] text-[#646B84] mt-0.5 truncate">
                        {PAYMENT_METHOD_LABELS[exp.paymentMethod]} ·{' '}
                        {exp.expenseType === 'recurring' ? 'ثابت ماهانه' : 'خرج عادی'} ·{' '}
                        {formatRelativePersianDate(exp.createdAt)}
                      </small>
                    </div>
                    <div className="flex items-center gap-1.5 shrink-0">
                      <div className="text-left">
                        <strong className="block text-[15px] font-extrabold text-[#1B2A4E] tabular-nums">
                          {formatToman(exp.amount)}
                        </strong>
                        <small className="block text-[11px] text-[#646B84]">تومان</small>
                      </div>
                      <ChevronLeft className="w-4 h-4 text-[#9EA4B8]" />
                    </div>
                  </button>
                ))}
              </div>
            )}
          </section>
        )}

        {/* Tab 2: Monthly Report */}
        {tab === 'report' && (
          <section className="rounded-[28px] bg-white p-5 space-y-5 shadow-[0_1px_3px_rgba(27,42,78,0.05)]">
            <div>
              <h2 className="text-[18px] font-extrabold text-[#1B2A4E] mb-3">
                خلاصه عملکرد {monthLabel}
              </h2>
              <div className="grid grid-cols-2 gap-2.5">
                <div className="rounded-[20px] bg-[#F4F5FA] p-3.5">
                  <span className="text-[12px] text-[#646B84] block">تعداد خرج‌ها</span>
                  <strong className="text-[20px] font-extrabold text-[#1B2A4E] tabular-nums mt-1 block">
                    {toPersianDigits(count)} مورد
                  </strong>
                </div>
                <div className="rounded-[20px] bg-[#F4F5FA] p-3.5">
                  <span className="text-[12px] text-[#646B84] block">میانگین هر خرج</span>
                  <strong className="text-[20px] font-extrabold text-[#1B2A4E] tabular-nums mt-1 block">
                    {count > 0 ? formatToman(Math.round(spent / count)) : '۰'} ت
                  </strong>
                </div>
                <div className="rounded-[20px] bg-[#F4F5FA] p-3.5">
                  <span className="text-[12px] text-[#646B84] block">مخارج ثابت ماهانه</span>
                  <strong className="text-[18px] font-extrabold text-[#5B3FD6] tabular-nums mt-1 block">
                    {formatToman(recurringAmount)} ت
                  </strong>
                </div>
                <div className="rounded-[20px] bg-[#F4F5FA] p-3.5">
                  <span className="text-[12px] text-[#646B84] block">بزرگ‌ترین خرج</span>
                  <strong className="text-[18px] font-extrabold text-[#C4323A] tabular-nums mt-1 block truncate">
                    {largestExpense ? `${formatToman(largestExpense.amount)} ت` : '—'}
                  </strong>
                </div>
              </div>
            </div>

            <div>
              <h3 className="text-[15px] font-extrabold text-[#1B2A4E] mb-2.5">
                تفکیک روش پرداخت
              </h3>
              <div className="divide-y divide-[#ECEEF5]">
                {(['card', 'online', 'cash'] as const).map((method) => {
                  const val = methodTotals[method];
                  const share = spent > 0 ? Math.round((val / spent) * 100) : 0;
                  return (
                    <div key={method} className="flex items-center justify-between py-2.5 text-[14px]">
                      <span className="font-bold text-[#1B2A4E]">
                        {PAYMENT_METHOD_LABELS[method]}
                      </span>
                      <span className="text-[#646B84] tabular-nums">
                        {formatToman(val)} تومان · {toPersianDigits(share)}٪
                      </span>
                    </div>
                  );
                })}
              </div>
            </div>
          </section>
        )}

        {/* Tab 3: Category Settings */}
        {tab === 'settings' && (
          <form
            onSubmit={handleSaveSettings}
            className="rounded-[28px] bg-white p-5 space-y-4 shadow-[0_1px_3px_rgba(27,42,78,0.05)]"
          >
            <h2 className="text-[18px] font-extrabold text-[#1B2A4E]">
              ویرایش دسته و سقف بودجه
            </h2>

            <div>
              <label htmlFor="edit-cat-name" className="block text-[14px] font-bold text-[#1B2A4E]">
                نام دسته
              </label>
              <input
                id="edit-cat-name"
                type="text"
                maxLength={60}
                value={editName}
                onChange={(e) => setEditName(e.target.value)}
                className="mt-2 w-full h-[50px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-[15px] text-[#1B2A4E] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
              />
            </div>

            <div>
              <span className="block text-[14px] font-bold text-[#1B2A4E] mb-2">آیکون دسته</span>
              <div className="grid grid-cols-6 gap-2">
                {CATEGORY_EMOJI_CHOICES.map((ch) => (
                  <button
                    key={ch.emoji}
                    type="button"
                    onClick={() => {
                      setEditEmoji(ch.emoji);
                      setEditTone(ch.tone);
                    }}
                    aria-label={`آیکون ${ch.label}`}
                    className={`aspect-square rounded-[14px] text-[24px] flex items-center justify-center transition-all ${
                      editEmoji === ch.emoji
                        ? 'bg-[#EEE9FF] border-2 border-[#1B2A4E]'
                        : 'bg-[#F4F5FA] hover:bg-[#ECEEF5]'
                    }`}
                  >
                    {ch.emoji}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label htmlFor="edit-cat-budget" className="block text-[14px] font-bold text-[#1B2A4E]">
                سقف بودجه ماهانه (تومان)
              </label>
              <input
                id="edit-cat-budget"
                type="text"
                inputMode="numeric"
                dir="ltr"
                value={editBudget}
                onChange={(e) => setEditBudget(e.target.value)}
                className="mt-2 w-full h-[50px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-left tabular-nums text-[16px] font-bold text-[#1B2A4E] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
              />
            </div>

            <div>
              <label htmlFor="edit-cat-desc" className="block text-[14px] font-bold text-[#1B2A4E]">
                توضیح <span className="font-normal text-[#646B84]">(اختیاری)</span>
              </label>
              <input
                id="edit-cat-desc"
                type="text"
                maxLength={200}
                value={editDesc}
                onChange={(e) => setEditDesc(e.target.value)}
                className="mt-2 w-full h-[50px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-[14px] text-[#1B2A4E] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
              />
            </div>

            {settingsError && (
              <p role="alert" className="text-[13px] font-medium text-[#C4323A]">
                {settingsError}
              </p>
            )}

            <button
              type="submit"
              className="w-full min-h-[52px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[15px] font-extrabold transition-colors"
            >
              ذخیره تغییرات دسته
            </button>
          </form>
        )}
      </div>

      {/* Sticky Footer CTA matching mh-group-footer */}
      <footer className="fixed bottom-0 inset-x-0 z-30 bg-[#F4F5FA]/95 backdrop-blur-xs border-t border-[#E9ECF4] px-4 py-3">
        <div className="w-full max-w-[736px] mx-auto">
          <button
            type="button"
            onClick={onAddExpense}
            className="w-full min-h-[54px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[15px] font-extrabold inline-flex items-center justify-center gap-2 transition-colors"
          >
            <Plus className="w-5 h-5" />
            ثبت خرج جدید در «{category.name}»
          </button>
        </div>
      </footer>

      {/* Delete Confirmation Dialog */}
      {confirmDelete && (
        <div
          className="fixed inset-0 z-50 bg-[#1B2A4E]/45 backdrop-blur-xs flex items-center justify-center p-4"
          role="alertdialog"
          aria-modal="true"
          aria-label={`حذف دسته ${category.name}`}
        >
          <div className="w-full max-w-[380px] rounded-[28px] bg-white p-5 text-center shadow-xl">
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => setConfirmDelete(false)}
                aria-label="بستن"
                className="w-10 h-10 rounded-full bg-[#F4F5FA] flex items-center justify-center text-[#1B2A4E]"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <span className="w-14 h-14 rounded-full bg-[#FDE8E9] text-[#C4323A] flex items-center justify-center mx-auto mb-3">
              <Trash2 className="w-7 h-7" />
            </span>
            <h2 className="text-[20px] font-extrabold text-[#1B2A4E]">
              دسته «{category.name}» حذف بشه؟
            </h2>
            <p className="mt-2 text-[13px] leading-6 text-[#646B84]">
              تمام خرج‌های ثبت‌شده در این دسته هم پاک می‌شن و این عملیات قابل بازگشت نیست.
            </p>
            <div className="mt-5 flex flex-col gap-2.5">
              <button
                type="button"
                onClick={() => onDeleteCategory(category.id)}
                className="w-full min-h-[50px] rounded-[16px] bg-[#C4323A] hover:bg-[#A8272F] text-white font-extrabold text-[15px]"
              >
                آره حذف کن
              </button>
              <button
                type="button"
                onClick={() => setConfirmDelete(false)}
                className="w-full min-h-[48px] rounded-[16px] bg-[#ECEEF5] text-[#1B2A4E] font-bold text-[14px]"
              >
                انصراف
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
