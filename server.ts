import crypto from 'node:crypto';
import path from 'node:path';
import express, { type NextFunction, type Request, type Response } from 'express';
import {
  createSessionToken,
  validatePassword,
  validateUsername,
  verifySessionToken,
} from './server/auth';
import { JoghdStore } from './server/store';
import type {
  ActivityItem,
  Category,
  CategoryTone,
  Expense,
  ExpenseType,
  PaymentMethod,
} from './src/types';
import {
  formatToman,
  getMonthLabel,
  isValidLuhnCard,
  normalizeCardNumber,
  PAYMENT_METHOD_LABELS,
} from './src/utils/finance';

const VALID_TONES = new Set<CategoryTone>([
  'purple',
  'rose',
  'sky',
  'slate',
  'amber',
  'emerald',
]);
const VALID_PAYMENT_METHODS = new Set<PaymentMethod>(['card', 'cash', 'online']);
const VALID_EXPENSE_TYPES = new Set<ExpenseType>(['regular', 'recurring']);
const MONTH_KEY_RE = /^\d{4}-(0[1-9]|1[0-2])$/;

interface AuthenticatedRequest extends Request {
  auth?: {
    userId: string;
    sessionId: string;
  };
}

function isSafeNonNegativeInt(v: unknown, max = 10_000_000_000_000): v is number {
  return typeof v === 'number' && Number.isSafeInteger(v) && v >= 0 && v <= max;
}

