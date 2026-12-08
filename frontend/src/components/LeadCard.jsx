import ScoreRing from './ScoreRing.jsx'

export const STATUSES = ['NEW', 'CONTACTED', 'REPLIED', 'WON', 'LOST']
const STATUS_LABEL = { NEW: 'New', CONTACTED: 'Contacted', REPLIED: 'Replied', WON: 'Won', LOST: 'Lost' }

const BASIC_HOSTS = ['instagram', 'facebook', 'fb.com', 'linktr.ee', 'business.site', 'wa.me',
  'blogspot', 'wixsite', 'justdial', 'sulekha', 'google.com/maps']

export function websiteKind(url) {
  if (!url) return 'none'
  const u = url.toLowerCase()
  return BASIC_HOSTS.some((h) => u.includes(h)) ? 'basic' : 'full'
}

function WebsiteChip({ url }) {
  const kind = websiteKind(url)
  if (kind === 'none') return <span className="chip chip-gap">No website</span>
  return (
    <a className={`chip ${kind === 'basic' ? 'chip-gap-soft' : 'chip-ok'}`} href={url} target="_blank" rel="noreferrer">
      {kind === 'basic' ? 'Social page only' : 'Has website'} ↗
    </a>
  )
}

export default function LeadCard({ lead, onStatus, onDraft, onDelete }) {
  return (
    <article className="lead">
      <ScoreRing score={lead.score} />

      <div className="lead-main">
        <div className="lead-head">
          <h3>{lead.name}</h3>
          {lead.outreachMessage && <span className="drafted" title="Message drafted">✉ drafted</span>}
        </div>
        <p className="lead-address">{lead.address || '—'}</p>
        <div className="chips">
          {lead.rating != null && (
            <span className="chip">★ {lead.rating.toFixed(1)} · {lead.reviewCount ?? 0} reviews</span>
          )}
          <WebsiteChip url={lead.website} />
          {lead.phone && <span className="chip">{lead.phone}</span>}
          {lead.mapsUrl && (
            <a className="chip" href={lead.mapsUrl} target="_blank" rel="noreferrer">Maps ↗</a>
          )}
        </div>
        <p className="lead-reason">{lead.scoreReason}</p>
      </div>

      <div className="lead-actions">
        <button className="btn btn-primary" onClick={() => onDraft(lead)}>
          {lead.outreachMessage ? 'View message' : 'Draft message'}
        </button>
        <div className="row">
          <select
            className={`status status-${lead.status.toLowerCase()}`}
            value={lead.status}
            onChange={(e) => onStatus(lead, e.target.value)}
            aria-label={`Status for ${lead.name}`}
          >
            {STATUSES.map((s) => <option key={s} value={s}>{STATUS_LABEL[s]}</option>)}
          </select>
          <button className="btn btn-icon" onClick={() => onDelete(lead)} aria-label={`Delete ${lead.name}`} title="Delete lead">
            ✕
          </button>
        </div>
      </div>
    </article>
  )
}

export { STATUS_LABEL }
