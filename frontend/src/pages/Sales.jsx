import { useEffect, useState } from 'react'
import { api } from '../api'
import { money } from '../format'

export default function Sales() {
  const [s, setS] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => {
    api('/api/farmer/sales').then(setS).catch((e) => setError(e.message))
  }, [])

  if (error) return <div className="alert alert-error">{error}</div>
  if (!s) return <p className="muted">Loading…</p>

  return (
    <>
      <h1>Sales</h1>
      <p className="muted">Revenue counts completed orders only.</p>
      <div className="stats">
        <div className="card stat"><div className="stat-value">{money(s.totalRevenue)}</div>Revenue</div>
        <div className="card stat"><div className="stat-value">{s.completedOrders}</div>Completed orders</div>
        <div className="card stat"><div className="stat-value">{s.openOrders}</div>Open orders</div>
        <div className="card stat"><div className="stat-value">{s.activeListings}</div>Active listings</div>
      </div>
      <section className="card">
        <h2>Top products</h2>
        {s.topProducts.length === 0 ? (
          <p className="muted">No completed sales yet.</p>
        ) : (
          <table>
            <thead><tr><th>Product</th><th>Sold</th><th>Revenue</th></tr></thead>
            <tbody>
              {s.topProducts.map((t) => (
                <tr key={t.productName}>
                  <td>{t.productName}</td>
                  <td>{t.quantitySold} {t.unit}</td>
                  <td>{money(t.revenue)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  )
}
