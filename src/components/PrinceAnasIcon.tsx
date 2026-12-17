interface PrinceAnasIconProps {
  size?: number;
  className?: string;
}

export function PrinceAnasIcon({ size = 48, className = '' }: PrinceAnasIconProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 48 48"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="pa_bg" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#1D2252" />
          <stop offset="100%" stopColor="#332A9A" />
        </linearGradient>
      </defs>
      <rect width="48" height="48" rx="11" fill="url(#pa_bg)" />
      {/* Top keycap row matching create_launcher_icon.py */}
      <rect x="10" y="16" width="6" height="6" rx="1.2" fill="#F1DCAB" />
      <rect x="18" y="16" width="6" height="6" rx="1.2" fill="#F1DCAB" />
      <rect x="26" y="16" width="6" height="6" rx="1.2" fill="#F1DCAB" />
      <rect x="34" y="16" width="6" height="6" rx="1.2" fill="#F1DCAB" />
      {/* Middle keycap row */}
      <rect x="14" y="24" width="6" height="6" rx="1.2" fill="#F1DCAB" />
      <rect x="22" y="24" width="6" height="6" rx="1.2" fill="#F1DCAB" />
      <rect x="30" y="24" width="6" height="6" rx="1.2" fill="#F1DCAB" />
      {/* Spacebar */}
      <rect x="17" y="34" width="14" height="5" rx="1.5" fill="#FFFFFF" />
    </svg>
  );
}
