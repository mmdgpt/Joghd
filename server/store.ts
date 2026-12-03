import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import type {
  ActivityItem,
  Category,
  Expense,
  UserProfile,
} from '../src/types';
import {
  hashPassword,
  normalizeUsername,
  verifyPassword,
  type PasswordHashRecord,
} from './auth';

export interface StoredUserRecord {
  id: string;
  username: string;
  password: PasswordHashRecord;
  createdAt: string;
}

export interface UserWorkspaceData {
  profile: UserProfile;
  activeMonth: string;
  dismissedReminderIds: string[];
  categories: Category[];
  expenses: Expense[];
  activities: ActivityItem[];
}

interface PersistedDatabase {
  users: Record<string, StoredUserRecord>; // keyed by normalized username
  userIds: Record<string, string>; // userId -> normalized username
  sessions: Record<string, { userId: string; createdAt: string }>; // sessionId -> info
  workspaces: Record<string, UserWorkspaceData>; // userId -> workspace
}

const EMPTY_DB: PersistedDatabase = {
  users: {},
  userIds: {},
  sessions: {},
  workspaces: {},
};

export function getCurrentJalaliMonthKey(date = new Date()): string {
  try {
    const parts = new Intl.DateTimeFormat('en-u-ca-persian', {
      year: 'numeric',
      month: '2-digit',
    }).formatToParts(date);
    const year = parts.find((p) => p.type === 'year')?.value ?? '1405';
    const month = parts.find((p) => p.type === 'month')?.value ?? '09';
    return `${year}-${month.padStart(2, '0')}`;
  } catch {
    return '1405-09';
  }
}

export function createEmptyWorkspace(username: string, displayName: string): UserWorkspaceData {
  return {
    profile: {
      name: displayName.trim(),
      username,
      avatarId: 1,
      card: '',
      monthlyBudget: 0,
      pushEnabled: true,
    },
    activeMonth: getCurrentJalaliMonthKey(),
    dismissedReminderIds: [],
    categories: [],
    expenses: [],
    activities: [],
  };
}

export class JoghdStore {
  private readonly filePath: string;
  private db: PersistedDatabase;

  constructor(customFilePath?: string) {
    const dataDir = path.resolve(process.cwd(), 'data');
    this.filePath = customFilePath
      ? path.resolve(customFilePath)
      : path.join(dataDir, 'joghd-store.json');
    this.db = this.load();
  }

  private load(): PersistedDatabase {
    try {
      if (fs.existsSync(this.filePath)) {
        const raw = fs.readFileSync(this.filePath, 'utf8');
        const parsed = JSON.parse(raw) as Partial<PersistedDatabase>;
        return {
          users: parsed.users ?? {},
          userIds: parsed.userIds ?? {},
          sessions: parsed.sessions ?? {},
          workspaces: parsed.workspaces ?? {},
        };
      }
    } catch {
      // Start clean if file is corrupt or unreadable
    }
    return structuredClone(EMPTY_DB);
  }

  private persist(): void {
    const dir = path.dirname(this.filePath);
    fs.mkdirSync(dir, { recursive: true });
    const tmp = `${this.filePath}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(this.db, null, 2), 'utf8');
    fs.renameSync(tmp, this.filePath);
  }

  registerUser(
    rawUsername: string,
    password: string,
    displayName: string
  ): { user: StoredUserRecord; workspace: UserWorkspaceData; sessionId: string } {
    const username = normalizeUsername(rawUsername);
    if (this.db.users[username]) {
      throw new Error('USERNAME_EXISTS');
    }

    const userId = `usr_${crypto.randomUUID()}`;
    const user: StoredUserRecord = {
      id: userId,
      username,
      password: hashPassword(password),
      createdAt: new Date().toISOString(),
    };
    const workspace = createEmptyWorkspace(username, displayName);
    const sessionId = `ses_${crypto.randomUUID()}`;

    this.db.users[username] = user;
    this.db.userIds[userId] = username;
    this.db.workspaces[userId] = workspace;
    this.db.sessions[sessionId] = { userId, createdAt: new Date().toISOString() };
    this.persist();

    return { user, workspace: structuredClone(workspace), sessionId };
  }

  authenticateUser(
    rawUsername: string,
    password: string
  ): { user: StoredUserRecord; workspace: UserWorkspaceData; sessionId: string } | null {
    const username = normalizeUsername(rawUsername);
    const user = this.db.users[username];
    if (!user) return null;
    if (!verifyPassword(password, user.password)) return null;

    const sessionId = `ses_${crypto.randomUUID()}`;
    this.db.sessions[sessionId] = { userId: user.id, createdAt: new Date().toISOString() };
    this.persist();

    const workspace =
      this.db.workspaces[user.id] ?? createEmptyWorkspace(user.username, user.username);
    this.db.workspaces[user.id] = workspace;

    return { user, workspace: structuredClone(workspace), sessionId };
  }

  isSessionValid(sessionId: string, userId: string): boolean {
    const session = this.db.sessions[sessionId];
    return !!session && session.userId === userId && !!this.db.userIds[userId];
  }

  revokeSession(sessionId: string): void {
    if (this.db.sessions[sessionId]) {
      delete this.db.sessions[sessionId];
      this.persist();
    }
  }

  changePassword(userId: string, currentPassword: string, newPassword: string): boolean {
    const username = this.db.userIds[userId];
    if (!username) return false;
    const user = this.db.users[username];
    if (!user) return false;
    if (!verifyPassword(currentPassword, user.password)) return false;

    user.password = hashPassword(newPassword);
    this.persist();
    return true;
  }

  getWorkspace(userId: string): UserWorkspaceData | null {
    const ws = this.db.workspaces[userId];
    return ws ? structuredClone(ws) : null;
  }

  updateWorkspace(
    userId: string,
    updater: (current: UserWorkspaceData) => UserWorkspaceData
  ): UserWorkspaceData | null {
    const current = this.db.workspaces[userId];
    if (!current) return null;
    const updated = updater(structuredClone(current));
    this.db.workspaces[userId] = updated;
    this.persist();
    return structuredClone(updated);
  }
}
