import { useCallback, useEffect, useMemo, useState } from 'react'
import { api } from './api.js'
import LeadCard, { STATUSES, STATUS_LABEL } from './components/LeadCard.jsx'
import MessageModal from './components/MessageModal.jsx'

const SUGGESTIONS = [
  { businessType: 'dental clinics', city: 'Hyderabad' },
  { businessType: 'gyms', city: 'Pune' },
  { businessType: 'bakeries', city: 'Bengaluru' },
]

function readPref(key, fallback) {
  try { return localStorage.getItem(key) ?? fallback } catch { return fallback }
}
function writePref(key, value) {
  try { localStorage.setItem(key, value) } catch { /* storage unavailable */ }
}

export default function App() {
  const [health, setHealth] = useState(null)
  const [backendDown, setBackendDown] = useState(false)
  const [leads, setLeads] = useState([])
  const [form, setForm] = useState({
    businessType: '',
    city: '',
    offering: readPref('ls.offering', 'website design and digital marketing'),
  })
  const [senderName, setSenderName] = useState(readPref('ls.sender', ''))
  const [searching, setSearching] = useState(false)
  const [lastSearch, setLastSearch] = useState(null)
  const [filter, setFilter] = useState('ALL')
  const [hotOnly, setHotOnly] = useState(false)
  const [query, setQuery] = useState('')
  const [activeLead, setActiveLead] = useState(null)
  const [drafting, setDrafting] = useState(false)
  const [toast, setToast] = useState(null)

  const notify = useCallback((msg, kind = 'error') => {
    setToast({ msg, kind })
    setTimeout(() => setToast(null), 3500)
  }, [])

  useEffect(() => {
    api.health().then(setHealth).catch(() => setBackendDown(true))
    api.leads().then(setLeads).catch(() => {})
  }, [])

  useEffect(() => writePref('ls.offering', form.offering), [form.offering])
  useEffect(() => writePref('ls.sender', senderName), [senderName])

  const replaceLead = (updated) => {
    setLeads((all) => all.map((l) => (l.id === updated.id ? updated : l)))
    setActiveLead((cur) => (cur && cur.id === updated.id ? updated : cur))
  }

  const runSearch = async (e) => {
    e?.preventDefault()
    if (!form.businessType.trim() || !form.city.trim()) return
    setSearching(true)
    try {
      const found = await api.search(form.businessType, form.city, form.offering)
      const all = await api.leads()
      setLeads(all)
      setLastSearch({ ...form, count: found.length, hot: found.filter((l) => l.score >= 75).length })
      setFilter('ALL')
      if (found.length === 0) notify('No businesses found. Try a broader type or a bigger city.', 'info')
    } catch (err) {
      notify(err.message)
    } finally {
      setSearching(false)
    }
  }

  const changeStatus = async (lead, status) => {
    try {
      replaceLead(await api.setStatus(lead.id, status))
    } catch (err) { notify(err.message) }
  }

  const deleteLead = async (lead) => {
    if (!window.confirm(`Remove ${lead.name} from your leads?`)) return
    try {
      await api.remove(lead.id)
      setLeads((all) => all.filter((l) => l.id !== lead.id))
    } catch (err) { notify(err.message) }
  }

  const generate = async (lead) => {
    setDrafting(true)
    try {
      replaceLead(await api.draft(lead.id, senderName))
    } catch (err) { notify(err.message) }
    finally { setDrafting(false) }
  }

  const openDraft = (lead) => {
    setActiveLead(lead)
    if (!lead.outreachMessage) generate(lead)
  }

  const saveMessage = async (text) => {
    try {
      replaceLead(await api.saveMessage(activeLead.id, text))
      notify('Message saved', 'success')
    } catch (err) { notify(err.message) }
  }

  const markContacted = async (text, dirty) => {
    try {
      if (dirty) await api.saveMessage(activeLead.id, text)
      replaceLead(await api.setStatus(activeLead.id, 'CONTACTED'))
      notify('Marked as contacted', 'success')
    } catch (err) { notify(err.message) }
  }

  const stats = useMemo(() => ({
    total: leads.length,
    hot: leads.filter((l) => l.score >= 75).length,
    contacted: leads.filter((l) => ['CONTACTED', 'REPLIED'].includes(l.status)).length,
    won: leads.filter((l) => l.status === 'WON').length,
  }), [leads])

  const visible = useMemo(() => {
    const q = query.trim().toLowerCase()
    return leads.filter((l) =>
      (filter === 'ALL' || l.status === filter) &&
      (!hotOnly || l.score >= 75) &&
      (!q || `${l.name} ${l.address} ${l.businessType} ${l.city}`.toLowerCase().includes(q)))
  }, [leads, filter, hotOnly, query])

  const countFor = (s) => (s === 'ALL' ? leads.length : leads.filter((l) => l.status === s).length)

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <span className="logo" aria-hidden="true" />
          <div>
            <h1>LeadScout</h1>
            <p>Find, score and contact local businesses that need what you sell.</p>
          </div>
        </div>
        <div className="mode">
          {backendDown && <span className="pill pill-bad">Backend offline</span>}
          {health && (
            <>
              <span className={`pill ${health.placesMode === 'live' ? 'pill-ok' : 'pill-demo'}`}>
                {health.placesMode === 'live' ? 'Live · Google Places' : 'Demo data'}
              </span>
              <span className={`pill ${health.aiEnabled ? 'pill-ok' : 'pill-demo'}`}>
                {health.aiEnabled ? `AI · ${health.aiModel}` : 'Rule-based scoring'}
              </span>
            </>
          )}
        </div>
      </header>

      {health?.placesMode === 'demo' && (
        <div className="banner">
          You're in <strong>demo mode</strong>: businesses are fictional sample data.
          Add a Google Places API key on the backend to find real businesses.
        </div>
      )}

      <section className="search-card">
        <form onSubmit={runSearch} className="search-form">
          <label>
            <span>Business type</span>
            <input
              value={form.businessType}
              onChange={(e) => setForm({ ...form, businessType: e.target.value })}
              placeholder="e.g. dental clinics" required maxLength={80}
            />
          </label>
          <label>
            <span>City or area</span>
            <input
              value={form.city}
              onChange={(e) => setForm({ ...form, city: e.target.value })}
              placeholder="e.g. Hyderabad" required maxLength={80}
            />
          </label>
          <label className="wide">
            <span>What do you sell?</span>
            <input
              value={form.offering}
              onChange={(e) => setForm({ ...form, offering: e.target.value })}
              placeholder="e.g. website design" maxLength={120}
            />
          </label>
          <label>
            <span>Your name (signs messages)</span>
            <input value={senderName} onChange={(e) => setSenderName(e.target.value)} placeholder="e.g. Ravi" maxLength={60} />
          </label>
          <button className="btn btn-primary btn-lg" disabled={searching}>
            {searching ? <><span className="spinner" /> Finding & scoring…</> : 'Find leads'}
          </button>
        </form>
        <div className="suggestions">
          <span>Try:</span>
          {SUGGESTIONS.map((s) => (
            <button key={s.businessType} type="button" className="link"
              onClick={() => setForm({ ...form, ...s })}>
              {s.businessType} in {s.city}
            </button>
          ))}
        </div>
        {lastSearch && (
          <p className="search-result">
            Found <strong>{lastSearch.count}</strong> {lastSearch.businessType} in {lastSearch.city},{' '}
            <strong>{lastSearch.hot}</strong> hot leads.
          </p>
        )}
      </section>

      <section className="stats" aria-label="Pipeline summary">
        <div className="stat"><span>{stats.total}</span><p>Total leads</p></div>
        <div className="stat stat-hot"><span>{stats.hot}</span><p>Hot leads (75+)</p></div>
        <div className="stat"><span>{stats.contacted}</span><p>In conversation</p></div>
        <div className="stat stat-won"><span>{stats.won}</span><p>Won</p></div>
      </section>

      <section className="toolbar">
        <div className="tabs" role="tablist">
          {['ALL', ...STATUSES].map((s) => (
            <button key={s} role="tab" aria-selected={filter === s}
              className={`tab ${filter === s ? 'active' : ''}`} onClick={() => setFilter(s)}>
              {s === 'ALL' ? 'All' : STATUS_LABEL[s]} <em>{countFor(s)}</em>
            </button>
          ))}
        </div>
        <div className="tools">
          <label className="toggle">
            <input type="checkbox" checked={hotOnly} onChange={(e) => setHotOnly(e.target.checked)} />
            Hot only
          </label>
          <input className="filter" placeholder="Filter by name or area" value={query} onChange={(e) => setQuery(e.target.value)} />
          <a className="btn" href={api.exportUrl(filter === 'ALL' ? null : filter)}>Export CSV</a>
        </div>
      </section>

      <section className="leads">
        {visible.map((l) => (
          <LeadCard key={l.id} lead={l} onStatus={changeStatus} onDraft={openDraft} onDelete={deleteLead} />
        ))}
        {visible.length === 0 && (
          <div className="empty">
            {leads.length === 0
              ? <><h3>No leads yet</h3><p>Search for a business type and city above to find your first leads.</p></>
              : <p>No leads match these filters.</p>}
          </div>
        )}
      </section>

      <footer className="foot">
        Uses only public business listings. Always follow anti-spam rules and respect opt-outs when contacting leads.
      </footer>

      {activeLead && (
        <MessageModal
          lead={activeLead}
          busy={drafting}
          onClose={() => setActiveLead(null)}
          onRegenerate={() => generate(activeLead)}
          onSave={saveMessage}
          onMarkContacted={markContacted}
        />
      )}

      {toast && <div className={`toast toast-${toast.kind}`} role="status">{toast.msg}</div>}
    </div>
  )
}
