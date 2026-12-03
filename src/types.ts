export type PaymentMethod = 'card' | 'cash' | 'online';

export type ExpenseType = 'regular' | 'recurring';

export type TabPage = 'home' | 'categories' | 'activity' | 'profile';

export type HomeMoodState =
  | 'no-expenses'
  | 'settled'
  | 'healthy'
  | 'warning'
  | 'overbudget';

export type CategoryTone = 'purple' | 'rose' | 'sky' | 'slate' | 'amber' | 'emerald';

export interface UserProfile {
  name: string;
  username: string;
  avatarId: number;
  card: string;
  monthlyBudget: number;
  pushEnabled: boolean;
}

export interface Category {
  id: string;
  name: string;
  emoji: string;
  tone: CategoryTone;
  monthlyBudget: number;
  description?: string;
  createdAt: string;
}

export interface Expense {
  id: string;
  categoryId: string;
  monthKey: string; // e.g. '1405-09'
  title: string;
  amount: number;
  paymentMethod: PaymentMethod;
  expenseType: ExpenseType;
  note?: string;
  dayOfMonth: number; // 1..31
  createdAt: string;
}

export type ActivityIconType = 'expense' | 'category' | 'budget' | 'delete';

export interface ActivityItem {
  id: string;
  icon: ActivityIconType;
  summary: string;
  detail: string;
  financialLabel?: string;
  status?: 'debt' | 'credit' | 'neutral';
  categoryId?: string;
  expenseId?: string;
  monthKey: string;
  createdAt: string;
}

export interface BankInfo {
  name: string;
  shortName: string;
  color: string;
  bg: string;
}

export interface CategorySummary {
  category: Category;
  spent: number;
  budget: number;
  remaining: number;
  percentUsed: number;
  count: number;
  status: 'empty' | 'good' | 'near' | 'over';
}

export interface MonthSummary {
  monthKey: string;
  totalSpent: number;
  totalBudget: number;
  remaining: number;
  percentUsed: number;
  expenseCount: number;
  recurringTotal: number;
  dailyAverage: number;
  mood: HomeMoodState;
  categorySummaries: CategorySummary[];
  overBudgetCategories: CategorySummary[];
  nearLimitCategories: CategorySummary[];
  paymentBreakdown: Record<PaymentMethod, number>;
}

export interface WorkspaceState {
  profile: UserProfile;
  activeMonth: string;
  dismissedReminderIds: string[];
  categories: Category[];
  expenses: Expense[];
  activities: ActivityItem[];
}
