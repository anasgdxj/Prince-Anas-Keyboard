import { useId } from 'react';

interface PrinceAnasIconProps {
  size?: number;
  className?: string;
}

/**
 * Unified Prince Anas Keyboard emblem:
 * Sculpted golden 'A' monogram with subtle crown diamond and keyboard spacebar
 * accent on a rich deep navy rounded square. Visually matched with
 * modern_app/tools/create_launcher_icon.py.
 */
export function PrinceAnasIcon({ size = 48, className = '' }: PrinceAnasIconProps) {
  const uid = useId().replace(/:/g, '');
  const bgId = `pa_navy_${uid}`;
  const goldId = `pa_gold_${uid}`;
  const glowId = `pa_glow_${uid}`;

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 48 48"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-label="Prince Anas Keyboard"
      role="img"
    >
      <defs>
        <linearGradient id={bgId} x1="4" y1="2" x2="44" y2="46" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#0F1533" />
          <stop offset="55%" stopColor="#19214D" />
          <stop offset="100%" stopColor="#252E69" />
        </linearGradient>
        <radialGradient id={glowId} cx="24" cy="21" r="18" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#E8C97F" stopOpacity="0.22" />
          <stop offset="100%" stopColor="#E8C97F" stopOpacity="0" />
        </radialGradient>
        <linearGradient id={goldId} x1="24" y1="8" x2="24" y2="40" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#F8E9BE" />
          <stop offset="52%" stopColor="#DFBA68" />
          <stop offset="100%" stopColor="#B88E38" />
        </linearGradient>
      </defs>

      <rect x="0.8" y="0.8" width="46.4" height="46.4" rx="10.8" fill={`url(#${bgId})`} />
      <rect x="0.8" y="0.8" width="46.4" height="46.4" rx="10.8" fill={`url(#${glowId})`} />
      <rect
        x="1.5"
        y="1.5"
        width="45"
        height="45"
        rx="10.1"
        stroke="#D9B566"
        strokeOpacity="0.42"
        strokeWidth="1"
      />

      {/* Crown diamond above apex */}
      <path d="M24 7.1L25.7 9L24 10.9L22.3 9L24 7.1Z" fill={`url(#${goldId})`} />

      {/* Sculpted Golden 'A' Monogram */}
      <path
        d="M24 12.2L13.8 34.4M24 12.2L34.2 34.4M17.6 26.6H30.4M11.4 34.6H16.4M31.6 34.6H36.6"
        stroke={`url(#${goldId})`}
        strokeWidth="3.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />

      {/* Subtle golden spacebar accent matching the keyboard identity */}
      <rect x="16.4" y="38.2" width="15.2" height="2.3" rx="1.15" fill="#F3E2B3" fillOpacity="0.92" />
    </svg>
  );
}
