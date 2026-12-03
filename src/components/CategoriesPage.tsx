import { Plus } from 'lucide-react';
import type { CategorySummary } from '../types';
import { CATEGORY_TONE_BG, OWL_ASSETS } from '../data/seed';
import { formatToman, getMonthLabel, toPersianDigits } from '../utils/finance';
import { OwlMascotImage } from './OwlAvatar';

interface CategoriesPageProps {
  activeMonth: string;
  summaries: CategorySummary[];
  totalBudget: number;
  totalSpent: number;
  onOpenCategory: (categoryId: string) => void;
  onAddCategory: () => void;
}

export function CategoriesPage({
  activeMonth,
  summaries,
  totalBudget,
  totalSpent,
  onOpenCategory,
  onAddCategory,
}: CategoriesPageProps) {
  const monthLabel = getMonthLabel(activeMonth);

  return (
    <div className="w-full max-w-[768px] mx-auto px-4 pt-5 pb-32">
      {/* Header matching mh-page-header + mh-new-group-button */}
      <header className="flex items-center justify-between gap-3 min-h-[56px] mb-5">
        <div>
          <h1 className="text-[26px] font-extrabold text-[#1B2A4E] leading-tight">
            دسته‌ها
          </h1>
          <p className="text-[12px] text-[#646B84] mt-0.5 tabular-nums">
            {monthLabel} · {formatToman(totalSpent)} از {formatToman(totalBudget)} تومان
          </p>
        </div>

        <button
          type="button"
          onClick={onAddCategory}
          className="min-h-[44px] px-4 rounded-full bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[14px] font-extrabold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 transition-colors"
        >
          <Plus className="w-5 h-5" />
          دسته جدید
        </button>
      </header>

      {summaries.length === 0 ? (
        <section className="flex flex-col items-center justify-center text-center py-12 px-4">
          <OwlMascotImage
            src={OWL_ASSETS.settled}
            alt="هنوز دسته‌ای نداری"
            blend="lavender"
            className="w-52 h-52 mb-4"
          />
          <h2 className="text-[26px] font-extrabold text-[#1B2A4E]">
            هنوز دسته‌ای نداری
          </h2>
          <p className="mt-2.5 max-w-[290px] text-[14px] leading-7 text-[#454C66]">
            برای خوراک، اجاره، رفت‌وآمد یا تفریح دسته بساز و سقف بودجه هر کدوم رو مشخص کن.
          </p>
          <button
            type="button"
            onClick={onAddCategory}
            className="mt-6 min-h-[54px] px-6 rounded-[18px] bg-[#5B3FD6] hover:bg-[#4A2FB8] text-white text-[15px] font-extrabold inline-flex items-center gap-2"
          >
            <Plus className="w-5 h-5" />
            ساخت دسته
          </button>
        </section>
      ) : (
        <div className="flex flex-col gap-3" role="list" aria-label="فهرست دسته‌های بودجه">
          {summaries.map((item) => {
            const { category, spent, budget, remaining, percentUsed, count, status } = item;
            return (
              <button
                key={category.id}
                type="button"
                role="listitem"
                onClick={() => onOpenCategory(category.id)}
                className="w-full text-right rounded-[24px] bg-white hover:bg-[#F9FAFD] px-3.5 py-3 min-h-[82px] flex items-center gap-3 shadow-[0_1px_3px_rgba(27,42,78,0.08)] transition-colors"
              >
                {/* Emoji box matching mh-group-emoji */}
                <span
                  className="w-[54px] h-[54px] rounded-[17px] flex items-center justify-center text-[28px] shrink-0"
                  style={{ backgroundColor: CATEGORY_TONE_BG[category.tone] }}
                >
                  {category.emoji}
                </span>

                {/* Middle info + progress bar */}
                <span className="flex-1 min-w-0 flex flex-col gap-1">
                  <strong className="text-[16px] font-extrabold text-[#1B2A4E] truncate">
                    {category.name}
                  </strong>
                  <small className="text-[12px] text-[#646B84] tabular-nums truncate">
                    {toPersianDigits(count)} خرج · بودجه {formatToman(budget)} ت
                  </small>
                  {budget > 0 && (
                    <span className="mt-1 h-1.5 w-full max-w-[200px] rounded-full bg-[#ECEEF5] overflow-hidden block">
                      <span
                        className={`block h-full rounded-full ${
                          status === 'over'
                            ? 'bg-[#C4323A]'
                            : status === 'near'
                            ? 'bg-[#D97706]'
                            : 'bg-[#5B3FD6]'
                        }`}
                        style={{ width: `${Math.min(100, percentUsed)}%` }}
                      />
                    </span>
                  )}
                </span>

                {/* Right-aligned (visually left in RTL) status figure matching mh-group-status */}
                <span className="flex flex-col items-end gap-1 shrink-0 text-left">
                  <strong
                    className={`text-[14px] font-extrabold tabular-nums ${
                      status === 'over'
                        ? 'text-[#C4323A]'
                        : status === 'empty'
                        ? 'text-[#646B84]'
                        : 'text-[#4B2FC9]'
                    }`}
                  >
                    {status === 'empty'
                      ? 'بدون هزینه'
                      : status === 'over'
                      ? `${formatToman(Math.abs(remaining))}−`
                      : formatToman(remaining)}
                  </strong>
                  <small className="text-[11px] text-[#646B84] tabular-nums">
                    {status === 'empty'
                      ? 'هنوز خرجی ثبت نشده'
                      : status === 'over'
                      ? 'تومان اضافه خرج'
                      : `${toPersianDigits(percentUsed)}٪ مصرف · مانده`}
                  </small>
                </span>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
