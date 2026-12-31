import { useCallback, useEffect, useState } from 'react'

const money = value => `₹${Number(value || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`

export default function BudgetPanel({ authHeader, role }) {
  const [budget, setBudget] = useState(null)
  const [amount, setAmount] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const response = await fetch('/api/budget', { headers: { Authorization: authHeader } })
      if (!response.ok) throw new Error((await response.text()) || 'Unable to load budget details.')
      const data = await response.json()
      setBudget(data)
      setAmount(data.configured ? String(data.totalBudget) : '')
    } catch (err) { setError(err.message || 'Unable to load budget details.') }
    finally { setLoading(false) }
  }, [authHeader])

  useEffect(() => { load() }, [load])

  async function save(event) {
    event.preventDefault()
    setSaving(true); setError(''); setMessage('')
    try {
      const response = await fetch('/api/budget', {
        method: 'PUT',
        headers: { Authorization: authHeader, 'Content-Type': 'application/json' },
        body: JSON.stringify({ totalBudget: Number(amount) })
      })
      if (!response.ok) {
        const text = await response.text()
        let detail = text
        try { const parsed = JSON.parse(text); detail = parsed.message || parsed.error || text } catch {}
        throw new Error(detail || 'Unable to update budget.')
      }
      setBudget(await response.json())
      setMessage('Procurement budget saved successfully.')
    } catch (err) { setError(err.message || 'Unable to update budget.') }
    finally { setSaving(false) }
  }

  if (loading) return <div className="content-card budget-panel"><p>Loading procurement budget…</p></div>
  return (
    <section className="content-card budget-panel">
      <div className="card-heading"><div><h3>Procurement Budget</h3><p>Track committed funds and the balance available for new purchase orders.</p></div><button className="view-button" onClick={load}>Refresh</button></div>
      {error && <div className="login-error">{error}</div>}
      {message && <div className="success-message">{message}</div>}
      {!budget?.configured && <p className="form-hint">No procurement budget has been configured. Admin must set the budget before the system can generate new purchase orders.</p>}
      <div className="stats-grid budget-stats">
        <div className="stat-card"><span>Total Budget</span><h2>{money(budget?.totalBudget)}</h2></div>
        <div className="stat-card"><span>Paid / Spent</span><h2>{money(budget?.spentAmount)}</h2></div>
        <div className="stat-card"><span>Reserved for Orders</span><h2>{money(budget?.reservedAmount)}</h2></div>
        <div className="stat-card"><span>Remaining Funds</span><h2>{money(budget?.remainingAmount)}</h2></div>
      </div>
      {role === 'ADMIN' && <form className="budget-config-form" onSubmit={save}>
        <div className="form-field"><label htmlFor="procurement-budget-amount">Set total procurement budget (₹)</label><input id="procurement-budget-amount" type="number" min="0.01" step="0.01" required value={amount} onChange={e => setAmount(e.target.value)} placeholder="Enter total budget" /></div>
        <button className="primary-button" disabled={saving || !amount || Number(amount) <= 0}>{saving ? 'Saving…' : budget?.configured ? 'Update Budget' : 'Configure Budget'}</button>
      </form>}
    </section>
  )
}
