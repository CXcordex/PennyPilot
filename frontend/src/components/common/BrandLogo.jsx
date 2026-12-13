export default function BrandLogo({ dark = false, collapsed = false, showTagline = false }) {
  return (
    <div className="flex items-center gap-3 select-none">
      <svg
        xmlns="http://www.w3.org/2000/svg"
        viewBox="0 0 48 48"
        fill="none"
        className="h-9 w-9 shrink-0"
        aria-hidden="true"
      >
        <rect width="48" height="48" rx="12" fill={dark ? '#0f172a' : '#1e293b'} />
        <rect
          x="2.5"
          y="2.5"
          width="43"
          height="43"
          rx="10"
          stroke="#10B981"
          strokeOpacity="0.45"
          strokeWidth="1.5"
        />
        <path d="M12 24.5L35 13L26.5 35.5L22.2 26.2L12 24.5Z" fill="#10B981" />
        <path d="M35 13L22.2 26.2L26.5 35.5L35 13Z" fill="#059669" />
        <circle cx="15.5" cy="32.5" r="2.5" fill="#34D399" />
      </svg>
      {!collapsed && (
        <div className="leading-tight">
          <div className={`text-lg font-extrabold tracking-tight ${dark ? 'text-slate-900' : 'text-white'}`}>
            Penny<span className="text-emerald-400">Pilot</span>
          </div>
          {showTagline && (
            <p className={`text-[11px] font-medium ${dark ? 'text-slate-500' : 'text-slate-400'}`}>
              Navigate your finances with confidence
            </p>
          )}
        </div>
      )}
    </div>
  );
}
