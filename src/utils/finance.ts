import type {
  BankInfo,
  Category,
  CategorySummary,
  Expense,
  HomeMoodState,
  MonthSummary,
  PaymentMethod,
} from '../types';

const PERSIAN_DIGITS = ['۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'];

export function toEnglishDigits(input: string): string {
  return input
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660));
}

export function toPersianDigits(input: string | number): string {
  return String(input).replace(/\d/g, (d) => PERSIAN_DIGITS[Number(d)] ?? d);
}

export function formatToman(amount: number): string {
  if (!Number.isFinite(amount)) return '۰';
  const rounded = Math.round(Math.abs(amount));
  const formatted = new Intl.NumberFormat('fa-IR').format(rounded);
  return amount < 0 ? `−${formatted}` : formatted;
}

export function parseAmountInput(raw: string): number {
  const cleaned = toEnglishDigits(raw).replace(/[,\s٬،_]/g, '').trim();
  if (!cleaned) return 0;
  if (!/^\d+$/.test(cleaned)) return Number.NaN;
  const parsed = Number.parseInt(cleaned, 10);
  if (!Number.isSafeInteger(parsed) || parsed < 0 || parsed > 10_000_000_000_000) {
    return Number.NaN;
  }
  return parsed;
}

export function normalizeMobile(raw: string): string {
  return toEnglishDigits(raw).replace(/\D/g, '').slice(0, 11);
}

export function isValidIranMobile(raw: string): boolean {
  const digits = normalizeMobile(raw);
  return /^09\d{9}$/.test(digits);
}

export function normalizeCardNumber(raw: string): string {
  return toEnglishDigits(raw).replace(/\D/g, '').slice(0, 16);
}

export function formatCardNumber(raw: string, persian = true): string {
  const digits = normalizeCardNumber(raw);
  const grouped = digits.replace(/(\d{4})(?=\d)/g, '$1 ');
  return persian ? toPersianDigits(grouped) : grouped;
}

export function isValidLuhnCard(raw: string): boolean {
  const digits = normalizeCardNumber(raw);
  if (digits.length !== 16) return false;
  let sum = 0;
  for (let i = 0; i < 16; i += 1) {
    let val = Number(digits[i]);
    if (i % 2 === 0) {
      val *= 2;
      if (val > 9) val -= 9;
    }
    sum += val;
  }
  return sum % 10 === 0;
}

const IRAN_BANKS: Record<string, BankInfo> = {
  '603799': { name: 'بانک ملی ایران', shortName: 'ملی', color: '#0f4c81', bg: '#e6f0fa' },
  '610433': { name: 'بانک ملت', shortName: 'ملت', color: '#b91c1c', bg: '#fee2e2' },
  '621986': { name: 'بانک سامان', shortName: 'سامان', color: '#0284c7', bg: '#e0f2fe' },
  '502229': { name: 'بانک پاسارگاد', shortName: 'پاسارگاد', color: '#b45309', bg: '#fef3c7' },
  '62198619': { name: 'بلوبانک سامان', shortName: 'بلو', color: '#2563eb', bg: '#dbeafe' },
  '627353': { name: 'بانک تجارت', shortName: 'تجارت', color: '#1d4ed8', bg: '#dbeafe' },
  '585983': { name: 'بانک تجارت', shortName: 'تجارت', color: '#1d4ed8', bg: '#dbeafe' },
  '603769': { name: 'بانک صادرات ایران', shortName: 'صادرات', color: '#1e3a8a', bg: '#e0e7ff' },
  '603770': { name: 'بانک کشاورزی', shortName: 'کشاورزی', color: '#15803d', bg: '#dcfce7' },
  '589210': { name: 'بانک سپه', shortName: 'سپه', color: '#991b1b', bg: '#fee2e2' },
  '589463': { name: 'بانک رفاه کارگران', shortName: 'رفاه', color: '#0369a1', bg: '#e0f2fe' },
  '628023': { name: 'بانک مسکن', shortName: 'مسکن', color: '#c2410c', bg: '#ffedd5' },
  '504706': { name: 'بانک شهر', shortName: 'شهر', color: '#dc2626', bg: '#fee2e2' },
  '636214': { name: 'بانک آینده', shortName: 'آینده', color: '#7c2d12', bg: '#ffedd5' },
  '622106': { name: 'بانک پارسیان', shortName: 'پارسیان', color: '#92400e', bg: '#fef3c7' },
  '639346': { name: 'بانک سینا', shortName: 'سینا', color: '#4338ca', bg: '#e0e7ff' },
};

