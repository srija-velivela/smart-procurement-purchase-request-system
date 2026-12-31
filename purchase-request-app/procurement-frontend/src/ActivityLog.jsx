import { useCallback, useEffect, useMemo, useState } from 'react'

export default function ActivityLog({ authHeader }) {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [type, setType] = useState('ALL')
  const [date, setDate] = useState('')

  const load = useCallback(async () => {
    setLoading(true); setError('')
    try {
      const response = await fetch('/api/notifications/history', { headers: { Authorization: authHeader } })
      if (!response.ok) {
        const body = await response.text()
        throw new Error(body || `Request failed (${response.status})`)
      }
      const data = await response.json()
      setItems(Array.isArray(data) ? data : [])
    } catch (err) { setError(err.message || 'Unable to load activity history.') }
    finally { setLoading(false) }
  }, [authHeader])

  useEffect(() => { load() }, [load])

  const types = useMemo(() => [...new Set(items.map(item => item.type).filter(Boolean))].sort(), [items])
  const filtered = useMemo(() => items.filter(item => {
    const term = search.trim().toLowerCase()
    const matchesText = !term || `${item.title} ${item.message} ${item.type}`.toLowerCase().includes(term)
    const matchesType = type === 'ALL' || item.type === type
    const matchesDate = !date || (item.createdAt && item.createdAt.slice(0, 10) === date)
    return matchesText && matchesType && matchesDate
  }), [items, search, type, date])

  return <div className="activity-log-page">
    <div className="content-card">
      <div className="card-heading"><div><h3>Activity Log</h3><p>Historical notifications received by Admin. Recent notifications remain available in the bell.</p></div><button className="refresh-button" onClick={load}>Refresh</button></div>
      <div className="activity-log-filters">
        <input aria-label="Search activity" placeholder="Search activities…" value={search} onChange={e => setSearch(e.target.value)} />
        <select aria-label="Filter by category" value={type} onChange={e => setType(e.target.value)}><option value="ALL">All categories</option>{types.map(value => <option key={value} value={value}>{value.replaceAll('_', ' ')}</option>)}</select>
        <input aria-label="Filter by date" type="date" value={date} onChange={e => setDate(e.target.value)} />
        <button className="refresh-button" onClick={() => { setSearch(''); setType('ALL'); setDate('') }}>Clear filters</button>
      </div>
      {error && <div className="login-error">{error}</div>}
      {loading ? <p className="no-records">Loading activity history…</p> : filtered.length === 0 ? <p className="no-records">No activities match your filters.</p> : <div className="table-wrapper"><table className="request-table"><thead><tr><th>Activity</th><th>Category</th><th>Date &amp; time</th><th>Read status</th></tr></thead><tbody>{filtered.map(item => <tr key={item.notificationId}><td><strong>{item.title}</strong><small>{item.message}</small></td><td>{item.type?.replaceAll('_', ' ') || '—'}</td><td>{item.createdAt ? new Date(item.createdAt).toLocaleString('en-IN') : '—'}</td><td><span className={`request-status ${item.unread ? 'pending' : 'approved'}`}>{item.unread ? 'UNREAD' : 'READ'}</span></td></tr>)}</tbody></table></div>}
      <p className="form-hint">Showing {filtered.length} of {items.length} stored notification records. This history does not mark notifications as read.</p>
    </div>
  </div>
}
