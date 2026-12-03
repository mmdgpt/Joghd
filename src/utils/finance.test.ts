import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeCategorySummary,
  computeMonthSummary,
  detectIranBank,
  formatCardNumber,
  formatToman,
  getCurrentJalaliDay,
  getMonthLabel,
  getPasswordStrength,
  isValidIranMobile,
  isValidLuhnCard,
  parseAmountInput,
  shiftJalaliMonth,
  toEnglishDigits,
  toPersianDigits,
} from './finance';
import type { Category, Expense } from '../types';

test('digit conversion and Persian Toman formatting', () => {
  assert.equal(toEnglishDigits('۰۹۱۲۳۴۵۶۷۸۹'), '09123456789');
  assert.equal(toPersianDigits('450000'), '۴۵۰۰۰۰');
  assert.equal(parseAmountInput('۴۵۰,۰۰۰'), 450000);
  assert.equal(parseAmountInput('1,250,000'), 1250000);
  assert.equal(parseAmountInput(''), 0);
  assert.ok(Number.isNaN(parseAmountInput('12abc')));
  assert.equal(formatToman(1250000), '۱٬۲۵۰٬۰۰۰');
  assert.equal(formatToman(-50000), '−۵۰٬۰۰۰');
});

test('Iranian mobile and bank card validation', () => {
  assert.equal(isValidIranMobile('۰۹۱۲۳۴۵۶۷۸۹'), true);
  assert.equal(isValidIranMobile('09123456789'), true);
  assert.equal(isValidIranMobile('08123456789'), false);
  assert.equal(isValidIranMobile('09123'), false);

  // Valid Luhn 16-digit card starting with Bank Melli BIN 603799
  assert.equal(isValidLuhnCard('6037991122334455'), true);
  assert.equal(isValidLuhnCard('6037991122334453'), false);
  assert.equal(detectIranBank('6037991122334455')?.shortName, 'ملی');
  assert.equal(detectIranBank('6219861912345678')?.shortName, 'بلو');
  assert.equal(formatCardNumber('6037991122334455', false), '6037 9911 2233 4455');
});

test('monthly summary and owl mood transitions', () => {
  const categories: Category[] = [
    {
      id: 'cat-food',
      name: 'خوراک',
      emoji: '🍕',
      tone: 'rose',
      monthlyBudget: 3_000_000,
      createdAt: '2026-11-22T10:00:00Z',
    },
    {
      id: 'cat-home',
      name: 'خانه',
      emoji: '🏠',
      tone: 'purple',
      monthlyBudget: 7_000_000,
      createdAt: '2026-11-22T10:00:00Z',
    },
  ];

  // Empty month -> no-expenses mood
  const emptySummary = computeMonthSummary(categories, [], '1405-09', 10_000_000, 10);
  assert.equal(emptySummary.mood, 'no-expenses');
  assert.equal(emptySummary.totalSpent, 0);
  assert.equal(emptySummary.remaining, 10_000_000);

  // Low spend -> settled mood (<= 45%)
  const lowExpenses: Expense[] = [
    {
      id: 'e1',
      categoryId: 'cat-food',
      monthKey: '1405-09',
      title: 'ناهار',
      amount: 1_000_000,
      paymentMethod: 'card',
      expenseType: 'regular',
      dayOfMonth: 2,
      createdAt: '2026-11-25T10:00:00Z',
    },
  ];
  const lowSummary = computeMonthSummary(categories, lowExpenses, '1405-09', 10_000_000, 10);
  assert.equal(lowSummary.mood, 'settled');
  assert.equal(lowSummary.percentUsed, 10);

  // Healthy mid-month spend (~60%) -> healthy mood
  const midExpenses: Expense[] = [
    ...lowExpenses,
    {
      id: 'e2',
      categoryId: 'cat-home',
      monthKey: '1405-09',
      title: 'اجاره',
      amount: 5_000_000,
      paymentMethod: 'online',
      expenseType: 'recurring',
      dayOfMonth: 5,
      createdAt: '2026-11-28T10:00:00Z',
    },
  ];
  const midSummary = computeMonthSummary(categories, midExpenses, '1405-09', 10_000_000, 10);
  assert.equal(midSummary.mood, 'healthy');
  assert.equal(midSummary.remaining, 4_000_000);
  assert.equal(midSummary.recurringTotal, 5_000_000);
  assert.equal(midSummary.paymentBreakdown.online, 5_000_000);
  assert.equal(midSummary.paymentBreakdown.card, 1_000_000);

  // Over total budget -> overbudget mood
  const overExpenses: Expense[] = [
    ...midExpenses,
    {
      id: 'e3',
      categoryId: 'cat-food',
      monthKey: '1405-09',
      title: 'مهمانی بزرگ',
      amount: 5_500_000,
      paymentMethod: 'cash',
      expenseType: 'regular',
      dayOfMonth: 9,
      createdAt: '2026-12-01T10:00:00Z',
    },
  ];
  const overSummary = computeMonthSummary(categories, overExpenses, '1405-09', 10_000_000, 10);
  assert.equal(overSummary.mood, 'overbudget');
  assert.equal(overSummary.remaining, -1_500_000);
  assert.equal(overSummary.overBudgetCategories.length, 1);

  const foodSummary = computeCategorySummary(categories[0], overExpenses, '1405-09');
  assert.equal(foodSummary.status, 'over');
  assert.equal(foodSummary.spent, 6_500_000);
});

test('Jalali month navigation, formatting, and password strength', () => {
  assert.equal(getMonthLabel('1405-09'), 'آذر ۱۴۰۵');
  assert.equal(getMonthLabel('1405-01'), 'فروردین ۱۴۰۵');
  assert.equal(shiftJalaliMonth('1405-12', 1), '1406-01');
  assert.equal(shiftJalaliMonth('1405-01', -1), '1404-12');
  assert.equal(shiftJalaliMonth('1405-09', -1), '1405-08');

  const day = getCurrentJalaliDay();
  assert.ok(day >= 1 && day <= 31);

  assert.equal(getPasswordStrength('').level, 0);
  assert.equal(getPasswordStrength('12345').level, 1);
  assert.equal(getPasswordStrength('secret123').level, 2);
  assert.equal(getPasswordStrength('StrongPass123!').level, 3);
});
