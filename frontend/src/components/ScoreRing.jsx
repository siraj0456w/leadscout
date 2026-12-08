export function tierOf(score) {
  if (score == null) return { key: 'cold', label: 'Unscored' }
  if (score >= 75) return { key: 'hot', label: 'Hot' }
  if (score >= 50) return { key: 'warm', label: 'Warm' }
  return { key: 'cold', label: 'Cold' }
}

export default function ScoreRing({ score }) {
  const tier = tierOf(score)
  const r = 22
  const c = 2 * Math.PI * r
  const pct = Math.max(0, Math.min(100, score ?? 0)) / 100

  return (
    <div className={`score-ring tier-${tier.key}`} title={`Lead score ${score ?? '–'} / 100`}>
      <svg viewBox="0 0 56 56" aria-hidden="true">
        <circle cx="28" cy="28" r={r} className="ring-track" />
        <circle
          cx="28" cy="28" r={r} className="ring-fill"
          strokeDasharray={`${c * pct} ${c}`}
          transform="rotate(-90 28 28)"
        />
      </svg>
      <span className="score-num">{score ?? '–'}</span>
      <span className="score-label">{tier.label}</span>
    </div>
  )
}
