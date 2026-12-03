import type {
  CategoryTone,
  ExpenseType,
  PaymentMethod,
  UserProfile,
  WorkspaceState,
} from '../types';

export class ApiError extends Error {
  readonly status: number;
  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

async function requestJson<T>(
  path: string,
  options: {
    method?: string;
    token?: string | null;
    body?: unknown;
  } = {}
): Promise<T> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
  };
  if (options.token) {
    headers.Authorization = `Bearer ${options.token}`;
  }

  const res = await fetch(path, {
    method: options.method ?? 'GET',
    headers,
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
  });

  const data = (await res.json().catch(() => ({}))) as { error?: string } & T;
  if (!res.ok) {
    throw new ApiError(data.error || 'خطا در ارتباط با سرور.', res.status);
  }
  return data;
}

export const api = {
  register(payload: { username: string; password: string; displayName: string }) {
    return requestJson<{ token: string; workspace: WorkspaceState }>('/api/auth/register', {
      method: 'POST',
      body: payload,
    });
  },

  login(payload: { username: string; password: string }) {
    return requestJson<{ token: string; workspace: WorkspaceState }>('/api/auth/login', {
      method: 'POST',
      body: payload,
    });
  },

  logout(token: string) {
    return requestJson<{ ok: boolean }>('/api/auth/logout', {
      method: 'POST',
      token,
    });
  },

  changePassword(token: string, payload: { currentPassword: string; newPassword: string }) {
    return requestJson<{ ok: boolean }>('/api/auth/change-password', {
      method: 'POST',
      token,
      body: payload,
    });
  },

  setActiveMonth(token: string, activeMonth: string) {
    return requestJson<{ workspace: WorkspaceState }>('/api/me/month', {
      method: 'PUT',
      token,
      body: { activeMonth },
    });
  },

  updateProfile(token: string, profile: UserProfile) {
    return requestJson<{ workspace: WorkspaceState }>('/api/me/profile', {
      method: 'PUT',
      token,
      body: profile,
    });
  },

  createCategory(
    token: string,
    payload: {
      name: string;
      emoji: string;
      tone: CategoryTone;
      monthlyBudget: number;
      description: string;
    }
  ) {
    return requestJson<{ workspace: WorkspaceState }>('/api/me/categories', {
      method: 'POST',
      token,
      body: payload,
    });
  },

  updateCategory(
    token: string,
    id: string,
    payload: {
      name: string;
      emoji: string;
      tone: CategoryTone;
      monthlyBudget: number;
      description: string;
    }
  ) {
    return requestJson<{ workspace: WorkspaceState }>(`/api/me/categories/${encodeURIComponent(id)}`, {
      method: 'PUT',
      token,
      body: payload,
    });
  },

  deleteCategory(token: string, id: string) {
    return requestJson<{ workspace: WorkspaceState }>(`/api/me/categories/${encodeURIComponent(id)}`, {
      method: 'DELETE',
      token,
    });
  },

  createExpense(
    token: string,
    payload: {
      categoryId: string;
      monthKey: string;
      title: string;
      amount: number;
      paymentMethod: PaymentMethod;
      expenseType: ExpenseType;
      note: string;
      dayOfMonth: number;
    }
  ) {
    return requestJson<{ workspace: WorkspaceState }>('/api/me/expenses', {
      method: 'POST',
      token,
      body: payload,
    });
  },

  updateExpense(
    token: string,
    id: string,
    payload: {
      categoryId: string;
      title: string;
      amount: number;
      paymentMethod: PaymentMethod;
      expenseType: ExpenseType;
      note: string;
      dayOfMonth: number;
    }
  ) {
    return requestJson<{ workspace: WorkspaceState }>(`/api/me/expenses/${encodeURIComponent(id)}`, {
      method: 'PUT',
      token,
      body: payload,
    });
  },

  deleteExpense(token: string, id: string) {
    return requestJson<{ workspace: WorkspaceState }>(`/api/me/expenses/${encodeURIComponent(id)}`, {
      method: 'DELETE',
      token,
    });
  },

  copyRecurringExpenses(token: string, sourceMonth: string, targetMonth: string) {
    return requestJson<{ copiedCount: number; workspace: WorkspaceState }>(
      '/api/me/expenses/copy-recurring',
      {
        method: 'POST',
        token,
        body: { sourceMonth, targetMonth },
      }
    );
  },

  dismissReminder(token: string, reminderId: string) {
    return requestJson<{ workspace: WorkspaceState }>('/api/me/reminders/dismiss', {
      method: 'POST',
      token,
      body: { reminderId },
    });
  },

  importBackup(
    token: string,
    payload: { categories: unknown[]; expenses: unknown[]; monthlyBudget?: number }
  ) {
    return requestJson<{ workspace: WorkspaceState }>('/api/me/import', {
      method: 'POST',
      token,
      body: payload,
    });
  },

  clearAllData(token: string) {
    return requestJson<{ workspace: WorkspaceState }>('/api/me/data', {
      method: 'DELETE',
      token,
    });
  },
};
