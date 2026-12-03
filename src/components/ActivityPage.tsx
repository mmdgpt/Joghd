import { useState } from 'react';
import {
  ChevronLeft,
  FolderPlus,
  ReceiptText,
  Search,
  Trash2,
  Wallet,
} from 'lucide-react';
import type { ActivityItem, Category } from '../types';
import { OWL_ASSETS } from '../data/seed';
import { formatRelativePersianDate, getMonthLabel } from '../utils/finance';
import { OwlMascotImage } from './OwlAvatar';

interface ActivityPageProps {
  activities: ActivityItem[];
  categories: Category[];
  activeMonth: string;
  onOpenExpense: (expenseId: string) => void;
}

type ActivityFilter = 'all' | 'expense' | 'budget';

export function ActivityPage({
  activities,
  categories,
  activeMonth,
  onOpenExpense,
}: ActivityPageProps) {
  const [filter, setFilter] = useState<ActivityFilter>('all');
  const [query, setQuery] = useState('');

  const categoryMap = new Map(categories.map((c) => [c.id, c]));

  const filtered = activities.filter((item) => {
    if (filter === 'expense' && item.icon !== 'expense') return false;
    if (filter === 'budget' && item.icon === 'expense') return false;
    if (query.trim()) {
      const q = query.trim().toLowerCase();
      const catName = item.categoryId ? categoryMap.get(item.categoryId)?.name ?? '' : '';
      return (
        item.summary.toLowerCase().includes(q) ||
        item.detail.toLowerCase().includes(q) ||
        catName.toLowerCase().includes(q)
      );
    }
    return true;
  });

  const renderIcon = (icon: ActivityItem['icon']) => {
    switch (icon) {
      case 'category':
        return (
          <span className="w-11 h-11 rounded-full bg-[#DDF0FF] text-[#1D4ED8] flex items-center justify-center shrink-0">
            <FolderPlus className="w-5 h-5" />
          </span>
        );
      case 'budget':
        return (
          <span className="w-11 h-11 rounded-full bg-[#E3F5EC] text-[#189B6B] flex items-center justify-center shrink-0">
            <Wallet className="w-5 h-5" />
          </span>
        );
      case 'delete':
        return (
          <span className="w-11 h-11 rounded-full bg-[#FDE8E9] text-[#C4323A] flex items-center justify-center shrink-0">
            <Trash2 className="w-5 h-5" />
          </span>
        );
      default:
        return (
          <span className="w-11 h-11 rounded-full bg-[#EEE9FF] text-[#5B3FD6] flex items-center justify-center shrink-0">
            <ReceiptText className="w-5 h-5" />
          </span>
        );
    }
  };

  return (
    <div className="w-full max-w-[768px] mx-auto px-4 pt-5 pb-32">
      <header className="mb-4">
        <h1 className="text-[26px] font-extrabold text-[#1B2A4E]">
          اخیراً چه خبر بوده؟
        </h1>
        <p className="text-[12px] text-[#646B84] mt-0.5">
          تاریخچه کامل مخارج و تغییرات بودجه · {getMonthLabel(activeMonth)}
        </p>
      </header>

      {/* Filter segmented bar + search */}
      <div className="flex flex-col sm:flex-row gap-2.5 mb-4">
        <div
          role="tablist"
          aria-label="فیلتر فعالیت‌ها"
          className="grid grid-cols-3 gap-0.5 rounded-[16px] bg-[#E6E9F2] p-1 sm:w-[270px] shrink-0"
        >
          {(
            [
              { id: 'all', label: 'همه' },
              { id: 'expense', label: 'خرج‌ها' },
              { id: 'budget', label: 'بودجه' },
            ] as const
          ).map((f) => (
            <button
              key={f.id}
              type="button"
              role="tab"
              aria-selected={filter === f.id}
              onClick={() => setFilter(f.id)}
              className={`min-h-[38px] rounded-[12px] text-[13px] font-bold transition-all ${
                filter === f.id
                  ? 'bg-white text-[#1B2A4E] shadow-[0_1px_3px_rgba(27,42,78,0.1)]'
                  : 'text-[#646B84] hover:text-[#1B2A4E]'
              }`}
            >
              {f.label}
            </button>
          ))}
        </div>

        <div className="relative flex-1">
          <Search className="w-4 h-4 text-[#9EA4B8] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="جستجو در عنوان یا دسته…"
            aria-label="جستجو در فعالیت‌ها"
            className="w-full h-[46px] rounded-[16px] bg-white border border-[#DDE1EC] pr-10 pl-3.5 text-[14px] text-[#1B2A4E] placeholder:text-[#9EA4B8] focus:border-[#5B3FD6] focus:outline-none"
          />
        </div>
      </div>

      {filtered.length === 0 ? (
        <section className="flex flex-col items-center justify-center text-center py-12 px-4">
          <OwlMascotImage
            src={OWL_ASSETS.healthy}
            alt="خبری نیست"
            blend="lavender"
            className="w-48 h-48 mb-4"
          />
          <h2 className="text-[24px] font-extrabold text-[#1B2A4E]">
            خبری نیست.. فعلاً!
          </h2>
          <p className="mt-2 max-w-[290px] text-[14px] leading-7 text-[#454C66]">
            ساخت دسته، ثبت خرج جدید، ویرایش بودجه و گزارش‌های ماهانت رو اینجا می‌بینی.
          </p>
        </section>
      ) : (
        <section
          aria-label="تاریخچه فعالیت‌ها"
          className="rounded-[28px] bg-white px-4 py-2 shadow-[0_1px_3px_rgba(27,42,78,0.06)] divide-y divide-[#ECEEF5]"
        >
          {filtered.map((item) => {
            const cat = item.categoryId ? categoryMap.get(item.categoryId) : undefined;
            const clickable = !!item.expenseId;

            const content = (
              <>
                {renderIcon(item.icon)}
                <div className="flex-1 min-w-0 text-right">
                  <strong className="block text-[14px] font-extrabold text-[#1B2A4E] leading-snug">
                    {item.summary}
                  </strong>
                  <span className="block text-[12px] text-[#454C66] mt-0.5 truncate">
                    {item.detail}
                  </span>
                  {item.financialLabel && (
                    <span
                      className={`inline-block mt-1 text-[13px] font-extrabold tabular-nums ${
                        item.status === 'credit'
                          ? 'text-[#23794F]'
                          : item.status === 'debt'
                          ? 'text-[#C4323A]'
                          : 'text-[#1B2A4E]'
                      }`}
                    >
                      {item.financialLabel}
                    </span>
                  )}
                  <small className="block text-[11px] text-[#646B84] mt-0.5">
                    {cat ? `${cat.emoji} ${cat.name}` : 'مدیریت بودجه'} ·{' '}
                    {formatRelativePersianDate(item.createdAt)}
                  </small>
                </div>
                {clickable && <ChevronLeft className="w-4 h-4 text-[#9EA4B8] shrink-0" />}
              </>
            );

            return clickable ? (
              <button
                key={item.id}
                type="button"
                onClick={() => onOpenExpense(item.expenseId!)}
                className="w-full flex items-center gap-3 py-3.5 min-h-[76px] hover:bg-[#F9FAFD] rounded-xl px-1 -mx-1 transition-colors"
              >
                {content}
              </button>
            ) : (
              <div key={item.id} className="w-full flex items-center gap-3 py-3.5 min-h-[76px]">
                {content}
              </div>
            );
          })}
        </section>
      )}
    </div>
  );
}
