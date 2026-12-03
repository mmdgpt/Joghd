import { useState, type FormEvent } from 'react';
import {
  Bell,
  CalendarClock,
  Check,
  Copy,
  CreditCard,
  PieChart,
  Trash2,
  X,
} from 'lucide-react';
import type {
  Category,
  CategoryTone,
  Expense,
  ExpenseType,
  MonthSummary,
  PaymentMethod,
} from '../types';
import { CATEGORY_EMOJI_CHOICES, CATEGORY_TONE_BG, OWL_ASSETS } from '../data/seed';
import {
  formatToman,
  getCurrentJalaliDay,
  getMonthLabel,
  parseAmountInput,
  PAYMENT_METHOD_LABELS,
  toPersianDigits,
} from '../utils/finance';
import { OwlMascotImage } from './OwlAvatar';

/* =========================================================
   1. Add / Edit Expense Modal (mirroring zr in magasapp.ir)
   ========================================================= */
interface ExpenseFormModalProps {
  categories: Category[];
  defaultCategoryId: string;
  activeMonth: string;
  existing?: Expense | null;
  onClose: () => void;
  onSave: (payload: {
    id?: string;
    categoryId: string;
    title: string;
    amount: number;
    paymentMethod: PaymentMethod;
    expenseType: ExpenseType;
    note: string;
    dayOfMonth: number;
  }) => void;
}

