import { useState } from 'react';
import movieboxLogoImg from '../assets/images/moviebox_logo_icon_1797541062599.jpg';

interface BrandMarkProps {
  size?: number;
  className?: string;
}

export function BrandMark({ size = 32, className = '' }: BrandMarkProps) {
  const [imgFailed, setImgFailed] = useState(false);
  const radius = Math.max(7, Math.round(size * 0.24));

  if (imgFailed) {
    return (
      <svg
        width={size}
        height={size}
        viewBox="0 0 64 64"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        className={className}
        aria-label="MovieBox logo"
      >
        <defs>
          <linearGradient id="mb-play-grad" x1="8" y1="8" x2="58" y2="54" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#06D6A0" />
            <stop offset="48%" stopColor="#0099E6" />
            <stop offset="100%" stopColor="#1E5BFF" />
          </linearGradient>
          <linearGradient id="mb-arrow-grad" x1="30" y1="12" x2="30" y2="52" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#2CF697" />
            <stop offset="100%" stopColor="#08C26E" />
          </linearGradient>
        </defs>
        <path
          d="M11 12.6C11 9.1 14.8 6.9 17.8 8.7L54.6 30.2C57.6 31.9 57.6 36.1 54.6 37.8L17.8 59.3C14.8 61.1 11 58.9 11 55.4V12.6Z"
          fill="url(#mb-play-grad)"
        />
        <path
          d="M27.2 14.5C27.2 13.1 28.3 12 29.7 12H35.3C36.7 12 37.8 13.1 37.8 14.5V30.8H43.6C45.6 30.8 46.6 33.1 45.2 34.5L33.9 46.7C33.1 47.5 31.9 47.5 31.1 46.7L19.8 34.5C18.4 33.1 19.4 30.8 21.4 30.8H27.2V14.5Z"
          fill="url(#mb-arrow-grad)"
          stroke="#FFFFFF"
          strokeWidth="2.3"
          strokeLinejoin="round"
        />
      </svg>
    );
  }

  return (
    <span
      className={`relative inline-flex shrink-0 items-center justify-center overflow-hidden bg-[#0D1017] ring-1 ring-white/12 shadow-[0_4px_16px_rgba(0,0,0,0.45)] ${className}`}
      style={{ width: size, height: size, borderRadius: radius }}
    >
      <img
        src={movieboxLogoImg}
        alt="MovieBox"
        width={size}
        height={size}
        loading="eager"
        decoding="async"
        draggable={false}
        onError={() => setImgFailed(true)}
        className="h-full w-full object-cover scale-[1.12] select-none"
      />
    </span>
  );
}
