import { OWL_ASSETS } from '../data/seed';
import { OwlMascotImage } from './OwlAvatar';

interface SplashScreenProps {
  onSkip?: () => void;
}

export function SplashScreen({ onSkip }: SplashScreenProps) {
  return (
    <main
      className="fixed inset-0 z-50 flex flex-col items-center justify-center bg-[radial-gradient(circle_at_50%_42%,#DFCFFF_0%,#E7E2FF_65%)] px-6 text-center"
      aria-label="لوگو موشن جغد"
    >
      <div className="flex flex-col items-center animate-splash-pop">
        <OwlMascotImage
          src={OWL_ASSETS.splash}
          alt="کاراکتر جغد"
          blend="lavender"
          className="w-56 h-56 sm:w-64 sm:h-64 animate-owl-float"
        />
        <h1 className="mt-3 text-3xl font-black tracking-tight text-[#1B2A4E]">
          جغد
        </h1>
        <p className="mt-1 text-sm font-medium text-[#524A75]">
          حواسش به مخارج ماهانه‌ت هست
        </p>
        {onSkip && (
          <button
            type="button"
            onClick={onSkip}
            className="mt-6 text-xs font-bold text-[#5B3FD6] underline underline-offset-4 hover:text-[#4A2FB8] min-h-[40px] px-4"
          >
            ادامه
          </button>
        )}
      </div>
    </main>
  );
}
