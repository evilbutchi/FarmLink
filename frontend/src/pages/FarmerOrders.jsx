import { useEffect, useState } from 'react'
import { api } from '../api'
import OrderCard from '../components/OrderCard'
import Pager from '../components/Pager'
import { STATUS_LABEL } from '../format'

const NEXT = {
  PLACED: { to: 'CONFIRMED', label: 'Confirm order' },
  CONFIRMED: { to: 'READY', label: 'Mark ready' },
  READY: { to: 'COMPLETED', label: 'Mark completed' },
}

export default function FarmerOrders() {
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const orders = data?.items
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [busy, setBusy] = useState(null)

  const load = () => api(`/api/farmer/orders?page=${page}`).then(setData).catch((e) => setError(e.message))
  useEffect(() => {
    load()
  }, [page])

  async function setStatus(o, status) {
    if (status === 'CANCELLED' && !window.confirm(`Cancel order #${o.id}? The stock will be returned.`)) return
    setError('')
    setSuccess('')
    setBusy(o.id)
    try {
      await api(`/api/farmer/orders/${o.id}/status`, { method: 'POST', body: { status } })
      setSuccess(`Order #${o.id} is now ${STATUS_LABEL[status].toLowerCase()}.`)
    } catch (e) {
      setError(e.message)
    }
    await load()
    setBusy(null)
  }

  return (
    <>
      <h1>Orders</h1>
      <p className="muted">Move each order through Placed → Confirmed → Ready → Completed.</p>
      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}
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
                      <button className="btn btn-primary" style={{ width: 'auto', margin: 0 }} disabled={busy === o.id} onClick={() => setStatus(o, next.to)}>
                        {next.label}
                      </button>
                    )}{' '}
                    {canCancel && (
                      <button className="btn btn-ghost" disabled={busy === o.id} onClick={() => setStatus(o, 'CANCELLED')}>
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
      <Pager data={data} onPage={setPage} />
    </>
  )
}