export function detectIranBank(raw: string): BankInfo | null {
  const digits = normalizeCardNumber(raw);
  if (digits.length < 6) return null;
  if (digits.length >= 8 && IRAN_BANKS[digits.slice(0, 8)]) {
    return IRAN_BANKS[digits.slice(0, 8)];
  }
  return IRAN_BANKS[digits.slice(0, 6)] ?? null;
}

export function computeCategorySummary(
  category: Category,
  expenses: Expense[],
  monthKey: string
): CategorySummary {
  const monthExpenses = expenses.filter(
    (e) => e.categoryId === category.id && e.monthKey === monthKey
  );
  const spent = monthExpenses.reduce((acc, e) => acc + e.amount, 0);
  const budget = Math.max(0, category.monthlyBudget);
  const remaining = budget - spent;
  const percentUsed = budget > 0 ? Math.round((spent / budget) * 100) : spent > 0 ? 100 : 0;

  let status: CategorySummary['status'] = 'good';
  if (monthExpenses.length === 0) {
    status = 'empty';
  } else if (budget > 0 && spent > budget) {
    status = 'over';
  } else if (budget > 0 && percentUsed >= 80) {
    status = 'near';
  }

  return {
    category,
    spent,
    budget,
    remaining,
    percentUsed,
    count: monthExpenses.length,
    status,
  };
}

export function computeMonthSummary(
  categories: Category[],
  expenses: Expense[],
  monthKey: string,
  monthlyBudgetCap: number,
  currentDayOfMonth = 15
): MonthSummary {
  const monthExpenses = expenses.filter((e) => e.monthKey === monthKey);
  const totalSpent = monthExpenses.reduce((acc, e) => acc + e.amount, 0);
  const sumCategoryBudgets = categories.reduce((acc, c) => acc + Math.max(0, c.monthlyBudget), 0);
  const totalBudget = monthlyBudgetCap > 0 ? monthlyBudgetCap : sumCategoryBudgets;
  const remaining = totalBudget - totalSpent;
  const percentUsed =
    totalBudget > 0 ? Math.round((totalSpent / totalBudget) * 100) : totalSpent > 0 ? 100 : 0;

  const recurringTotal = monthExpenses
    .filter((e) => e.expenseType === 'recurring')
    .reduce((acc, e) => acc + e.amount, 0);

  const safeDays = Math.max(1, Math.min(30, currentDayOfMonth));
  const dailyAverage = monthExpenses.length > 0 ? Math.round(totalSpent / safeDays) : 0;

  const paymentBreakdown: Record<PaymentMethod, number> = {
    card: 0,
    cash: 0,
    online: 0,
  };
  for (const exp of monthExpenses) {
    paymentBreakdown[exp.paymentMethod] += exp.amount;
  }

  const categorySummaries = categories
    .map((cat) => computeCategorySummary(cat, expenses, monthKey))
    .sort((a, b) => b.spent - a.spent);

  const overBudgetCategories = categorySummaries.filter((c) => c.status === 'over');
  const nearLimitCategories = categorySummaries.filter((c) => c.status === 'near');

  let mood: HomeMoodState = 'healthy';
  if (monthExpenses.length === 0) {
    mood = 'no-expenses';
  } else if (totalBudget > 0 && totalSpent > totalBudget) {
    mood = 'overbudget';
  } else if (
    (totalBudget > 0 && percentUsed >= 85) ||
    overBudgetCategories.length > 0
  ) {
    mood = 'warning';
  } else if (totalBudget > 0 && percentUsed <= 45) {
    mood = 'settled';
  } else {
    mood = 'healthy';
  }

  return {
    monthKey,
    totalSpent,
    totalBudget,
    remaining,
    percentUsed,
    expenseCount: monthExpenses.length,
    recurringTotal,
    dailyAverage,
    mood,
    categorySummaries,
    overBudgetCategories,
    nearLimitCategories,
    paymentBreakdown,
  };
}

