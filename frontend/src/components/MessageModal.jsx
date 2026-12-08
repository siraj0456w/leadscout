import { useEffect, useState } from 'react'

export default function MessageModal({ lead, busy, onClose, onRegenerate, onSave, onMarkContacted }) {
  const [text, setText] = useState(lead.outreachMessage || '')
  const [copied, setCopied] = useState(false)

  useEffect(() => setText(lead.outreachMessage || ''), [lead.outreachMessage])

  useEffect(() => {
    const onKey = (e) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(true)
      setTimeout(() => setCopied(false), 1500)
    } catch { /* clipboard blocked */ }
  }

  const dirty = text !== (lead.outreachMessage || '')

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" role="dialog" aria-modal="true" aria-label={`Message for ${lead.name}`} onClick={(e) => e.stopPropagation()}>
        <header className="modal-head">
          <div>
            <p className="eyebrow">Outreach message</p>
            <h2>{lead.name}</h2>
          </div>
          <button className="btn btn-icon" onClick={onClose} aria-label="Close">✕</button>
        </header>

        <p className="modal-reason"><strong>Why this lead:</strong> {lead.scoreReason}</p>

        {busy && !text ? (
          <div className="skeleton" aria-busy="true">Writing a personalised message…</div>
        ) : (
          <textarea value={text} onChange={(e) => setText(e.target.value)} rows={11} />
        )}

        <footer className="modal-actions">
          <button className="btn" onClick={onRegenerate} disabled={busy}>
            {busy ? 'Generating…' : '↻ Regenerate'}
          </button>
          <div className="spacer" />
          {dirty && <button className="btn" onClick={() => onSave(text)}>Save edits</button>}
          <button className="btn" onClick={copy} disabled={!text}>{copied ? 'Copied ✓' : 'Copy'}</button>
          <button className="btn btn-primary" onClick={() => onMarkContacted(text, dirty)} disabled={!text || lead.status !== 'NEW'}>
            {lead.status === 'NEW' ? 'Mark as contacted' : 'Contacted ✓'}
          </button>
        </footer>
      </div>
    </div>
  )
}
