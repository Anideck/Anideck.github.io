/** Затемнение подложки под субтитрами: 10–100 %. Один ползунок на YouTube и локальные видео. */
export function PlateOpacity({ value, onChange }: { value: number; onChange: (n: number) => void }) {
  const pct = Math.round(value * 100)
  return (
    <div className="p-op"><span>Затемнение</span>
      <input type="range" min={10} max={100} step={5} value={pct} aria-label="Затемнение подложки" style={{ '--v': `${((pct - 10) / 90) * 100}%` } as React.CSSProperties} onChange={(e) => onChange(Number(e.target.value) / 100)} />
      <b>{pct}%</b></div>)
}
