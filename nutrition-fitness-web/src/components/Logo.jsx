/* NutriFit logo — dumbbell with a leaf, matching the brand image */
export function LogoIcon({ size = 32 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 64 64" fill="none" xmlns="http://www.w3.org/2000/svg">
      {/* Dumbbell bar */}
      <rect x="18" y="29" width="28" height="6" rx="3" fill="#2d5a27" />
      {/* Left weight */}
      <rect x="8" y="22" width="10" height="20" rx="4" fill="#2d5a27" />
      {/* Right weight */}
      <rect x="46" y="22" width="10" height="20" rx="4" fill="#2d5a27" />
      {/* Leaf */}
      <path d="M36 20 C36 20 44 16 44 26 C44 32 38 34 34 32 C32 28 32 22 36 20Z" fill="#7bc142" />
      <path d="M36 20 L34 32" stroke="#2d5a27" strokeWidth="1.2" strokeLinecap="round" />
    </svg>
  );
}

export function LogoBrand({ size = 'md' }) {
  const iconSize = size === 'sm' ? 24 : size === 'lg' ? 48 : 32;
  const fontSize = size === 'sm' ? '1.1rem' : size === 'lg' ? '2rem' : '1.4rem';
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
      <div style={{
        width: iconSize + 16,
        height: iconSize + 16,
        background: '#f5f0e8',
        borderRadius: '50%',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
      }}>
        <LogoIcon size={iconSize} />
      </div>
      <span style={{ fontSize, fontWeight: 800, color: '#2d5a27', letterSpacing: '-0.3px' }}>
        Nutri<span style={{ color: '#7bc142' }}>Fit</span>
      </span>
    </div>
  );
}
