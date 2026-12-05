import { useEffect, useState } from 'react'
import { api } from '../api'
import OrderCard from '../components/OrderCard'
import Pager from '../components/Pager'

export default function MyOrders() {
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const orders = data?.items
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [busy, setBusy] = useState(null)

  const load = () => api(`/api/buyer/orders?page=${page}`).then(setData).catch((e) => setError(e.message))
  useEffect(() => {
    load()
  }, [page])

  async function cancel(o) {
    if (!window.confirm(`Cancel order #${o.id}?`)) return
    setError('')
    setSuccess('')
    setBusy(o.id)
    try {
      await api(`/api/buyer/orders/${o.id}/cancel`, { method: 'POST' })
      setSuccess(`Order #${o.id} was cancelled.`)
    } catch (e) {
      setError(e.message)
    }
    await load()
    setBusy(null)
  }

  return (
    <>
      <h1>My Orders</h1>
      <p className="muted">Track your orders. You can cancel while the farmer has not confirmed yet.</p>
      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}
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
                <button className="btn btn-ghost" disabled={busy === o.id} onClick={() => cancel(o)}>
                  Cancel order
                </button>
              )
            }
          />
        ))
      )}
      <Pager data={data} onPage={setPage} />
    </>
  )
}
