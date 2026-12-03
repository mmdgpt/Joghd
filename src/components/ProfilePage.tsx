import { useRef, useState, type ChangeEvent, type FormEvent } from 'react';
import {
  Bell,
  Check,
  Copy,
  CreditCard,
  Download,
  KeyRound,
  LogOut,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import type { UserProfile } from '../types';
import { OWL_AVATARS } from '../data/seed';
import {
  detectIranBank,
  formatCardNumber,
  formatToman,
  isValidLuhnCard,
  normalizeCardNumber,
  parseAmountInput,
  toPersianDigits,
} from '../utils/finance';
import { OwlAvatar } from './OwlAvatar';

interface ProfilePageProps {
  profile: UserProfile;
  onSaveProfile: (updated: UserProfile) => Promise<void>;
  onChangePassword: (currentPassword: string, newPassword: string) => Promise<boolean>;
  onOpenPushIntro: () => void;
  onExportBackup: () => void;
  onImportBackup: (fileContent: string) => Promise<void>;
  onClearAllData: () => Promise<void>;
  onLogout: () => void;
  onToast: (message: string, isError?: boolean) => void;
}

export function ProfilePage({
  profile,
  onSaveProfile,
  onChangePassword,
  onOpenPushIntro,
  onExportBackup,
  onImportBackup,
  onClearAllData,
  onLogout,
  onToast,
}: ProfilePageProps) {
  const [name, setName] = useState(profile.name);
  const [avatarId, setAvatarId] = useState(profile.avatarId);
  const [monthlyBudgetText, setMonthlyBudgetText] = useState(
    profile.monthlyBudget > 0 ? toPersianDigits(profile.monthlyBudget) : ''
  );
  const [cardInput, setCardInput] = useState(
    profile.card ? formatCardNumber(profile.card, true) : ''
  );
  const [pushEnabled, setPushEnabled] = useState(profile.pushEnabled);
  const [savingProfile, setSavingProfile] = useState(false);
  const [copiedCard, setCopiedCard] = useState(false);

  // Change password state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmNewPassword, setConfirmNewPassword] = useState('');
  const [passwordError, setPasswordError] = useState('');
  const [changingPassword, setChangingPassword] = useState(false);

  // Clear data confirmation
  const [confirmClear, setConfirmClear] = useState(false);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const normalizedCard = normalizeCardNumber(cardInput);
  const detectedBank = detectIranBank(normalizedCard);
  const savedBank = detectIranBank(profile.card);
  const cardInvalid =
    normalizedCard.length === 16 && !isValidLuhnCard(normalizedCard);
  const cardIncomplete = normalizedCard.length > 0 && normalizedCard.length < 16;

  const parsedBudget = monthlyBudgetText.trim() ? parseAmountInput(monthlyBudgetText) : 0;
  const budgetInvalid = Number.isNaN(parsedBudget) || parsedBudget < 0;

  const canSave =
    !savingProfile &&
    name.trim().length > 0 &&
    !cardInvalid &&
    !cardIncomplete &&
    !budgetInvalid;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!canSave) return;
    setSavingProfile(true);
    try {
      await onSaveProfile({
        ...profile,
        name: name.trim(),
        avatarId,
        monthlyBudget: parsedBudget,
        card: normalizedCard,
        pushEnabled,
      });
    } finally {
      setSavingProfile(false);
    }
  };

  const handlePasswordSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (changingPassword) return;
    if (!currentPassword) {
      setPasswordError('رمز عبور فعلی را وارد کن.');
      return;
    }
    if (newPassword.length < 6) {
      setPasswordError('رمز عبور جدید باید حداقل ۶ کاراکتر باشد.');
      return;
    }
    if (newPassword !== confirmNewPassword) {
      setPasswordError('رمز عبور جدید و تکرار آن یکسان نیستند.');
      return;
    }
    setPasswordError('');
    setChangingPassword(true);
    try {
      const ok = await onChangePassword(currentPassword, newPassword);
      if (ok) {
        setCurrentPassword('');
        setNewPassword('');
        setConfirmNewPassword('');
      }
    } finally {
      setChangingPassword(false);
    }
  };

  const handleCopyCard = async () => {
    if (!profile.card) return;
    try {
      await navigator.clipboard.writeText(profile.card);
      setCopiedCard(true);
      onToast('شماره کارت کپی شد.');
      setTimeout(() => setCopiedCard(false), 2000);
    } catch {
      onToast('کپی شماره کارت انجام نشد.', true);
    }
  };

  const handleFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      const text = await file.text();
      await onImportBackup(text);
    } catch {
      onToast('خواندن فایل پشتیبان ناموفق بود.', true);
    }
  };

  return (
    <div className="w-full max-w-[768px] mx-auto px-4 pt-5 pb-32">
      <header className="min-h-[56px] flex items-center justify-between mb-5">
        <h1 className="text-[26px] font-extrabold text-[#1B2A4E]">پروفایل</h1>
      </header>

      {/* Card 1: Identity */}
      <section className="rounded-[28px] bg-white px-[18px] py-[19px] mb-3.5 flex items-center gap-4 shadow-[0_1px_3px_rgba(27,42,78,0.06)]">
        <OwlAvatar avatarId={avatarId} size="xl" />
        <div className="min-w-0">
          <h2 className="text-[22px] font-extrabold text-[#1B2A4E] truncate">
            {profile.name}
          </h2>
          <span
            dir="ltr"
            className="inline-block text-[13px] font-semibold text-[#646B84] mt-0.5"
          >
            @{profile.username}
          </span>
        </div>
      </section>

      {/* Card 2: 9 Owl Avatars */}
      <section className="rounded-[28px] bg-white px-[18px] py-[19px] mb-3.5 shadow-[0_1px_3px_rgba(27,42,78,0.06)]">
        <h2 className="text-[19px] font-extrabold text-[#1B2A4E] mb-1">آواتار</h2>
        <p className="text-[13px] text-[#646B84] mb-4">
          یه آواتار جغدی انتخاب کن تا در صفحه اصلی و رسید ماهانه باهاش دیده بشی.
        </p>

        <div className="grid grid-cols-3 gap-2.5 max-w-[268px] mx-auto">
          {OWL_AVATARS.map((item) => {
            const active = avatarId === item.id;
            return (
              <button
                key={item.id}
                type="button"
                aria-pressed={active}
                aria-label={`آواتار ${toPersianDigits(item.id)} (${item.label})`}
                onClick={() => setAvatarId(item.id)}
                className={`aspect-square rounded-[20px] p-2 flex items-center justify-center transition-all ${
                  active
                    ? 'bg-[#EEE9FF] border-2 border-[#1B2A4E]'
                    : 'bg-[#F4F5FA] border-2 border-transparent hover:bg-[#ECEEF5]'
                }`}
              >
                <OwlAvatar avatarId={item.id} size="lg" />
              </button>
            );
          })}
        </div>
      </section>

      {/* Card 3: Profile fields + monthly budget + bank card + push switch */}
      <form
        onSubmit={handleSubmit}
        className="rounded-[28px] bg-white px-[18px] py-[19px] mb-3.5 shadow-[0_1px_3px_rgba(27,42,78,0.06)] space-y-4"
      >
        <div>
          <label
            htmlFor="profile-name"
            className="block text-[14px] font-bold text-[#1B2A4E]"
          >
            اسمی که باهاش دیده می‌شی
          </label>
          <input
            id="profile-name"
            type="text"
            maxLength={60}
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="نام تو"
            className="mt-2 w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-[15px] text-[#1B2A4E] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
          />
        </div>

        <div>
          <label
            htmlFor="profile-username"
            className="block text-[14px] font-bold text-[#1B2A4E]"
          >
            نام کاربری
          </label>
          <input
            id="profile-username"
            type="text"
            dir="ltr"
            readOnly
            aria-readonly="true"
            value={profile.username}
            className="mt-2 w-full h-[52px] rounded-[16px] border border-[#DDE1EC] bg-[#F4F5FA] px-3.5 text-left text-[15px] text-[#646B84]"
          />
        </div>

        <div>
          <label
            htmlFor="profile-budget"
            className="block text-[14px] font-bold text-[#1B2A4E]"
          >
            سقف بودجه کل ماهانه (تومان)
          </label>
          <input
            id="profile-budget"
            type="text"
            inputMode="numeric"
            dir="ltr"
            value={monthlyBudgetText}
            onChange={(e) => setMonthlyBudgetText(e.target.value)}
            placeholder="مثلاً ۱۵,۰۰۰,۰۰۰"
            aria-invalid={budgetInvalid}
            className={`mt-2 w-full h-[52px] rounded-[16px] border bg-[#F9FAFD] px-3.5 text-left tabular-nums text-[16px] font-bold text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:bg-white focus:outline-none ${
              budgetInvalid
                ? 'border-[#C4323A]'
                : 'border-[#DDE1EC] focus:border-[#5B3FD6]'
            }`}
          />
          {!budgetInvalid && parsedBudget > 0 && (
            <small className="block mt-1.5 text-[11px] text-[#646B84] tabular-nums">
              معادل {formatToman(parsedBudget)} تومان در ماه
            </small>
          )}
          {budgetInvalid && (
            <p role="alert" className="mt-1.5 text-[12px] text-[#C4323A] font-medium">
              مبلغ بودجه را با عدد صحیح وارد کن.
            </p>
          )}
        </div>

        <div>
          <label
            htmlFor="profile-card"
            className="block text-[14px] font-bold text-[#1B2A4E]"
          >
            شماره کارت بانکی <span className="font-normal text-[#646B84]">(اختیاری)</span>
          </label>
          <input
            id="profile-card"
            type="text"
            inputMode="numeric"
            dir="ltr"
            value={cardInput}
            onChange={(e) => setCardInput(formatCardNumber(e.target.value, true))}
            placeholder="۱۲۳۴ ۵۶۷۸ ۹۰۱۲ ۳۴۵۶"
            aria-invalid={cardInvalid}
            className={`mt-2 w-full h-[52px] rounded-[16px] border bg-[#F9FAFD] px-3.5 text-left tabular-nums text-[15px] tracking-wider text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:bg-white focus:outline-none ${
              cardInvalid
                ? 'border-[#C4323A]'
                : 'border-[#DDE1EC] focus:border-[#5B3FD6]'
            }`}
          />

          {normalizedCard.length >= 6 && (
            <div className="mt-2.5 rounded-[16px] bg-[#F4F5FA] px-3 py-2.5 flex items-center gap-2.5">
              <span
                className="w-9 h-9 rounded-[12px] flex items-center justify-center text-[12px] font-extrabold shrink-0"
                style={{
                  backgroundColor: detectedBank?.bg ?? '#FFFFFF',
                  color: detectedBank?.color ?? '#646B84',
                }}
              >
                {detectedBank ? detectedBank.shortName : <CreditCard className="w-4 h-4" />}
              </span>
              <div className="min-w-0">
                <strong className="block text-[13px] font-extrabold text-[#1B2A4E]">
                  {detectedBank ? detectedBank.name : 'بانک شناسایی نشد'}
                </strong>
                <small className="block text-[11px] text-[#646B84]">
                  {cardInvalid
                    ? 'ارقام شماره کارت معتبر نیست'
                    : cardIncomplete
                    ? 'شماره کارت باید ۱۶ رقم باشد'
                    : 'شماره کارت معتبر است'}
                </small>
              </div>
            </div>
          )}

          {cardInvalid && (
            <p role="alert" className="mt-1.5 text-[12px] font-medium text-[#C4323A]">
              شماره کارت معتبر نیست؛ ارقام را دوباره بررسی کن.
            </p>
          )}
        </div>

        {/* Notification Switch Card */}
        <div className="rounded-[22px] bg-[#F4F5FA] px-4 py-3 grid grid-cols-[46px_minmax(0,1fr)_60px] items-center gap-3.5">
          <span className="w-[46px] h-[46px] rounded-[16px] bg-[#EEE9FF] text-[#6845FF] flex items-center justify-center">
            <Bell className="w-6 h-6" />
          </span>
          <div className="text-right min-w-0">
            <h3 className="text-[15px] font-extrabold text-[#1B2A4E]">
              یادآور هوشمند جغد
            </h3>
            <p className="text-[12px] text-[#646B84] leading-relaxed mt-0.5">
              هشدار نزدیکی به سقف بودجه و یادآوری قبض‌ها
            </p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={pushEnabled}
            aria-label="فعال‌سازی یادآور هوشمند جغد"
            onClick={() => setPushEnabled((v) => !v)}
            className="w-[60px] min-h-[44px] flex items-center justify-center"
          >
            <span
              className={`w-full h-9 rounded-full relative transition-colors block ${
                pushEnabled ? 'bg-[#5B3FD6]' : 'bg-[#9EA4B8]'
              }`}
            >
              <span
                className={`w-7 h-7 rounded-full bg-white absolute top-1 transition-all ${
                  pushEnabled ? 'left-1' : 'left-[calc(100%-32px)]'
                }`}
              />
            </span>
          </button>
        </div>

        <button
          type="button"
          onClick={onOpenPushIntro}
          className="text-[13px] font-bold text-[#5B3FD6] underline underline-offset-4 hover:text-[#4A2FB8]"
        >
          مشاهده راهنمای یادآورهای جغد
        </button>

        <button
          type="submit"
          disabled={!canSave}
          className="w-full min-h-[54px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[15px] font-extrabold transition-colors"
        >
          {savingProfile ? 'در حال ذخیره…' : 'ذخیره تغییرات'}
        </button>
      </form>

      {/* Card 4: Saved Navy Bank Card */}
      {profile.card && (
        <section className="rounded-[28px] bg-white px-[18px] py-[19px] mb-3.5 shadow-[0_1px_3px_rgba(27,42,78,0.06)]">
          <h2 className="text-[19px] font-extrabold text-[#1B2A4E] mb-3">
            کارت ثبت‌شده
          </h2>
          <div className="rounded-[20px] bg-[#1B2A4E] text-white p-4 min-h-[108px] flex flex-col justify-between gap-4 mb-3">
            <span className="inline-flex items-center gap-2 text-[13px] text-[#C3CBE3]">
              <span
                className="w-7 h-7 rounded-full bg-white text-[11px] font-extrabold flex items-center justify-center"
                style={{ color: savedBank?.color ?? '#1B2A4E' }}
              >
                {savedBank?.shortName ?? 'بانک'}
              </span>
              {savedBank?.name ?? 'کارت بانکی'}
            </span>
            <strong
              dir="ltr"
              className="text-[19px] sm:text-[22px] font-extrabold tracking-widest tabular-nums text-left"
            >
              {formatCardNumber(profile.card, true)}
            </strong>
          </div>
          <button
            type="button"
            onClick={handleCopyCard}
            className="w-full min-h-[50px] rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[14px] font-extrabold inline-flex items-center justify-center gap-2 transition-colors"
          >
            {copiedCard ? <Check className="w-4 h-4" /> : <Copy className="w-4 h-4" />}
            {copiedCard ? 'شماره کارت کپی شد' : 'کپی شماره کارت'}
          </button>
        </section>
      )}

      {/* Card 5: Change Password */}
      <form
        onSubmit={handlePasswordSubmit}
        className="rounded-[28px] bg-white px-[18px] py-[19px] mb-3.5 shadow-[0_1px_3px_rgba(27,42,78,0.06)] space-y-3"
      >
        <div className="flex items-center gap-2">
          <KeyRound className="w-5 h-5 text-[#5B3FD6]" />
          <h2 className="text-[18px] font-extrabold text-[#1B2A4E]">تغییر رمز عبور</h2>
        </div>

        <div>
          <label htmlFor="pw-current" className="block text-[13px] font-bold text-[#1B2A4E]">
            رمز عبور فعلی
          </label>
          <input
            id="pw-current"
            type="password"
            dir="ltr"
            autoComplete="current-password"
            value={currentPassword}
            onChange={(e) => setCurrentPassword(e.target.value)}
            placeholder="••••••••"
            className="mt-1.5 w-full h-[48px] rounded-[14px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-left text-[14px] text-[#1B2A4E] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <label htmlFor="pw-new" className="block text-[13px] font-bold text-[#1B2A4E]">
              رمز عبور جدید
            </label>
            <input
              id="pw-new"
              type="password"
              dir="ltr"
              autoComplete="new-password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              placeholder="حداقل ۶ کاراکتر"
              className="mt-1.5 w-full h-[48px] rounded-[14px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-left text-[14px] text-[#1B2A4E] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
            />
          </div>
          <div>
            <label htmlFor="pw-confirm" className="block text-[13px] font-bold text-[#1B2A4E]">
              تکرار رمز جدید
            </label>
            <input
              id="pw-confirm"
              type="password"
              dir="ltr"
              autoComplete="new-password"
              value={confirmNewPassword}
              onChange={(e) => setConfirmNewPassword(e.target.value)}
              placeholder="••••••••"
              className="mt-1.5 w-full h-[48px] rounded-[14px] border border-[#DDE1EC] bg-[#F9FAFD] px-3.5 text-left text-[14px] text-[#1B2A4E] focus:border-[#5B3FD6] focus:bg-white focus:outline-none"
            />
          </div>
        </div>

        {passwordError && (
          <p role="alert" className="text-[12px] font-bold text-[#C4323A]">
            {passwordError}
          </p>
        )}

        <button
          type="submit"
          disabled={changingPassword || !currentPassword || !newPassword}
          className="w-full min-h-[48px] rounded-[16px] border border-[#DDE1EC] bg-white hover:bg-[#F9FAFD] text-[#1B2A4E] text-[14px] font-bold transition-colors"
        >
          {changingPassword ? 'در حال تغییر رمز…' : 'به‌روزرسانی رمز عبور'}
        </button>
      </form>

      {/* Card 6: Backup, Import, Clear & Logout */}
      <section className="rounded-[28px] bg-white px-[18px] py-[19px] shadow-[0_1px_3px_rgba(27,42,78,0.06)] space-y-2.5">
        <h2 className="text-[18px] font-extrabold text-[#1B2A4E] mb-1">
          پشتیبان‌گیری و حساب کاربری
        </h2>

        <button
          type="button"
          onClick={onExportBackup}
          className="w-full min-h-[48px] rounded-[16px] border border-[#DDE1EC] bg-white hover:bg-[#F9FAFD] text-[#1B2A4E] text-[14px] font-bold inline-flex items-center justify-center gap-2 transition-colors"
        >
          <Download className="w-4 h-4 text-[#5B3FD6]" />
          دانلود فایل پشتیبان (JSON)
        </button>

        <input
          ref={fileInputRef}
          type="file"
          accept="application/json"
          onChange={handleFileChange}
          className="hidden"
          aria-hidden="true"
        />
        <button
          type="button"
          onClick={() => fileInputRef.current?.click()}
          className="w-full min-h-[48px] rounded-[16px] border border-[#DDE1EC] bg-white hover:bg-[#F9FAFD] text-[#1B2A4E] text-[14px] font-bold inline-flex items-center justify-center gap-2 transition-colors"
        >
          <Upload className="w-4 h-4 text-[#5B3FD6]" />
          بازیابی از فایل پشتیبان (JSON)
        </button>

        <button
          type="button"
          onClick={() => setConfirmClear(true)}
          className="w-full min-h-[48px] rounded-[16px] border border-[#F5C6C9] bg-white hover:bg-[#FFF5F5] text-[#C4323A] text-[14px] font-bold inline-flex items-center justify-center gap-2 transition-colors"
        >
          <Trash2 className="w-4 h-4" />
          پاک‌سازی تمام مخارج و دسته‌ها
        </button>

        <button
          type="button"
          onClick={onLogout}
          className="w-full min-h-[50px] rounded-[16px] bg-[#FDE8E9] hover:bg-[#FAD6D8] text-[#C4323A] text-[14px] font-extrabold inline-flex items-center justify-center gap-2 transition-colors"
        >
          <LogOut className="w-4 h-4" />
          خروج از حساب کاربری
        </button>
      </section>

      {confirmClear && (
        <div
          className="fixed inset-0 z-50 bg-[#1B2A4E]/45 backdrop-blur-xs flex items-center justify-center p-4"
          role="alertdialog"
          aria-modal="true"
          aria-label="پاک‌سازی تمام اطلاعات حساب"
        >
          <div className="w-full max-w-[380px] rounded-[28px] bg-white p-5 text-center shadow-xl">
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => setConfirmClear(false)}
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
              همه اطلاعات مالی پاک بشه؟
            </h2>
            <p className="mt-2 text-[13px] leading-6 text-[#646B84]">
              تمام دسته‌ها، مخارج و فعالیت‌های ثبت‌شده در حساب شما حذف می‌شوند. قبلش می‌تونی فایل پشتیبان بگیری.
            </p>
            <div className="mt-5 flex flex-col gap-2">
              <button
                type="button"
                onClick={async () => {
                  await onClearAllData();
                  setConfirmClear(false);
                }}
                className="w-full min-h-[50px] rounded-[16px] bg-[#C4323A] text-white font-extrabold text-[15px]"
              >
                بله، پاک کن
              </button>
              <button
                type="button"
                onClick={() => setConfirmClear(false)}
                className="w-full min-h-[46px] rounded-[16px] bg-[#ECEEF5] text-[#1B2A4E] font-bold text-[14px]"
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
