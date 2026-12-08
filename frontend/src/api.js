export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')

async function request(path, options = {}) {
  const res = await fetch(`${API_URL}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  if (!res.ok) {
    let msg = `Request failed (${res.status})`
    try {
      const body = await res.json()
      if (body.error) msg = body.error
    } catch { /* not JSON */ }
    throw new Error(msg)
  }
  return res.status === 204 ? null : res.json()
}

export const api = {
  health: () => request('/api/health'),
  search: (businessType, city, offering) =>
    request('/api/searches', { method: 'POST', body: JSON.stringify({ businessType, city, offering }) }),
  leads: () => request('/api/leads'),
  setStatus: (id, status) =>
    request(`/api/leads/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
  draft: (id, senderName) =>
    request(`/api/leads/${id}/outreach`, { method: 'POST', body: JSON.stringify({ senderName }) }),
  saveMessage: (id, message) =>
    request(`/api/leads/${id}/outreach`, { method: 'PATCH', body: JSON.stringify({ message }) }),
  remove: (id) => request(`/api/leads/${id}`, { method: 'DELETE' }),
  exportUrl: (status) => `${API_URL}/api/leads/export.csv${status ? `?status=${status}` : ''}`,
}
