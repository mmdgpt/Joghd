import { Clock, Home, LayoutGrid, User } from 'lucide-react';
import type { TabPage } from '../types';

interface BottomNavProps {
  activePage: TabPage;
  onSelectPage: (page: TabPage) => void;
}

const NAV_ITEMS: { id: TabPage; label: string; icon: typeof Home }[] = [
  { id: 'home', label: 'خانه', icon: Home },
  { id: 'categories', label: 'دسته‌ها', icon: LayoutGrid },
  { id: 'activity', label: 'فعالیت‌ها', icon: Clock },
  { id: 'profile', label: 'پروفایل', icon: User },
];

export function BottomNav({ activePage, onSelectPage }: BottomNavProps) {
  return (
    <nav
      aria-label="ناوبری اصلی"
      className="fixed bottom-3 right-1/2 translate-x-1/2 z-40 w-[min(744px,calc(100vw-24px))] rounded-full bg-white p-[5px] grid grid-cols-4 gap-0.5 shadow-[0_8px_24px_rgba(27,42,78,0.12)]"
    >
      {NAV_ITEMS.map(({ id, label, icon: Icon }) => {
        const isActive = activePage === id;
        return (
          <button
            key={id}
            type="button"
            onClick={() => onSelectPage(id)}
            aria-current={isActive ? 'page' : undefined}
            className={`min-h-[58px] rounded-full flex flex-col items-center justify-center gap-0.5 text-[11px] font-bold transition-colors whitespace-nowrap ${
              isActive
                ? 'bg-[#5B3FD6] text-white'
                : 'text-[#646B84] hover:bg-[#F4F1FF] hover:text-[#4B2FC9]'
            }`}
          >
            <Icon className="w-[22px] h-[22px]" strokeWidth={2} />
            <span>{label}</span>
          </button>
        );
      })}
    </nav>
  );
}
