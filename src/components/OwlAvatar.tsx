import { useState } from 'react';
import { OWL_AVATARS } from '../data/seed';

interface OwlAvatarProps {
  avatarId: number;
  size?: 'sm' | 'md' | 'lg' | 'xl';
  className?: string;
}

const SIZE_MAP = {
  sm: 'w-8 h-8',
  md: 'w-[42px] h-[42px]',
  lg: 'w-[52px] h-[52px]',
  xl: 'w-[66px] h-[66px]',
};

export function OwlAvatar({ avatarId, size = 'md', className = '' }: OwlAvatarProps) {
  const option = OWL_AVATARS.find((a) => a.id === avatarId) ?? OWL_AVATARS[0];

  return (
    <span
      className={`relative inline-flex items-center justify-center rounded-full border-2 border-white shadow-[0_0_0_2px_#fff,0_2px_8px_rgba(27,42,78,0.16)] overflow-hidden shrink-0 ${SIZE_MAP[size]} ${className}`}
      style={{ backgroundColor: option.bg }}
      aria-hidden="true"
    >
      <svg viewBox="0 0 64 64" className="w-full h-full">
        {/* Soft belly glow */}
        <circle cx="32" cy="36" r="21" fill={option.owlColor} />
        {/* Ear tufts */}
        <path
          d="M16 20 L13 10 L23 16 Z M48 20 L51 10 L41 16 Z"
          fill={option.owlColor}
          stroke={option.owlColor}
          strokeWidth="2"
          strokeLinejoin="round"
        />
        {/* Facial disc */}
        <ellipse cx="24" cy="33" rx="9" ry="8.5" fill="#F8F1E3" />
        <ellipse cx="40" cy="33" rx="9" ry="8.5" fill="#F8F1E3" />
        {/* Pupils */}
        <circle cx="25.5" cy="33.5" r="4" fill="#1B2A4E" />
        <circle cx="38.5" cy="33.5" r="4" fill="#1B2A4E" />
        <circle cx="26.8" cy="32" r="1.2" fill="#FFFFFF" />
        <circle cx="39.8" cy="32" r="1.2" fill="#FFFFFF" />
        {/* Expressive eyebrows */}
        <path
          d="M14.5 25.5 L29.5 28.5"
          stroke={option.owlColor}
          strokeWidth="4.2"
          strokeLinecap="round"
        />
        <path
          d="M49.5 25.5 L34.5 28.5"
          stroke={option.owlColor}
          strokeWidth="4.2"
          strokeLinecap="round"
        />
        {/* Golden clay beak */}
        <path d="M32 35 L28.5 41.5 L32 43.5 L35.5 41.5 Z" fill="#E39D2E" />
        {/* Belly feathers */}
        <path
          d="M25 49 Q28 52 31 49 M33 49 Q36 52 39 49"
          fill="none"
          stroke="#F8F1E3"
          strokeOpacity="0.35"
          strokeWidth="2"
          strokeLinecap="round"
        />

        {/* Unique accessories */}
        {option.accessory === 'glasses' && (
          <g stroke="#B87A3D" strokeWidth="2" fill="none">
            <circle cx="24" cy="33" r="8.5" />
            <circle cx="40" cy="33" r="8.5" />
            <line x1="32.5" y1="33" x2="31.5" y2="33" />
          </g>
        )}
        {option.accessory === 'crown' && (
          <path
            d="M22 15 L25 7 L32 12 L39 7 L42 15 Z"
            fill="#F2B749"
            stroke="#C98A1A"
            strokeWidth="1.5"
            strokeLinejoin="round"
          />
        )}
        {option.accessory === 'scarf' && (
          <path
            d="M15 47 Q32 54 49 47 L47 54 Q32 60 17 54 Z"
            fill="#E1483D"
          />
        )}
        {option.accessory === 'headphones' && (
          <g>
            <path d="M13 32 A19 19 0 0 1 51 32" fill="none" stroke="#5B3FD6" strokeWidth="3.5" />
            <rect x="9" y="27" width="6" height="12" rx="3" fill="#5B3FD6" />
            <rect x="49" y="27" width="6" height="12" rx="3" fill="#5B3FD6" />
          </g>
        )}
        {option.accessory === 'hat' && (
          <g>
            <rect x="18" y="13" width="28" height="4" rx="2" fill="#D6483D" />
            <path d="M23 13 L25 5 L39 5 L41 13 Z" fill="#D6483D" />
          </g>
        )}
        {option.accessory === 'coin' && (
          <circle cx="49" cy="49" r="7" fill="#F2B749" stroke="#C98A1A" strokeWidth="1.5" />
        )}
        {option.accessory === 'moon' && (
          <path d="M47 12 A6 6 0 1 0 54 20 A4.5 4.5 0 1 1 47 12 Z" fill="#F2B749" />
        )}
        {option.accessory === 'leaf' && (
          <path d="M32 14 Q39 6 45 12 Q39 18 32 14 Z" fill="#23794F" />
        )}
      </svg>
    </span>
  );
}

interface OwlMascotImageProps {
  src: string;
  alt: string;
  blend?: 'lavender' | 'white';
  className?: string;
}

export function OwlMascotImage({
  src,
  alt,
  blend = 'lavender',
  className = '',
}: OwlMascotImageProps) {
  const [failed, setFailed] = useState(false);

  if (failed) {
    return (
      <div
        className={`flex flex-col items-center justify-center rounded-3xl bg-[#EAE3FF] text-[#1B2A4E] ${className}`}
        role="img"
        aria-label={alt}
      >
        <OwlAvatar avatarId={1} size="xl" />
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      referrerPolicy="no-referrer"
      onError={() => setFailed(true)}
      className={`object-contain select-none ${
        blend === 'white' ? 'owl-blend-white' : 'owl-blend-lavender'
      } ${className}`}
    />
  );
}
