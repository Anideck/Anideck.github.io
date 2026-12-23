const R = 19, C = 2 * Math.PI * R

/** Карточка «Далее» с кольцом обратного отсчёта: идёт, пока серия доигрывает последние секунды; по нулю плеер сам включает следующую. */
export function AnimeNextCard({ label, secs, frac, onCancel, onNow }: { label: string; secs: number; frac: number; onCancel: () => void; onNow: () => void }) {
  return (
    <div className="a3-next" role="alert">
      <svg width="46" height="46" viewBox="0 0 46 46" aria-hidden="true">
        <circle cx="23" cy="23" r={R} fill="none" stroke="rgba(230,236,217,.18)" strokeWidth="4" />
        <circle cx="23" cy="23" r={R} fill="none" stroke="#3fa65a" strokeWidth="4" strokeLinecap="round" strokeDasharray={`${Math.min(1, frac) * C} ${C}`} transform="rotate(-90 23 23)" />
        <text x="23" y="28" textAnchor="middle" fill="#e6ecd9" fontSize="13">{secs}</text>
      </svg>
      <div className="a3-next-t"><b>Далее: {label}</b><small>Автопереход через {secs} с</small></div>
      <button className="a3b sm" onClick={onCancel}>Отмена</button>
      <button className="a3b sm on" onClick={onNow}>Сейчас</button>
    </div>)
}
