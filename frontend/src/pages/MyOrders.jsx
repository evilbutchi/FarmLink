import { useEffect, useState } from 'react'
import { api } from '../api'
import OrderCard from '../components/OrderCard'

export default function MyOrders() {
  const [orders, setOrders] = useState(null)
  const [error, setError] = useState('')

  const load = () => api('/api/buyer/orders').then(setOrders).catch((e) => setError(e.message))
  useEffect(() => {
    load()
  }, [])

  async function cancel(o) {
    if (!window.confirm(`Cancel order #${o.id}?`)) return
    setError('')
    try {
      await api(`/api/buyer/orders/${o.id}/cancel`, { method: 'POST' })
    } catch (e) {
      setError(e.message)
    }
    load()
  }

  return (
    <>
      <h1>My Orders</h1>
      <p className="muted">Track your orders. You can cancel while the farmer has not confirmed yet.</p>
      {error && <div className="alert alert-error">{error}</div>}
      {!orders ? (
        <p className="muted">Loading…</p>
      ) : orders.length === 0 ? (
        <p className="muted">You have not placed any orders yet.</p>
      ) : (
        orders.map((o) => (
          <OrderCard
            key={o.id}
            order={o}
            role="BUYER"
            actions={
              o.status === 'PLACED' && (
                <button className="btn btn-ghost" onClick={() => cancel(o)}>
                  Cancel order
                </button>
              )
            }
          />
        ))
      )}
    </>
  )
}