export function createApp(store = new JoghdStore()) {
  const app = express();
  app.use(express.json({ limit: '1mb' }));

  // Lightweight per-IP rate limiter for auth endpoints (30 attempts / 15 min)
  const authRateMap = new Map<string, { count: number; resetAt: number }>();
  const authRateLimit = (req: Request, res: Response, next: NextFunction) => {
    const ip = req.ip || req.socket.remoteAddress || 'unknown';
    const now = Date.now();
    const bucket = authRateMap.get(ip);
    if (!bucket || now > bucket.resetAt) {
      authRateMap.set(ip, { count: 1, resetAt: now + 15 * 60 * 1000 });
      next();
      return;
    }
    if (bucket.count >= 30) {
      res.status(429).json({ error: 'تعداد تلاش‌ها زیاد شده؛ چند دقیقه بعد دوباره امتحان کن.' });
      return;
    }
    bucket.count += 1;
    next();
  };

  const requireAuth = (req: AuthenticatedRequest, res: Response, next: NextFunction) => {
    const header = req.headers.authorization;
    if (!header || !header.startsWith('Bearer ')) {
      res.status(401).json({ error: 'برای ادامه باید وارد حساب کاربری شوی.' });
      return;
    }
    const token = header.slice('Bearer '.length).trim();
    const verified = verifySessionToken(token);
    if (!verified || !store.isSessionValid(verified.sid, verified.uid)) {
      res.status(401).json({ error: 'نشست کاربری منقضی شده؛ دوباره وارد شو.' });
      return;
    }
    req.auth = { userId: verified.uid, sessionId: verified.sid };
    next();
  };

  /* =================== Auth Routes =================== */
  app.post('/api/auth/register', authRateLimit, (req: Request, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const rawUsername = typeof body.username === 'string' ? body.username : '';
    const rawPassword = typeof body.password === 'string' ? body.password : '';
    const rawDisplayName = typeof body.displayName === 'string' ? body.displayName.trim() : '';

    if (rawDisplayName.length < 2 || rawDisplayName.length > 60) {
      res.status(400).json({ error: 'نام نمایشی باید بین ۲ تا ۶۰ کاراکتر باشد.' });
      return;
    }
    const userCheck = validateUsername(rawUsername);
    if (!userCheck.ok) {
      res.status(400).json({ error: userCheck.error });
      return;
    }
    const passCheck = validatePassword(rawPassword);
    if (!passCheck.ok) {
      res.status(400).json({ error: passCheck.error });
      return;
    }

    try {
      const { user, workspace, sessionId } = store.registerUser(
        userCheck.normalized,
        rawPassword,
        rawDisplayName
      );
      const token = createSessionToken(user.id, sessionId);
      res.status(201).json({ token, workspace });
    } catch (err) {
      if (err instanceof Error && err.message === 'USERNAME_EXISTS') {
        res.status(409).json({ error: 'این نام کاربری قبلاً ثبت شده؛ نام کاربری دیگری انتخاب کن.' });
        return;
      }
      res.status(500).json({ error: 'خطا در ساخت حساب کاربری.' });
    }
  });

  app.post('/api/auth/login', authRateLimit, (req: Request, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const rawUsername = typeof body.username === 'string' ? body.username : '';
    const rawPassword = typeof body.password === 'string' ? body.password : '';

    if (!rawUsername.trim() || !rawPassword) {
      res.status(400).json({ error: 'نام کاربری و رمز عبور را وارد کن.' });
      return;
    }

    const result = store.authenticateUser(rawUsername, rawPassword);
    if (!result) {
      res.status(401).json({ error: 'نام کاربری یا رمز عبور اشتباه است.' });
      return;
    }

    const token = createSessionToken(result.user.id, result.sessionId);
    res.json({ token, workspace: result.workspace });
  });

  app.post('/api/auth/logout', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    if (req.auth) {
      store.revokeSession(req.auth.sessionId);
    }
    res.json({ ok: true });
  });

  app.post('/api/auth/change-password', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const currentPassword = typeof body.currentPassword === 'string' ? body.currentPassword : '';
    const newPassword = typeof body.newPassword === 'string' ? body.newPassword : '';

    if (!currentPassword) {
      res.status(400).json({ error: 'رمز عبور فعلی را وارد کن.' });
      return;
    }
    const passCheck = validatePassword(newPassword);
    if (!passCheck.ok) {
      res.status(400).json({ error: passCheck.error });
      return;
    }

    const changed = store.changePassword(req.auth!.userId, currentPassword, newPassword);
    if (!changed) {
      res.status(400).json({ error: 'رمز عبور فعلی نادرست است.' });
      return;
    }
    res.json({ ok: true });
  });

  /* =================== Protected Workspace Routes =================== */
  app.get('/api/me/state', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const workspace = store.getWorkspace(req.auth!.userId);
    if (!workspace) {
      res.status(404).json({ error: 'اطلاعات کاربری یافت نشد.' });
      return;
    }
    res.json({ workspace });
  });

  app.put('/api/me/month', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const activeMonth = typeof body.activeMonth === 'string' ? body.activeMonth.trim() : '';
    if (!MONTH_KEY_RE.test(activeMonth)) {
      res.status(400).json({ error: 'فرمت ماه نامعتبر است.' });
      return;
    }
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      activeMonth,
    }));
    res.json({ workspace });
  });

  app.put('/api/me/profile', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const name = typeof body.name === 'string' ? body.name.trim() : '';
    const avatarId = typeof body.avatarId === 'number' ? body.avatarId : 1;
    const rawCard = typeof body.card === 'string' ? body.card : '';
    const monthlyBudget = typeof body.monthlyBudget === 'number' ? body.monthlyBudget : 0;
    const pushEnabled = typeof body.pushEnabled === 'boolean' ? body.pushEnabled : true;

    if (name.length < 1 || name.length > 60) {
      res.status(400).json({ error: 'نام نمایشی باید بین ۱ تا ۶۰ کاراکتر باشد.' });
      return;
    }
    if (!Number.isInteger(avatarId) || avatarId < 1 || avatarId > 9) {
      res.status(400).json({ error: 'آواتار انتخاب‌شده معتبر نیست.' });
      return;
    }
    if (!isSafeNonNegativeInt(monthlyBudget)) {
      res.status(400).json({ error: 'مبلغ بودجه ماهانه معتبر نیست.' });
      return;
    }
    const card = normalizeCardNumber(rawCard);
    if (card.length > 0 && (card.length !== 16 || !isValidLuhnCard(card))) {
      res.status(400).json({ error: 'شماره کارت ۱۶ رقمی معتبر نیست.' });
      return;
    }

    const nowIso = new Date().toISOString();
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => {
      const budgetChanged = ws.profile.monthlyBudget !== monthlyBudget;
      const nextActivities: ActivityItem[] = budgetChanged
        ? [
            {
              id: `act-${crypto.randomUUID()}`,
              icon: 'budget',
              summary: `سقف بودجه ماهانه ${getMonthLabel(ws.activeMonth)} تنظیم شد`,
              detail: `سقف بودجه کل ماه: ${formatToman(monthlyBudget)} تومان`,
              financialLabel: `${formatToman(monthlyBudget)} تومان`,
              status: 'credit',
              monthKey: ws.activeMonth,
              createdAt: nowIso,
            },
            ...ws.activities,
          ]
        : ws.activities;

      return {
        ...ws,
        profile: {
          ...ws.profile,
          name,
          avatarId,
          card,
          monthlyBudget,
          pushEnabled,
        },
        activities: nextActivities,
      };
    });

    res.json({ workspace });
  });

  app.post('/api/me/categories', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const name = typeof body.name === 'string' ? body.name.trim() : '';
    const emoji = typeof body.emoji === 'string' ? body.emoji.trim().slice(0, 8) : '🏠';
    const tone = typeof body.tone === 'string' && VALID_TONES.has(body.tone as CategoryTone)
      ? (body.tone as CategoryTone)
      : 'purple';
    const monthlyBudget = typeof body.monthlyBudget === 'number' ? body.monthlyBudget : 0;
    const description = typeof body.description === 'string' ? body.description.trim().slice(0, 200) : '';

    if (name.length < 1 || name.length > 60) {
      res.status(400).json({ error: 'نام دسته باید بین ۱ تا ۶۰ کاراکتر باشد.' });
      return;
    }
    if (!isSafeNonNegativeInt(monthlyBudget)) {
      res.status(400).json({ error: 'بودجه ماهانه دسته معتبر نیست.' });
      return;
    }

    const nowIso = new Date().toISOString();
    const newCat: Category = {
      id: `cat-${crypto.randomUUID()}`,
      name,
      emoji: emoji || '🏠',
      tone,
      monthlyBudget,
      description: description || undefined,
      createdAt: nowIso,
    };

    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      categories: [...ws.categories, newCat],
      activities: [
        {
          id: `act-${crypto.randomUUID()}`,
          icon: 'category',
          summary: `دسته جدید «${name}» ساخته شد`,
          detail: `سقف بودجه ماهانه: ${formatToman(monthlyBudget)} تومان`,
          financialLabel: `${formatToman(monthlyBudget)} تومان`,
          status: 'credit',
          categoryId: newCat.id,
          monthKey: ws.activeMonth,
          createdAt: nowIso,
        },
        ...ws.activities,
      ],
    }));

    res.status(201).json({ category: newCat, workspace });
  });

  app.put('/api/me/categories/:id', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const categoryId = req.params.id;
    const body = (req.body ?? {}) as Record<string, unknown>;
    const name = typeof body.name === 'string' ? body.name.trim() : '';
    const emoji = typeof body.emoji === 'string' ? body.emoji.trim().slice(0, 8) : '🏠';
    const tone = typeof body.tone === 'string' && VALID_TONES.has(body.tone as CategoryTone)
      ? (body.tone as CategoryTone)
      : 'purple';
    const monthlyBudget = typeof body.monthlyBudget === 'number' ? body.monthlyBudget : 0;
    const description = typeof body.description === 'string' ? body.description.trim().slice(0, 200) : '';

    if (name.length < 1 || name.length > 60) {
      res.status(400).json({ error: 'نام دسته معتبر نیست.' });
      return;
    }
    if (!isSafeNonNegativeInt(monthlyBudget)) {
      res.status(400).json({ error: 'بودجه ماهانه دسته معتبر نیست.' });
      return;
    }

    const current = store.getWorkspace(req.auth!.userId);
    if (!current || !current.categories.some((c) => c.id === categoryId)) {
      res.status(404).json({ error: 'دسته مورد نظر یافت نشد.' });
      return;
    }

    const nowIso = new Date().toISOString();
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      categories: ws.categories.map((c) =>
        c.id === categoryId
          ? {
              ...c,
              name,
              emoji: emoji || c.emoji,
              tone,
              monthlyBudget,
              description: description || undefined,
            }
          : c
      ),
      activities: [
        {
          id: `act-${crypto.randomUUID()}`,
          icon: 'budget',
          summary: `بودجه دسته «${name}» به‌روزرسانی شد`,
          detail: `سقف جدید ماهانه: ${formatToman(monthlyBudget)} تومان`,
          categoryId,
          monthKey: ws.activeMonth,
          createdAt: nowIso,
        },
        ...ws.activities,
      ],
    }));

    res.json({ workspace });
  });

  app.delete('/api/me/categories/:id', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const categoryId = req.params.id;
    const current = store.getWorkspace(req.auth!.userId);
    const target = current?.categories.find((c) => c.id === categoryId);
    if (!target) {
      res.status(404).json({ error: 'دسته مورد نظر یافت نشد.' });
      return;
    }

    const nowIso = new Date().toISOString();
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      categories: ws.categories.filter((c) => c.id !== categoryId),
      expenses: ws.expenses.filter((e) => e.categoryId !== categoryId),
      activities: [
        {
          id: `act-${crypto.randomUUID()}`,
          icon: 'delete',
          summary: `دسته «${target.name}» حذف شد`,
          detail: 'تمام مخارج مرتبط با این دسته پاک شدند',
          monthKey: ws.activeMonth,
          createdAt: nowIso,
        },
        ...ws.activities,
      ],
    }));

    res.json({ workspace });
  });

  app.post('/api/me/expenses', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const categoryId = typeof body.categoryId === 'string' ? body.categoryId : '';
    const title = typeof body.title === 'string' ? body.title.trim() : '';
    const amount = typeof body.amount === 'number' ? body.amount : 0;
    const paymentMethod =
      typeof body.paymentMethod === 'string' &&
      VALID_PAYMENT_METHODS.has(body.paymentMethod as PaymentMethod)
        ? (body.paymentMethod as PaymentMethod)
        : 'card';
    const expenseType =
      typeof body.expenseType === 'string' &&
      VALID_EXPENSE_TYPES.has(body.expenseType as ExpenseType)
        ? (body.expenseType as ExpenseType)
        : 'regular';
    const dayOfMonth = typeof body.dayOfMonth === 'number' ? Math.round(body.dayOfMonth) : 1;
    const note = typeof body.note === 'string' ? body.note.trim().slice(0, 200) : '';
    const monthKey = typeof body.monthKey === 'string' ? body.monthKey.trim() : '';

    if (title.length < 1 || title.length > 120) {
      res.status(400).json({ error: 'عنوان خرج باید بین ۱ تا ۱۲۰ کاراکتر باشد.' });
      return;
    }
    if (!isSafeNonNegativeInt(amount) || amount <= 0) {
      res.status(400).json({ error: 'مبلغ خرج باید عدد صحیح بزرگ‌تر از صفر باشد.' });
      return;
    }
    if (dayOfMonth < 1 || dayOfMonth > 31) {
      res.status(400).json({ error: 'روز ماه معتبر نیست.' });
      return;
    }

    const current = store.getWorkspace(req.auth!.userId);
    if (!current || !current.categories.some((c) => c.id === categoryId)) {
      res.status(400).json({ error: 'دسته‌بندی انتخاب‌شده معتبر نیست.' });
      return;
    }

    const resolvedMonth = MONTH_KEY_RE.test(monthKey) ? monthKey : current.activeMonth;
    const nowIso = new Date().toISOString();
    const newExp: Expense = {
      id: `exp-${crypto.randomUUID()}`,
      categoryId,
      monthKey: resolvedMonth,
      title,
      amount,
      paymentMethod,
      expenseType,
      note: note || undefined,
      dayOfMonth,
      createdAt: nowIso,
    };

    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      expenses: [newExp, ...ws.expenses],
      activities: [
        {
          id: `act-${crypto.randomUUID()}`,
          icon: 'expense',
          summary: 'خرج جدید ثبت شد',
          detail: `${title} · ${PAYMENT_METHOD_LABELS[paymentMethod]}`,
          financialLabel: `−${formatToman(amount)} تومان`,
          status: 'debt',
          categoryId,
          expenseId: newExp.id,
          monthKey: resolvedMonth,
          createdAt: nowIso,
        },
        ...ws.activities,
      ],
    }));

    res.status(201).json({ expense: newExp, workspace });
  });

  app.put('/api/me/expenses/:id', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const expenseId = req.params.id;
    const body = (req.body ?? {}) as Record<string, unknown>;
    const categoryId = typeof body.categoryId === 'string' ? body.categoryId : '';
    const title = typeof body.title === 'string' ? body.title.trim() : '';
    const amount = typeof body.amount === 'number' ? body.amount : 0;
    const paymentMethod =
      typeof body.paymentMethod === 'string' &&
      VALID_PAYMENT_METHODS.has(body.paymentMethod as PaymentMethod)
        ? (body.paymentMethod as PaymentMethod)
        : 'card';
    const expenseType =
      typeof body.expenseType === 'string' &&
      VALID_EXPENSE_TYPES.has(body.expenseType as ExpenseType)
        ? (body.expenseType as ExpenseType)
        : 'regular';
    const dayOfMonth = typeof body.dayOfMonth === 'number' ? Math.round(body.dayOfMonth) : 1;
    const note = typeof body.note === 'string' ? body.note.trim().slice(0, 200) : '';

    if (title.length < 1 || title.length > 120) {
      res.status(400).json({ error: 'عنوان خرج معتبر نیست.' });
      return;
    }
    if (!isSafeNonNegativeInt(amount) || amount <= 0) {
      res.status(400).json({ error: 'مبلغ خرج معتبر نیست.' });
      return;
    }
    if (dayOfMonth < 1 || dayOfMonth > 31) {
      res.status(400).json({ error: 'روز ماه معتبر نیست.' });
      return;
    }

    const current = store.getWorkspace(req.auth!.userId);
    const existing = current?.expenses.find((e) => e.id === expenseId);
    if (!current || !existing) {
      res.status(404).json({ error: 'خرج مورد نظر یافت نشد.' });
      return;
    }
    if (!current.categories.some((c) => c.id === categoryId)) {
      res.status(400).json({ error: 'دسته‌بندی انتخاب‌شده معتبر نیست.' });
      return;
    }

    const nowIso = new Date().toISOString();
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      expenses: ws.expenses.map((e) =>
        e.id === expenseId
          ? {
              ...e,
              categoryId,
              title,
              amount,
              paymentMethod,
              expenseType,
              dayOfMonth,
              note: note || undefined,
            }
          : e
      ),
      activities: [
        {
          id: `act-${crypto.randomUUID()}`,
          icon: 'expense',
          summary: 'خرج ویرایش شد',
          detail: `${title} · ${PAYMENT_METHOD_LABELS[paymentMethod]}`,
          financialLabel: `−${formatToman(amount)} تومان`,
          status: 'debt',
          categoryId,
          expenseId,
          monthKey: existing.monthKey,
          createdAt: nowIso,
        },
        ...ws.activities,
      ],
    }));

    res.json({ workspace });
  });

  app.delete('/api/me/expenses/:id', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const expenseId = req.params.id;
    const current = store.getWorkspace(req.auth!.userId);
    const target = current?.expenses.find((e) => e.id === expenseId);
    if (!target) {
      res.status(404).json({ error: 'خرج مورد نظر یافت نشد.' });
      return;
    }

    const nowIso = new Date().toISOString();
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      expenses: ws.expenses.filter((e) => e.id !== expenseId),
      activities: [
        {
          id: `act-${crypto.randomUUID()}`,
          icon: 'delete',
          summary: 'یک خرج حذف شد',
          detail: target.title,
          financialLabel: `${formatToman(target.amount)} تومان`,
          status: 'neutral',
          categoryId: target.categoryId,
          monthKey: target.monthKey,
          createdAt: nowIso,
        },
        ...ws.activities.map((a) =>
          a.expenseId === expenseId ? { ...a, expenseId: undefined } : a
        ),
      ],
    }));

    res.json({ workspace });
  });

  app.post('/api/me/expenses/copy-recurring', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const sourceMonth = typeof body.sourceMonth === 'string' ? body.sourceMonth.trim() : '';
    const targetMonth = typeof body.targetMonth === 'string' ? body.targetMonth.trim() : '';

    if (!MONTH_KEY_RE.test(sourceMonth) || !MONTH_KEY_RE.test(targetMonth)) {
      res.status(400).json({ error: 'ماه مبدا یا مقصد معتبر نیست.' });
      return;
    }

    const current = store.getWorkspace(req.auth!.userId);
    if (!current) {
      res.status(404).json({ error: 'اطلاعات کاربری یافت نشد.' });
      return;
    }

    const recurring = current.expenses.filter(
      (e) => e.monthKey === sourceMonth && e.expenseType === 'recurring'
    );
    if (recurring.length === 0) {
      res.status(400).json({ error: 'در ماه قبل هیچ هزینه ثابت ماهانه‌ای ثبت نشده است.' });
      return;
    }

    const nowIso = new Date().toISOString();
    const cloned: Expense[] = recurring.map((e) => ({
      ...e,
      id: `exp-${crypto.randomUUID()}`,
      monthKey: targetMonth,
      createdAt: nowIso,
    }));

    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      expenses: [...cloned, ...ws.expenses],
      activities: [
        {
          id: `act-${crypto.randomUUID()}`,
          icon: 'budget',
          summary: 'مخارج ثابت ماه قبل کپی شدند',
          detail: `${cloned.length} مورد هزینه ثابت به ${getMonthLabel(targetMonth)} منتقل شد`,
          monthKey: targetMonth,
          createdAt: nowIso,
        },
        ...ws.activities,
      ],
    }));

    res.json({ copiedCount: cloned.length, workspace });
  });

  app.post('/api/me/reminders/dismiss', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const reminderId = typeof body.reminderId === 'string' ? body.reminderId.trim().slice(0, 64) : '';
    if (!reminderId) {
      res.status(400).json({ error: 'شناسه یادآور معتبر نیست.' });
      return;
    }
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      dismissedReminderIds: ws.dismissedReminderIds.includes(reminderId)
        ? ws.dismissedReminderIds
        : [...ws.dismissedReminderIds, reminderId],
    }));
    res.json({ workspace });
  });

  app.post('/api/me/import', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    const categoriesRaw = Array.isArray(body.categories) ? body.categories : null;
    const expensesRaw = Array.isArray(body.expenses) ? body.expenses : null;
    const monthlyBudget =
      typeof body.monthlyBudget === 'number' && isSafeNonNegativeInt(body.monthlyBudget)
        ? body.monthlyBudget
        : undefined;

    if (!categoriesRaw || !expensesRaw || categoriesRaw.length > 100 || expensesRaw.length > 5000) {
      res.status(400).json({ error: 'ساختار فایل پشتیبان معتبر نیست.' });
      return;
    }

    const sanitizedCategories: Category[] = [];
    const categoryIdSet = new Set<string>();
    for (const item of categoriesRaw) {
      if (!item || typeof item !== 'object') continue;
      const c = item as Record<string, unknown>;
      const id = typeof c.id === 'string' && c.id.trim() ? c.id.trim().slice(0, 80) : `cat-${crypto.randomUUID()}`;
      const name = typeof c.name === 'string' ? c.name.trim().slice(0, 60) : '';
      if (!name) continue;
      const emoji = typeof c.emoji === 'string' && c.emoji.trim() ? c.emoji.trim().slice(0, 8) : '🏠';
      const tone = VALID_TONES.has(c.tone as CategoryTone) ? (c.tone as CategoryTone) : 'purple';
      const budget = isSafeNonNegativeInt(c.monthlyBudget) ? c.monthlyBudget : 0;
      const description = typeof c.description === 'string' ? c.description.trim().slice(0, 200) : undefined;
      const createdAt = typeof c.createdAt === 'string' ? c.createdAt : new Date().toISOString();
      sanitizedCategories.push({ id, name, emoji, tone, monthlyBudget: budget, description, createdAt });
      categoryIdSet.add(id);
    }

    const sanitizedExpenses: Expense[] = [];
    for (const item of expensesRaw) {
      if (!item || typeof item !== 'object') continue;
      const e = item as Record<string, unknown>;
      const categoryId = typeof e.categoryId === 'string' ? e.categoryId : '';
      if (!categoryIdSet.has(categoryId)) continue;
      const title = typeof e.title === 'string' ? e.title.trim().slice(0, 120) : '';
      const amount = isSafeNonNegativeInt(e.amount) ? e.amount : 0;
      const monthKey = typeof e.monthKey === 'string' && MONTH_KEY_RE.test(e.monthKey) ? e.monthKey : '';
      if (!title || amount <= 0 || !monthKey) continue;
      const paymentMethod = VALID_PAYMENT_METHODS.has(e.paymentMethod as PaymentMethod)
        ? (e.paymentMethod as PaymentMethod)
        : 'card';
      const expenseType = VALID_EXPENSE_TYPES.has(e.expenseType as ExpenseType)
        ? (e.expenseType as ExpenseType)
        : 'regular';
      const dayOfMonth =
        typeof e.dayOfMonth === 'number' && e.dayOfMonth >= 1 && e.dayOfMonth <= 31
          ? Math.round(e.dayOfMonth)
          : 1;
      const note = typeof e.note === 'string' ? e.note.trim().slice(0, 200) : undefined;
      const createdAt = typeof e.createdAt === 'string' ? e.createdAt : new Date().toISOString();
      sanitizedExpenses.push({
        id: typeof e.id === 'string' && e.id.trim() ? e.id.trim().slice(0, 80) : `exp-${crypto.randomUUID()}`,
        categoryId,
        monthKey,
        title,
        amount,
        paymentMethod,
        expenseType,
        dayOfMonth,
        note,
        createdAt,
      });
    }

    const nowIso = new Date().toISOString();
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      profile: {
        ...ws.profile,
        monthlyBudget: monthlyBudget ?? ws.profile.monthlyBudget,
      },
      categories: sanitizedCategories,
      expenses: sanitizedExpenses,
      activities: [
        {
          id: `act-${crypto.randomUUID()}`,
          icon: 'budget',
          summary: 'بازیابی فایل پشتیبان انجام شد',
          detail: `${sanitizedCategories.length} دسته و ${sanitizedExpenses.length} خرج بازیابی شد`,
          monthKey: ws.activeMonth,
          createdAt: nowIso,
        },
        ...ws.activities,
      ],
    }));

    res.json({ workspace });
  });

  app.delete('/api/me/data', requireAuth, (req: AuthenticatedRequest, res: Response) => {
    const workspace = store.updateWorkspace(req.auth!.userId, (ws) => ({
      ...ws,
      profile: {
        ...ws.profile,
        monthlyBudget: 0,
        card: '',
      },
      categories: [],
      expenses: [],
      activities: [],
      dismissedReminderIds: [],
    }));
    res.json({ workspace });
  });

  app.use('/api', (_req: Request, res: Response) => {
    res.status(404).json({ error: 'مسیر مورد نظر یافت نشد.' });
  });

  app.use((err: unknown, _req: Request, res: Response, _next: NextFunction) => {
    if (err instanceof SyntaxError && 'body' in err) {
      res.status(400).json({ error: 'ساختار درخواست ارسالی معتبر نیست.' });
      return;
    }
    res.status(500).json({ error: 'خطای داخلی سرور رخ داد.' });
  });

  return app;
}

async function startServer() {
  const app = createApp();
  const port = Number(process.env.PORT) || 3000;

  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(process.cwd(), 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  }

  app.listen(port, '0.0.0.0', () => {
    console.log(`Joghd server listening on http://0.0.0.0:${port}`);
  });
}

const isDirectRun =
  process.argv[1] &&
  path.resolve(process.argv[1]) === path.resolve(new URL(import.meta.url).pathname);

if (isDirectRun) {
  startServer();
}
