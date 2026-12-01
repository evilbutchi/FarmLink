import { useEffect, useState } from 'react'
import { api } from '../api'
import OrderCard from '../components/OrderCard'

const NEXT = {
  PLACED: { to: 'CONFIRMED', label: 'Confirm order' },
  CONFIRMED: { to: 'READY', label: 'Mark ready' },
  READY: { to: 'COMPLETED', label: 'Mark completed' },
}

export default function FarmerOrders() {
  const [orders, setOrders] = useState(null)
  const [error, setError] = useState('')

  const load = () => api('/api/farmer/orders').then(setOrders).catch((e) => setError(e.message))
  useEffect(() => {
    load()
  }, [])

  async function setStatus(o, status) {
    if (status === 'CANCELLED' && !window.confirm(`Cancel order #${o.id}? The stock will be returned.`)) return
    setError('')
    try {
      await api(`/api/farmer/orders/${o.id}/status`, { method: 'POST', body: { status } })
    } catch (e) {
      setError(e.message)
    }
    load()
  }

  return (
    <>
      <h1>Orders</h1>
      <p className="muted">Move each order through Placed → Confirmed → Ready → Completed.</p>
      {error && <div className="alert alert-error">{error}</div>}
      {!orders ? (
        <p className="muted">Loading…</p>
      ) : orders.length === 0 ? (
        <p className="muted">No orders yet.</p>
      ) : (
        orders.map((o) => {
          const next = NEXT[o.status]
          const canCancel = o.status === 'PLACED' || o.status === 'CONFIRMED'
          return (
            <OrderCard
              key={o.id}
              order={o}
              role="FARMER"
              actions={
                (next || canCancel) && (
                  <>
                    {next && (
                      <button className="btn btn-primary" style={{ width: 'auto', margin: 0 }} onClick={() => setStatus(o, next.to)}>
                        {next.label}
                      </button>
                    )}{' '}
                    {canCancel && (
                      <button className="btn btn-ghost" onClick={() => setStatus(o, 'CANCELLED')}>
                        Cancel order
                      </button>
                    )}
                  </>
                )
              }
            />
          )
        })
      )}
    </>
  )
}
