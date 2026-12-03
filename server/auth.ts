import crypto from 'node:crypto';

const SESSION_SECRET =
  process.env.SESSION_SECRET && process.env.SESSION_SECRET.length >= 16
    ? process.env.SESSION_SECRET
    : crypto.randomBytes(32).toString('hex');

const TOKEN_TTL_MS = 7 * 24 * 60 * 60 * 1000; // 7 days

export interface PasswordHashRecord {
  salt: string;
  hash: string;
}

export function normalizeUsername(raw: string): string {
  return raw.trim().toLowerCase();
}

export function validateUsername(raw: string): { ok: boolean; normalized: string; error?: string } {
  const normalized = normalizeUsername(raw);
  if (normalized.length < 3 || normalized.length > 30) {
    return {
      ok: false,
      normalized,
      error: 'نام کاربری باید بین ۳ تا ۳۰ کاراکتر باشد.',
    };
  }
  if (!/^[a-z0-9._-]+$/.test(normalized)) {
    return {
      ok: false,
      normalized,
      error: 'نام کاربری فقط می‌تواند شامل حروف انگلیسی، عدد، نقطه، خط تیره یا زیرخط باشد.',
    };
  }
  return { ok: true, normalized };
}

export function validatePassword(raw: string): { ok: boolean; error?: string } {
  if (typeof raw !== 'string' || raw.length < 6) {
    return { ok: false, error: 'رمز عبور باید حداقل ۶ کاراکتر باشد.' };
  }
  if (raw.length > 128) {
    return { ok: false, error: 'رمز عبور نباید بیشتر از ۱۲۸ کاراکتر باشد.' };
  }
  return { ok: true };
}

export function hashPassword(password: string): PasswordHashRecord {
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(password, salt, 64).toString('hex');
  return { salt, hash: derived };
}

export function verifyPassword(password: string, record: PasswordHashRecord): boolean {
  try {
    const expected = Buffer.from(record.hash, 'hex');
    const actual = crypto.scryptSync(password, record.salt, 64);
    if (expected.length !== actual.length) return false;
    return crypto.timingSafeEqual(expected, actual);
  } catch {
    return false;
  }
}

export function createSessionToken(userId: string, sessionId: string): string {
  const exp = Date.now() + TOKEN_TTL_MS;
  const payload = Buffer.from(JSON.stringify({ uid: userId, sid: sessionId, exp })).toString(
    'base64url'
  );
  const sig = crypto
    .createHmac('sha256', SESSION_SECRET)
    .update(payload)
    .digest('base64url');
  return `${payload}.${sig}`;
}

export function verifySessionToken(
  token: string
): { uid: string; sid: string; exp: number } | null {
  if (!token || typeof token !== 'string') return null;
  const parts = token.split('.');
  if (parts.length !== 2) return null;
  const [payload, sig] = parts;
  const expectedSig = crypto
    .createHmac('sha256', SESSION_SECRET)
    .update(payload)
    .digest('base64url');
  const sigBuf = Buffer.from(sig);
  const expectedBuf = Buffer.from(expectedSig);
  if (sigBuf.length !== expectedBuf.length || !crypto.timingSafeEqual(sigBuf, expectedBuf)) {
    return null;
  }
  try {
    const decoded = JSON.parse(Buffer.from(payload, 'base64url').toString('utf8')) as {
      uid?: string;
      sid?: string;
      exp?: number;
    };
    if (!decoded.uid || !decoded.sid || typeof decoded.exp !== 'number') return null;
    if (decoded.exp < Date.now()) return null;
    return { uid: decoded.uid, sid: decoded.sid, exp: decoded.exp };
  } catch {
    return null;
  }
}
