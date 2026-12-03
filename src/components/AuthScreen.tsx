import { useState, type FormEvent } from 'react';
import { Eye, EyeOff, X } from 'lucide-react';
import type { WorkspaceState } from '../types';
import { OWL_ASSETS } from '../data/seed';
import { api, ApiError } from '../utils/api';
import { getPasswordStrength } from '../utils/finance';
import { OwlMascotImage } from './OwlAvatar';

interface AuthScreenProps {
  onAuthenticated: (token: string, workspace: WorkspaceState, isNewAccount: boolean) => void;
}

type AuthMode = 'login' | 'signup';
type LegalDoc = 'terms' | 'privacy' | null;

export function AuthScreen({ onAuthenticated }: AuthScreenProps) {
  const [mode, setMode] = useState<AuthMode>('signup');
  const [displayName, setDisplayName] = useState('');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [legalDoc, setLegalDoc] = useState<LegalDoc>(null);

  const strength = getPasswordStrength(password);

  const switchMode = (next: AuthMode) => {
    setMode(next);
    setError('');
    setPassword('');
    setConfirmPassword('');
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (busy) return;

    const cleanUser = username.trim();

    if (mode === 'signup') {
      if (displayName.trim().length < 2) {
        setError('لطفاً نام نمایشی خودت رو (حداقل ۲ حرف) وارد کن.');
        return;
      }
      if (!/^[a-zA-Z0-9._-]{3,30}$/.test(cleanUser)) {
        setError('نام کاربری باید ۳ تا ۳۰ کاراکتر انگلیسی، عدد، نقطه یا خط تیره باشد.');
        return;
      }
      if (password.length < 6) {
        setError('رمز عبور باید حداقل ۶ کاراکتر باشد.');
        return;
      }
      if (password !== confirmPassword) {
        setError('رمز عبور و تکرار آن یکسان نیستند.');
        return;
      }
    } else {
      if (!cleanUser || !password) {
        setError('نام کاربری و رمز عبور را وارد کن.');
        return;
      }
    }

    setBusy(true);
    setError('');
    try {
      if (mode === 'signup') {
        const res = await api.register({
          username: cleanUser,
          password,
          displayName: displayName.trim(),
        });
        onAuthenticated(res.token, res.workspace, true);
      } else {
        const res = await api.login({
          username: cleanUser,
          password,
        });
        onAuthenticated(res.token, res.workspace, false);
      }
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError('ارتباط با سرور برقرار نشد؛ دوباره تلاش کن.');
      }
    } finally {
      setBusy(false);
    }
  };

  return (
    <main className="min-h-dvh w-full bg-[#F4F5FA] flex items-center justify-center px-4 py-6 text-[#1B2A4E]">
      <section
        aria-label="ورود یا ثبت‌نام در جغد"
        className="w-full max-w-[420px] rounded-[32px] bg-white px-5 py-6 shadow-[0_6px_24px_rgba(27,42,78,0.06)] text-right"
      >
        {/* Segmented tablist matching magasapp.ir */}
        <div
          role="tablist"
          aria-label="ورود یا ثبت‌نام"
          className="grid grid-cols-2 rounded-[20px] bg-[#ECEEF5] p-1.5 mb-6"
        >
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'login'}
            onClick={() => switchMode('login')}
            className={`min-h-[44px] rounded-[15px] text-sm font-extrabold transition-all ${
              mode === 'login'
                ? 'bg-white text-[#1B2A4E] shadow-[0_1px_3px_rgba(27,42,78,0.12)]'
                : 'text-[#646B84] hover:text-[#1B2A4E]'
            }`}
          >
            ورود
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'signup'}
            onClick={() => switchMode('signup')}
            className={`min-h-[44px] rounded-[15px] text-sm font-extrabold transition-all ${
              mode === 'signup'
                ? 'bg-white text-[#1B2A4E] shadow-[0_1px_3px_rgba(27,42,78,0.12)]'
                : 'text-[#646B84] hover:text-[#1B2A4E]'
            }`}
          >
            ثبت‌نام
          </button>
        </div>

        {/* Heading & Clay Owl */}
        <div className="flex items-center justify-between gap-3 mb-2">
          <div>
            <h1 className="text-[24px] font-extrabold leading-snug text-[#1B2A4E]">
              {mode === 'signup' ? 'به جغد خوش اومدی' : 'برگشتت مبارک!'}
            </h1>
            <p className="mt-1.5 text-[13px] leading-relaxed text-[#646B84]">
              {mode === 'signup'
                ? 'حساب شخصی خودت رو بساز تا مخارج ماهانه‌ت همیشه مرتب و امن بمونه.'
                : 'نام کاربری و رمز عبورت رو بزن تا وارد حساب دخل‌وخرجت بشی.'}
            </p>
          </div>
          <div className="w-16 h-16 rounded-2xl bg-[#E7E2FF] shrink-0 overflow-hidden flex items-center justify-center">
            <OwlMascotImage
              src={OWL_ASSETS.splash}
              alt="جغد"
              blend="lavender"
              className="w-16 h-16"
            />
          </div>
        </div>

        <form onSubmit={handleSubmit} className="mt-5 space-y-3.5" noValidate>
          {mode === 'signup' && (
            <div>
              <label
                htmlFor="auth-display-name"
                className="block text-[14px] font-bold text-[#1B2A4E] mb-1.5"
              >
                نام نمایشی
              </label>
              <input
                id="auth-display-name"
                type="text"
                autoComplete="name"
                maxLength={60}
                value={displayName}
                onChange={(e) => {
                  setDisplayName(e.target.value);
                  if (error) setError('');
                }}
                placeholder="مثلاً علی یا سارا"
                className="w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-4 text-[15px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none transition-colors"
              />
            </div>
          )}

          <div>
            <label
              htmlFor="auth-username"
              className="block text-[14px] font-bold text-[#1B2A4E] mb-1.5"
            >
              نام کاربری
            </label>
            <input
              id="auth-username"
              type="text"
              dir="ltr"
              autoComplete="username"
              autoCapitalize="none"
              autoCorrect="off"
              maxLength={30}
              value={username}
              onChange={(e) => {
                setUsername(e.target.value);
                if (error) setError('');
              }}
              placeholder="username"
              className="w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-4 text-left text-[15px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none transition-colors"
            />
          </div>

          <div>
            <label
              htmlFor="auth-password"
              className="block text-[14px] font-bold text-[#1B2A4E] mb-1.5"
            >
              رمز عبور
            </label>
            <div className="relative">
              <input
                id="auth-password"
                type={showPassword ? 'text' : 'password'}
                dir="ltr"
                autoComplete={mode === 'signup' ? 'new-password' : 'current-password'}
                maxLength={128}
                value={password}
                onChange={(e) => {
                  setPassword(e.target.value);
                  if (error) setError('');
                }}
                placeholder="••••••••"
                className="w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] pl-4 pr-12 text-left text-[15px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none transition-colors"
              />
              <button
                type="button"
                onClick={() => setShowPassword((v) => !v)}
                aria-label={showPassword ? 'مخفی کردن رمز عبور' : 'نمایش رمز عبور'}
                className="absolute right-1.5 top-1/2 -translate-y-1/2 w-10 h-10 rounded-xl flex items-center justify-center text-[#646B84] hover:text-[#1B2A4E]"
              >
                {showPassword ? <EyeOff className="w-5 h-5" /> : <Eye className="w-5 h-5" />}
              </button>
            </div>

            {mode === 'signup' && password.length > 0 && (
              <div className="mt-2 flex items-center gap-2">
                <div className="grid grid-cols-3 gap-1 flex-1">
                  {[1, 2, 3].map((idx) => (
                    <span
                      key={idx}
                      className="h-1.5 rounded-full transition-colors"
                      style={{
                        backgroundColor: strength.level >= idx ? strength.color : '#E6E9F2',
                      }}
                    />
                  ))}
                </div>
                <span
                  className="text-[11px] font-bold shrink-0"
                  style={{ color: strength.color }}
                >
                  امنیت: {strength.label}
                </span>
              </div>
            )}
          </div>

          {mode === 'signup' && (
            <div>
              <label
                htmlFor="auth-confirm-password"
                className="block text-[14px] font-bold text-[#1B2A4E] mb-1.5"
              >
                تکرار رمز عبور
              </label>
              <input
                id="auth-confirm-password"
                type={showPassword ? 'text' : 'password'}
                dir="ltr"
                autoComplete="new-password"
                maxLength={128}
                value={confirmPassword}
                onChange={(e) => {
                  setConfirmPassword(e.target.value);
                  if (error) setError('');
                }}
                placeholder="••••••••"
                className="w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-4 text-left text-[15px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:bg-white focus:outline-none transition-colors"
              />
            </div>
          )}

          {error && (
            <p role="alert" className="text-[13px] font-bold text-[#C4323A] leading-relaxed">
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={busy}
            className="w-full min-h-[54px] rounded-[18px] bg-[#5B3DF5] hover:bg-[#4A2FB8] active:scale-[0.99] text-white text-[16px] font-extrabold transition-all mt-1"
          >
            {busy
              ? mode === 'signup'
                ? 'در حال ساخت حساب…'
                : 'در حال ورود…'
              : mode === 'signup'
              ? 'ساخت حساب کاربری'
              : 'ورود به حساب'}
          </button>
        </form>

        {/* Switch mode link */}
        <div className="mt-5 text-center text-[13px] text-[#646B84]">
          {mode === 'signup' ? (
            <>
              قبلاً حساب ساختی؟{' '}
              <button
                type="button"
                onClick={() => switchMode('login')}
                className="font-bold text-[#5B3FD6] hover:underline"
              >
                ورود به حساب
              </button>
            </>
          ) : (
            <>
              هنوز حساب نداری؟{' '}
              <button
                type="button"
                onClick={() => switchMode('signup')}
                className="font-bold text-[#5B3FD6] hover:underline"
              >
                ساخت حساب جدید
              </button>
            </>
          )}
        </div>

        {/* Legal links */}
        <p className="mt-4 text-center text-[11px] leading-relaxed text-[#646B84]">
          با ورودت{' '}
          <button
            type="button"
            onClick={() => setLegalDoc('terms')}
            className="font-bold text-[#1B2A4E] underline underline-offset-2 hover:text-[#5B3FD6]"
          >
            قوانین
          </button>{' '}
          و{' '}
          <button
            type="button"
            onClick={() => setLegalDoc('privacy')}
            className="font-bold text-[#1B2A4E] underline underline-offset-2 hover:text-[#5B3FD6]"
          >
            حریم خصوصی
          </button>{' '}
          جغد رو می‌پذیری. مبارکه!
        </p>
      </section>

      {legalDoc && (
        <div
          className="fixed inset-0 z-50 bg-[#1B2A4E]/45 backdrop-blur-xs flex items-end sm:items-center justify-center p-3"
          role="dialog"
          aria-modal="true"
          aria-label={legalDoc === 'terms' ? 'قوانین استفاده از جغد' : 'حریم خصوصی جغد'}
        >
          <div className="w-full max-w-[440px] rounded-[28px] bg-white p-5 text-right shadow-xl">
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-[19px] font-extrabold text-[#1B2A4E]">
                {legalDoc === 'terms' ? 'قوانین استفاده از جغد' : 'حریم خصوصی جغد'}
              </h2>
              <button
                type="button"
                onClick={() => setLegalDoc(null)}
                aria-label="بستن"
                className="w-11 h-11 rounded-full bg-[#F4F5FA] hover:bg-[#ECEEF5] flex items-center justify-center text-[#1B2A4E]"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <p className="text-[13px] leading-7 text-[#454C66]">
              {legalDoc === 'terms'
                ? 'جغد یک ابزار شخصی برای مدیریت مخارج ماهانه، بودجه‌بندی و ثبت هزینه‌های روزمره است. تمام اطلاعات ثبت‌شده مختص حساب کاربری شماست و هر زمان می‌توانید از آن‌ها پشتیبان بگیرید یا پاک کنید.'
                : 'رمز عبور شما به‌صورت رمزنگاری‌شده ذخیره می‌شود و داده‌های مالی هر کاربر کاملاً ایزوله و فقط با نشست معتبر همان کاربر در دسترس است.'}
            </p>
            <button
              type="button"
              onClick={() => setLegalDoc(null)}
              className="mt-5 w-full min-h-[48px] rounded-[16px] bg-[#5B3FD6] text-white font-bold text-[14px]"
            >
              متوجه شدم
            </button>
          </div>
        </div>
      )}
    </main>
  );
}
