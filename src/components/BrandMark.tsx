interface BrandMarkProps {
  size?: number;
  className?: string;
}

/** Crisp SVG port of BrandMark.java: gold "A" emblem inside a midnight navy circle. */
export function BrandMark({ size = 48, className = '' }: BrandMarkProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 256 256"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      <circle cx="128" cy="128" r="120" fill="#121D30" stroke="#D5B56D" strokeWidth="6" />
      <text
        x="128"
        y="128"
        textAnchor="middle"
        dominantBaseline="central"
        fill="#D5B56D"
        fontSize="158"
        fontWeight="700"
        fontFamily="'DM Sans', 'IBM Plex Sans Arabic', sans-serif"
      >
        A
      </text>
    </svg>
  );
}