export function ExpenseFormModal({
  categories,
  defaultCategoryId,
  activeMonth,
  existing,
  onClose,
  onSave,
}: ExpenseFormModalProps) {
  const [categoryId, setCategoryId] = useState(
    existing?.categoryId ?? defaultCategoryId ?? categories[0]?.id ?? ''
  );
  const [amountInput, setAmountInput] = useState(
    existing ? toPersianDigits(existing.amount) : ''
  );
  const [title, setTitle] = useState(existing?.title ?? '');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>(
    existing?.paymentMethod ?? 'card'
  );
  const [expenseType, setExpenseType] = useState<ExpenseType>(
    existing?.expenseType ?? 'regular'
  );
  const [dayOfMonth, setDayOfMonth] = useState<number>(
    existing?.dayOfMonth ?? getCurrentJalaliDay()
  );
  const [note, setNote] = useState(existing?.note ?? '');
  const [error, setError] = useState('');

  const parsedAmount = parseAmountInput(amountInput);

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!categoryId) {
      setError('ابتدا یک دسته‌بندی انتخاب کن.');
      return;
    }
    if (Number.isNaN(parsedAmount) || parsedAmount <= 0) {
      setError('مبلغ را به تومان و با عدد صحیح بزرگ‌تر از صفر وارد کن.');
      return;
    }
    if (!title.trim()) {
      setError('عنوان خرج را وارد کن؛ مثلاً خرید میوه یا شام.');
      return;
    }
    setError('');
    onSave({
      id: existing?.id,
      categoryId,
      title: title.trim(),
      amount: parsedAmount,
      paymentMethod,
      expenseType,
      note: note.trim(),
      dayOfMonth,
    });
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-[#1B2A4E]/40 backdrop-blur-xs flex items-end sm:items-center justify-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-label={existing ? 'ویرایش خرج' : 'خرج جدید'}
    >
      <form
        onSubmit={handleSubmit}
        className="w-full max-w-[540px] max-h-[94dvh] bg-[#F4F5FA] rounded-t-[32px] sm:rounded-[32px] flex flex-col overflow-hidden shadow-2xl"
      >
        {/* Header matching mh-form-header */}
        <header className="flex items-center gap-3 px-4 py-4 shrink-0">
          <button
            type="button"
            onClick={onClose}
            aria-label="بستن"
            className="w-11 h-11 rounded-full bg-white text-[#1B2A4E] flex items-center justify-center shadow-[0_1px_3px_rgba(27,42,78,0.08)] shrink-0"
          >
            <X className="w-5 h-5" />
          </button>
          <h2 className="text-[20px] font-extrabold text-[#1B2A4E] flex-1">
            {existing ? 'ویرایش خرج' : 'خرج جدید'}
          </h2>
          <select
            aria-label="دسته‌بندی"
            value={categoryId}
            onChange={(e) => setCategoryId(e.target.value)}
            className="h-11 max-w-[175px] rounded-[14px] bg-white border border-[#DDE1EC] px-3 text-[13px] font-bold text-[#1B2A4E] focus:border-[#5B3FD6] focus:outline-none"
          >
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.emoji} {c.name}
              </option>
            ))}
          </select>
        </header>

        {/* Scrollable body */}
        <div className="flex-1 overflow-y-auto px-4 pb-4 space-y-3">
          {/* Card 1: Big Amount & Title */}
          <section className="rounded-[28px] bg-white p-4 space-y-4">
            <div>
              <label
                htmlFor="exp-amount"
                className="block text-[14px] font-bold text-[#1B2A4E]"
              >
                مبلغ ({getMonthLabel(activeMonth)})
              </label>
              <div className="mt-2 flex items-center gap-2 rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 focus-within:border-[#5B3FD6] focus-within:bg-white">
                <input
                  id="exp-amount"
                  type="text"
                  inputMode="numeric"
                  dir="ltr"
                  autoFocus
                  value={amountInput}
                  onChange={(e) => {
                    setAmountInput(e.target.value);
                    if (error) setError('');
                  }}
                  placeholder="۰"
                  className="w-full h-[58px] bg-transparent text-left text-[26px] font-extrabold tabular-nums text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:outline-none"
                />
                <span className="text-[14px] font-bold text-[#646B84] shrink-0">تومان</span>
              </div>
              {!Number.isNaN(parsedAmount) && parsedAmount > 0 && (
                <p className="mt-1.5 text-[12px] text-[#5B3FD6] font-bold tabular-nums">
                  {formatToman(parsedAmount)} تومان
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="exp-title"
                className="block text-[14px] font-bold text-[#1B2A4E]"
              >
                عنوان خرج
              </label>
              <input
                id="exp-title"
                type="text"
                maxLength={120}
                value={title}
                onChange={(e) => {
                  setTitle(e.target.value);
                  if (error) setError('');
                }}
                placeholder="مثلاً خرید میوه، شام یا قبض اینترنت"
                className="mt-2 w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-[15px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
              />
            </div>
          </section>

          {/* Card 2: Payment Method & Expense Type */}
          <section className="rounded-[28px] bg-white p-4 space-y-4">
            <div>
              <h3 className="text-[15px] font-extrabold text-[#1B2A4E] mb-2.5">
                چطوری پرداخت کردی؟
              </h3>
              <div className="grid grid-cols-3 gap-1.5 rounded-[16px] bg-[#E6E9F2] p-1">
                {(['card', 'online', 'cash'] as const).map((m) => (
                  <button
                    key={m}
                    type="button"
                    onClick={() => setPaymentMethod(m)}
                    className={`min-h-[42px] rounded-[12px] text-[13px] font-bold transition-all ${
                      paymentMethod === m
                        ? 'bg-white text-[#1B2A4E] shadow-[0_1px_3px_rgba(27,42,78,0.1)]'
                        : 'text-[#646B84]'
                    }`}
                  >
                    {PAYMENT_METHOD_LABELS[m]}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <h3 className="text-[15px] font-extrabold text-[#1B2A4E] mb-2.5">
                نوع هزینه
              </h3>
              <div className="grid grid-cols-2 gap-1.5 rounded-[16px] bg-[#E6E9F2] p-1">
                <button
                  type="button"
                  onClick={() => setExpenseType('regular')}
                  className={`min-h-[42px] rounded-[12px] text-[13px] font-bold transition-all ${
                    expenseType === 'regular'
                      ? 'bg-white text-[#1B2A4E] shadow-[0_1px_3px_rgba(27,42,78,0.1)]'
                      : 'text-[#646B84]'
                  }`}
                >
                  خرج عادی روزمره
                </button>
                <button
                  type="button"
                  onClick={() => setExpenseType('recurring')}
                  className={`min-h-[42px] rounded-[12px] text-[13px] font-bold transition-all ${
                    expenseType === 'recurring'
                      ? 'bg-white text-[#1B2A4E] shadow-[0_1px_3px_rgba(27,42,78,0.1)]'
                      : 'text-[#646B84]'
                  }`}
                >
                  قسط / ثابت ماهانه
                </button>
              </div>
            </div>
          </section>

          {/* Card 3: Day & Optional Note */}
          <section className="rounded-[28px] bg-white p-4 space-y-3.5">
            <div>
              <label
                htmlFor="exp-day"
                className="block text-[14px] font-bold text-[#1B2A4E]"
              >
                روزِ ماه ({getMonthLabel(activeMonth)})
              </label>
              <select
                id="exp-day"
                value={dayOfMonth}
                onChange={(e) => setDayOfMonth(Number(e.target.value))}
                className="mt-2 w-full h-[50px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-[14px] font-bold text-[#1B2A4E] focus:border-[#5B3FD6] focus:outline-none"
              >
                {Array.from({ length: 31 }, (_, i) => i + 1).map((d) => (
                  <option key={d} value={d}>
                    روز {toPersianDigits(d)} {getMonthLabel(activeMonth)}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="exp-note"
                className="block text-[14px] font-bold text-[#1B2A4E]"
              >
                یادداشت <span className="font-normal text-[#646B84]">(اختیاری)</span>
              </label>
              <input
                id="exp-note"
                type="text"
                maxLength={200}
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="مثلاً شماره فاکتور یا توضیح کوتاه"
                className="mt-2 w-full h-[50px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-[14px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
              />
            </div>
          </section>

          {error && (
            <p role="alert" className="px-2 text-[13px] font-bold text-[#C4323A]">
              {error}
            </p>
          )}
        </div>

        {/* Sticky Footer */}
        <footer className="p-4 bg-[#F4F5FA] border-t border-[#E9ECF4] shrink-0">
          <button
            type="submit"
            className="w-full min-h-[54px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[15px] font-extrabold transition-colors"
          >
            {existing ? 'ذخیره تغییرات خرج' : 'ثبت خرج'}
          </button>
        </footer>
      </form>
    </div>
  );
}

/* =========================================================
   2. Add Category Modal (mirroring Hr in magasapp.ir)
   ========================================================= */
interface CategoryFormModalProps {
  onClose: () => void;
  onSave: (payload: {
    name: string;
    emoji: string;
    tone: CategoryTone;
    monthlyBudget: number;
    description: string;
  }) => void;
}

export function CategoryFormModal({ onClose, onSave }: CategoryFormModalProps) {
  const [name, setName] = useState('');
  const [selectedChoice, setSelectedChoice] = useState(CATEGORY_EMOJI_CHOICES[0]);
  const [budgetText, setBudgetText] = useState('');
  const [description, setDescription] = useState('');
  const [error, setError] = useState('');

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    const parsedBudget = parseAmountInput(budgetText);
    if (!name.trim()) {
      setError('نام دسته را وارد کن؛ مثلاً هدیه یا ورزش.');
      return;
    }
    if (Number.isNaN(parsedBudget) || parsedBudget < 0) {
      setError('مبلغ بودجه ماهانه را با عدد معتبر وارد کن.');
      return;
    }
    setError('');
    onSave({
      name: name.trim(),
      emoji: selectedChoice.emoji,
      tone: selectedChoice.tone,
      monthlyBudget: parsedBudget,
      description: description.trim(),
    });
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-[#1B2A4E]/40 backdrop-blur-xs flex items-end sm:items-center justify-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-label="دسته جدید"
    >
      <form
        onSubmit={handleSubmit}
        className="w-full max-w-[520px] max-h-[94dvh] bg-[#F4F5FA] rounded-t-[32px] sm:rounded-[32px] flex flex-col overflow-hidden shadow-2xl"
      >
        <header className="flex items-center gap-3 px-4 py-4 shrink-0">
          <button
            type="button"
            onClick={onClose}
            aria-label="بستن"
            className="w-11 h-11 rounded-full bg-white text-[#1B2A4E] flex items-center justify-center shadow-[0_1px_3px_rgba(27,42,78,0.08)]"
          >
            <X className="w-5 h-5" />
          </button>
          <h2 className="text-[21px] font-extrabold text-[#1B2A4E]">دسته جدید</h2>
        </header>

        <div className="flex-1 overflow-y-auto px-4 pb-4 space-y-3">
          {/* Card 1: Big Selected Emoji + Name */}
          <section className="rounded-[28px] bg-white p-5">
            <span
              className="w-[88px] h-[88px] rounded-[24px] flex items-center justify-center text-[46px] mx-auto mb-4"
              style={{ backgroundColor: CATEGORY_TONE_BG[selectedChoice.tone] }}
            >
              {selectedChoice.emoji}
            </span>
            <label
              htmlFor="new-cat-name"
              className="block text-[15px] font-bold text-[#1B2A4E]"
            >
              نام دسته
            </label>
            <input
              id="new-cat-name"
              type="text"
              autoFocus
              maxLength={60}
              value={name}
              onChange={(e) => {
                setName(e.target.value);
                if (error) setError('');
              }}
              placeholder="مثلاً ورزش و باشگاه"
              className="mt-2 w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-[15px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
            />
          </section>

          {/* Card 2: Emoji Grid matching mh-emoji-grid */}
          <section className="rounded-[28px] bg-white p-4">
            <h3 className="text-[16px] font-extrabold text-[#1B2A4E] mb-3">
              یک آیکون انتخاب کن
            </h3>
            <div className="grid grid-cols-6 gap-2">
              {CATEGORY_EMOJI_CHOICES.map((ch) => (
                <button
                  key={ch.emoji}
                  type="button"
                  aria-label={`آیکون ${ch.label}`}
                  onClick={() => setSelectedChoice(ch)}
                  className={`aspect-square rounded-[14px] text-[24px] flex items-center justify-center transition-all ${
                    selectedChoice.emoji === ch.emoji
                      ? 'bg-[#EEE9FF] border-2 border-[#1B2A4E]'
                      : 'bg-[#F4F5FA] hover:bg-[#ECEEF5]'
                  }`}
                >
                  {ch.emoji}
                </button>
              ))}
            </div>
          </section>

          {/* Card 3: Budget & Description */}
          <section className="rounded-[28px] bg-white p-4 space-y-3.5">
            <div>
              <label
                htmlFor="new-cat-budget"
                className="block text-[15px] font-bold text-[#1B2A4E]"
              >
                سقف بودجه ماهانه (تومان)
              </label>
              <input
                id="new-cat-budget"
                type="text"
                inputMode="numeric"
                dir="ltr"
                value={budgetText}
                onChange={(e) => setBudgetText(e.target.value)}
                placeholder="مثلاً ۲,۰۰۰,۰۰۰"
                className="mt-2 w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-left tabular-nums text-[16px] font-bold text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
              />
            </div>

            <div>
              <label
                htmlFor="new-cat-desc"
                className="block text-[15px] font-bold text-[#1B2A4E]"
              >
                توضیح <span className="font-normal text-[#646B84]">(اختیاری)</span>
              </label>
              <input
                id="new-cat-desc"
                type="text"
                maxLength={200}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="مثلاً شهریه باشگاه و وسایل ورزشی"
                className="mt-2 w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-[14px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
              />
            </div>
          </section>

          {error && (
            <p role="alert" className="px-2 text-[13px] font-bold text-[#C4323A]">
              {error}
            </p>
          )}
        </div>

        <footer className="p-4 bg-[#F4F5FA] border-t border-[#E9ECF4] shrink-0">
          <button
            type="submit"
            disabled={!name.trim()}
            className="w-full min-h-[54px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[15px] font-extrabold transition-colors"
          >
            ساخت دسته
          </button>
        </footer>
      </form>
    </div>
  );
}

/* =========================================================
   3. Expense Detail Modal (mirroring Br in magasapp.ir)
   ========================================================= */
interface ExpenseDetailModalProps {
  expense: Expense;
  category?: Category;
  onClose: () => void;
  onEdit: () => void;
  onDelete: () => void;
}

export function ExpenseDetailModal({
  expense,
  category,
  onClose,
  onEdit,
  onDelete,
}: ExpenseDetailModalProps) {
  const [confirmDelete, setConfirmDelete] = useState(false);

  return (
    <div
      className="fixed inset-0 z-50 bg-[#1B2A4E]/40 backdrop-blur-xs flex items-end sm:items-center justify-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-label="جزئیات خرج"
    >
      <div className="w-full max-w-[480px] bg-[#F4F5FA] rounded-t-[32px] sm:rounded-[32px] flex flex-col overflow-hidden shadow-2xl">
        <header className="flex items-center gap-3 px-4 py-4">
          <button
            type="button"
            onClick={onClose}
            aria-label="بستن"
            className="w-11 h-11 rounded-full bg-white text-[#1B2A4E] flex items-center justify-center shadow-[0_1px_3px_rgba(27,42,78,0.08)]"
          >
            <X className="w-5 h-5" />
          </button>
          <h2 className="text-[20px] font-extrabold text-[#1B2A4E]">جزئیات خرج</h2>
        </header>

        <div className="px-4 pb-4 space-y-3">
          <section className="rounded-[28px] bg-white p-5 text-center">
            <span className="text-[12px] text-[#646B84] block mb-1">
              روز {toPersianDigits(expense.dayOfMonth)} {getMonthLabel(expense.monthKey)}
            </span>
            <h3 className="text-[20px] font-extrabold text-[#1B2A4E]">{expense.title}</h3>
            <strong className="mt-3 block text-[34px] font-extrabold text-[#1B2A4E] tabular-nums">
              {formatToman(expense.amount)}{' '}
              <small className="text-[14px] font-bold text-[#646B84]">تومان</small>
            </strong>
            <div className="mt-4 inline-flex items-center gap-2 text-[13px] font-bold text-[#454C66]">
              <span>{category?.emoji ?? '🧾'}</span>
              <span>{category?.name ?? 'سایر'}</span>
              <span aria-hidden="true">·</span>
              <span>{PAYMENT_METHOD_LABELS[expense.paymentMethod]}</span>
            </div>
          </section>

          <section className="rounded-[28px] bg-white p-4 divide-y divide-[#ECEEF5] text-[14px]">
            <div className="flex items-center justify-between py-2.5">
              <span className="text-[#646B84]">نوع هزینه</span>
              <strong className="font-bold text-[#1B2A4E]">
                {expense.expenseType === 'recurring' ? 'قسط / ثابت ماهانه' : 'خرج عادی'}
              </strong>
            </div>
            <div className="flex items-center justify-between py-2.5">
              <span className="text-[#646B84]">روش پرداخت</span>
              <strong className="font-bold text-[#1B2A4E]">
                {PAYMENT_METHOD_LABELS[expense.paymentMethod]}
              </strong>
            </div>
            {expense.note && (
              <div className="py-2.5">
                <span className="text-[#646B84] block mb-1">یادداشت</span>
                <p className="text-[13px] text-[#1B2A4E] leading-relaxed">{expense.note}</p>
              </div>
            )}
          </section>
        </div>

        <footer className="p-4 grid grid-cols-2 gap-2.5 bg-[#F4F5FA] border-t border-[#E9ECF4]">
          <button
            type="button"
            onClick={onEdit}
            className="min-h-[52px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[15px] font-extrabold"
          >
            ویرایش
          </button>
          <button
            type="button"
            onClick={() => setConfirmDelete(true)}
            className="min-h-[52px] rounded-[18px] bg-[#FDE8E9] hover:bg-[#FAD6D8] text-[#C4323A] text-[15px] font-extrabold"
          >
            حذف
          </button>
        </footer>
      </div>

      {/* Confirm Delete Overlay */}
      {confirmDelete && (
        <div
          className="fixed inset-0 z-60 bg-[#1B2A4E]/50 flex items-center justify-center p-4"
          role="alertdialog"
          aria-modal="true"
          aria-label="این خرج پاک بشه؟"
        >
          <div className="w-full max-w-[360px] rounded-[28px] bg-white p-5 text-center shadow-2xl">
            <span className="w-14 h-14 rounded-full bg-[#FDE8E9] text-[#C4323A] flex items-center justify-center mx-auto mb-3">
              <Trash2 className="w-7 h-7" />
            </span>
            <h3 className="text-[20px] font-extrabold text-[#1B2A4E]">این خرج پاک بشه؟</h3>
            <p className="mt-2 text-[13px] leading-6 text-[#646B84]">
              با حذف این خرج، بودجه باقی‌مانده و آمار ماهانه دوباره محاسبه می‌شه.
            </p>
            <div className="mt-5 flex flex-col gap-2">
              <button
                type="button"
                onClick={onDelete}
                className="w-full min-h-[50px] rounded-[16px] bg-[#C4323A] text-white font-extrabold text-[15px]"
              >
                آره حذف کن
              </button>
              <button
                type="button"
                onClick={() => setConfirmDelete(false)}
                className="w-full min-h-[46px] rounded-[16px] bg-[#ECEEF5] text-[#1B2A4E] font-bold text-[14px]"
              >
                بی‌خیال
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

/* =========================================================
   4. Push Onboarding Modal (mirroring Un / mh-push-intro)
   ========================================================= */
interface PushIntroModalProps {
  onEnable: () => void;
  onSkip: () => void;
}

export function PushIntroModal({ onEnable, onSkip }: PushIntroModalProps) {
  return (
    <div
      className="fixed inset-0 z-50 bg-[#1B2A4E]/40 backdrop-blur-xs flex items-center justify-center p-4"
      role="dialog"
      aria-modal="true"
      aria-label="جغد خبرت می‌کنه!"
    >
      <div className="w-full max-w-[460px] rounded-[32px] bg-[#F4F5FA] p-5 text-center shadow-2xl max-h-[92dvh] overflow-y-auto">
        <div className="w-48 h-48 mx-auto rounded-3xl bg-white flex items-center justify-center overflow-hidden mb-3">
          <OwlMascotImage
            src={OWL_ASSETS.notify}
            alt="جغد با گوشی و اعلان"
            blend="white"
            className="w-44 h-44"
          />
        </div>
        <h2 className="text-[26px] font-extrabold text-[#1B2A4E] leading-snug">
          جغد خبرت می‌کنه!
        </h2>

        <ul className="mt-4 space-y-2.5 text-right">
          <li className="rounded-[22px] bg-white p-3.5 flex items-center gap-3">
            <span className="w-11 h-11 rounded-[16px] bg-[#EEE9FF] text-[#6845FF] flex items-center justify-center shrink-0">
              <Bell className="w-5 h-5" />
            </span>
            <strong className="text-[14px] font-bold text-[#1B2A4E] leading-relaxed">
              وقتی خرج یک دسته به ۸۰٪ سقف بودجه نزدیک شد، فوری بهت خبر می‌ده.
            </strong>
          </li>
          <li className="rounded-[22px] bg-white p-3.5 flex items-center gap-3">
            <span className="w-11 h-11 rounded-[16px] bg-[#EEE9FF] text-[#6845FF] flex items-center justify-center shrink-0">
              <CalendarClock className="w-5 h-5" />
            </span>
            <strong className="text-[14px] font-bold text-[#1B2A4E] leading-relaxed">
              زمان سررسید اجاره، قسط‌ها و قبوض ماهانه رو یادآوری می‌کنه.
            </strong>
          </li>
          <li className="rounded-[22px] bg-white p-3.5 flex items-center gap-3">
            <span className="w-11 h-11 rounded-[16px] bg-[#EEE9FF] text-[#6845FF] flex items-center justify-center shrink-0">
              <PieChart className="w-5 h-5" />
            </span>
            <strong className="text-[14px] font-bold text-[#1B2A4E] leading-relaxed">
              آخر هر ماه رسید کامل دخل‌وخرج و میزان پس‌اندازت رو آماده می‌کنه.
            </strong>
          </li>
        </ul>

        <div className="mt-5 flex flex-col gap-2">
          <button
            type="button"
            onClick={onEnable}
            className="w-full min-h-[54px] rounded-[20px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[16px] font-extrabold inline-flex items-center justify-center gap-2"
          >
            <Bell className="w-5 h-5" />
            فعال‌کردن یادآورها
          </button>
          <button
            type="button"
            onClick={onSkip}
            className="w-full min-h-[44px] text-[14px] font-bold text-[#646B84] hover:text-[#1B2A4E]"
          >
            فعلاً نه
          </button>
        </div>
      </div>
    </div>
  );
}

/* =========================================================
   5. Monthly Receipt Bottom Sheet (mirroring mh-settlement-receipt-sheet)
   ========================================================= */
interface MonthlyReceiptSheetProps {
  userName: string;
  summary: MonthSummary;
  onClose: () => void;
  onCopied: () => void;
}

export function MonthlyReceiptSheet({
  userName,
  summary,
  onClose,
  onCopied,
}: MonthlyReceiptSheetProps) {
  const [copied, setCopied] = useState(false);
  const monthLabel = getMonthLabel(summary.monthKey);

  const handleCopyText = async () => {
    const lines = [
      `🦉 رسید ماهانه جغد — ${monthLabel}`,
      `کاربر: ${userName}`,
      `سقف بودجه ماهانه: ${formatToman(summary.totalBudget)} تومان`,
      `جمع کل مخارج: ${formatToman(summary.totalSpent)} تومان (${toPersianDigits(summary.percentUsed)}٪)`,
      summary.remaining >= 0
        ? `باقی‌مانده بودجه: ${formatToman(summary.remaining)} تومان`
        : `اضافه خرج ماه: ${formatToman(Math.abs(summary.remaining))} تومان`,
      `مخارج ثابت ماهانه: ${formatToman(summary.recurringTotal)} تومان`,
    ];
    try {
      await navigator.clipboard.writeText(lines.join('\n'));
      setCopied(true);
      onCopied();
      setTimeout(() => setCopied(false), 2000);
    } catch {
      onCopied();
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-[#1B2A4E]/45 backdrop-blur-xs flex items-end justify-center px-2"
      role="dialog"
      aria-modal="true"
      aria-label={`رسید ماهانه ${monthLabel}`}
    >
      <div className="w-full max-w-[420px] rounded-t-[32px] bg-white px-5 pb-5 pt-2 text-center shadow-2xl max-h-[90dvh] flex flex-col">
        {/* Drag handle matching mh-settlement-receipt-dismiss */}
        <button
          type="button"
          onClick={onClose}
          aria-label="بستن رسید ماهانه"
          className="w-20 h-6 mx-auto mb-2 flex items-start justify-center pt-1"
        >
          <span className="w-11 h-1.5 rounded-full bg-[#DDE1EC] block" />
        </button>

        <div className="overflow-y-auto flex-1">
          <div className="w-40 h-40 mx-auto mb-3 rounded-3xl bg-[#E4DCFF] flex items-center justify-center overflow-hidden">
            <OwlMascotImage
              src={summary.remaining >= 0 ? OWL_ASSETS.settled : OWL_ASSETS.overbudget}
              alt="رسید ماهانه جغد"
              blend="lavender"
              className="w-40 h-40"
            />
          </div>

          <h2 className="text-[22px] font-extrabold text-[#1B2A4E]">
            رسید ماهانه {monthLabel}
          </h2>
          <p className="text-[13px] text-[#454C66] mt-1">
            گزارش خلاصه دخل‌وخرج {userName}
          </p>
          <p className="text-[12px] text-[#646B84] mb-4">
            تعداد کل تراکنش‌ها: {toPersianDigits(summary.expenseCount)} مورد
          </p>

          <div className="rounded-[20px] bg-[#F4F5FB] p-4 space-y-2">
            <div className="flex items-baseline justify-center gap-1.5">
              <strong className="text-[26px] font-extrabold text-[#1B2A4E] tabular-nums">
                {formatToman(summary.totalSpent)}
              </strong>
              <span className="text-[14px] font-bold text-[#646B84]">تومان خرج شده</span>
            </div>
            <p className="text-[12px] text-[#646B84] tabular-nums">
              بودجه کل: {formatToman(summary.totalBudget)} تومان ·{' '}
              {summary.remaining >= 0
                ? `مانده: ${formatToman(summary.remaining)} ت`
                : `اضافه خرج: ${formatToman(Math.abs(summary.remaining))} ت`}
            </p>
            <div className="pt-2 mt-2 border-t border-[#E6E9F2] grid grid-cols-3 gap-2 text-[11px] text-[#454C66] tabular-nums">
              <div>
                <CreditCard className="w-3.5 h-3.5 mx-auto mb-0.5 text-[#5B3FD6]" />
                <span>کارت</span>
                <strong className="block font-bold text-[#1B2A4E]">
                  {formatToman(summary.paymentBreakdown.card)}
                </strong>
              </div>
              <div>
                <span className="block text-[11px] mb-0.5">🌐</span>
                <span>آنلاین</span>
                <strong className="block font-bold text-[#1B2A4E]">
                  {formatToman(summary.paymentBreakdown.online)}
                </strong>
              </div>
              <div>
                <span className="block text-[11px] mb-0.5">💵</span>
                <span>نقدی</span>
                <strong className="block font-bold text-[#1B2A4E]">
                  {formatToman(summary.paymentBreakdown.cash)}
                </strong>
              </div>
            </div>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2 pt-4 shrink-0">
          <button
            type="button"
            onClick={handleCopyText}
            className="min-h-[50px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[14px] font-extrabold inline-flex items-center justify-center gap-1.5"
          >
            {copied ? <Check className="w-4 h-4" /> : <Copy className="w-4 h-4" />}
            {copied ? 'کپی شد' : 'کپی گزارش'}
          </button>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[50px] rounded-[18px] bg-[#EDEEF6] hover:bg-[#E2E4F0] text-[#1B2A4E] text-[14px] font-extrabold"
          >
            بستن
          </button>
        </div>
      </div>
    </div>
  );
}