export function formatRelativePersianDate(isoDate: string, nowIso?: string): string {
  const now = nowIso ? new Date(nowIso).getTime() : Date.now();
  const target = new Date(isoDate).getTime();
  if (Number.isNaN(target)) return 'امروز';
  const diffSec = Math.max(0, Math.floor((now - target) / 1000));
  if (diffSec < 60) return 'لحظاتی پیش';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${toPersianDigits(diffMin)} دقیقه پیش`;
  const diffHours = Math.floor(diffMin / 60);
  if (diffHours < 24) return `${toPersianDigits(diffHours)} ساعت پیش`;
  const diffDays = Math.floor(diffHours / 24);
  if (diffDays === 1) return 'دیروز';
  if (diffDays < 7) return `${toPersianDigits(diffDays)} روز پیش`;
  return new Intl.DateTimeFormat('fa-IR', {
    month: 'long',
    day: 'numeric',
  }).format(new Date(target));
}

export const PAYMENT_METHOD_LABELS: Record<PaymentMethod, string> = {
  card: 'کارت بانکی',
  cash: 'نقدی',
  online: 'پرداخت آنلاین',
};

const JALALI_MONTH_NAMES = [
  'فروردین',
  'اردیبهشت',
  'خرداد',
  'تیر',
  'مرداد',
  'شهریور',
  'مهر',
  'آبان',
  'آذر',
  'دی',
  'بهمن',
  'اسفند',
];

export function getMonthLabel(monthKey: string): string {
  const match = /^(\d{4})-(\d{2})$/.exec(monthKey);
  if (!match) return monthKey;
  const year = match[1];
  const monthIdx = Number.parseInt(match[2], 10) - 1;
  const name = JALALI_MONTH_NAMES[monthIdx];
  if (!name) return monthKey;
  return `${name} ${toPersianDigits(year)}`;
}

export function shiftJalaliMonth(monthKey: string, delta: number): string {
  const match = /^(\d{4})-(\d{2})$/.exec(monthKey);
  if (!match) return monthKey;
  const year = Number.parseInt(match[1], 10);
  const month = Number.parseInt(match[2], 10);
  const totalMonths = year * 12 + (month - 1) + delta;
  const nextYear = Math.floor(totalMonths / 12);
  const nextMonth = ((totalMonths % 12) + 12) % 12 + 1;
  return `${nextYear}-${String(nextMonth).padStart(2, '0')}`;
}

export function getPasswordStrength(password: string): {
  level: 0 | 1 | 2 | 3;
  label: string;
  color: string;
} {
  if (!password) return { level: 0, label: '', color: '#DDE1EC' };
  let score = 0;
  if (password.length >= 6) score += 1;
  if (password.length >= 10 || (/[a-zA-Z]/.test(password) && /\d/.test(password))) score += 1;
  if (/[^a-zA-Z0-9]/.test(password) || (/[A-Z]/.test(password) && /[a-z]/.test(password))) {
    score += 1;
  }
  if (score <= 1) return { level: 1, label: 'ضعیف', color: '#C4323A' };
  if (score === 2) return { level: 2, label: 'متوسط', color: '#D97706' };
  return { level: 3, label: 'قوی', color: '#23794F' };
}

export function getCurrentJalaliDay(date = new Date()): number {
  try {
    const raw = new Intl.DateTimeFormat('en-US-u-ca-persian', { day: 'numeric' }).format(date);
    const parsed = Number.parseInt(toEnglishDigits(raw).replace(/\D/g, ''), 10);
    if (Number.isInteger(parsed) && parsed >= 1 && parsed <= 31) {
      return parsed;
    }
  } catch {
    // fallback below
  }
  return Math.min(30, Math.max(1, date.getDate()));
}
