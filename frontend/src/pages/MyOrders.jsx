import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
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
  const [params, setParams] = useSearchParams()

  const load = () => api(`/api/buyer/orders?page=${page}`).then(setData).catch((e) => setError(e.message))
  useEffect(() => {
    load()
  }, [page])

  useEffect(() => {
    const id = params.get('paid')
    if (!id) return
    setParams({}, { replace: true })
    verify(id)
  }, [])

  async function pay(o) {
    setError('')
    setSuccess('')
    setBusy(o.id)
    try {
      const { checkoutUrl } = await api(`/api/buyer/orders/${o.id}/payment`, { method: 'POST' })
      window.location.assign(checkoutUrl)
    } catch (e) {
      setError(e.message)
      await load()
      setBusy(null)
    }
  }

  async function verify(id) {
    setError('')
    setSuccess('')
    setBusy(Number(id))
    try {
      const order = await api(`/api/buyer/orders/${encodeURIComponent(id)}/payment/verify`, { method: 'POST' })
      if (order.paymentStatus === 'PAID') setSuccess(`Payment received for order #${order.id}.`)
      else setError(`Payment for order #${order.id} is not confirmed yet. Check again shortly.`)
    } catch (e) {
      setError(e.message)
    }
    await load()
    setBusy(null)
  }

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
              <>
                {o.status !== 'CANCELLED' && o.paymentStatus !== 'PAID' && (
                  <button className="btn btn-primary" style={{ width: 'auto', margin: 0 }} disabled={busy === o.id} onClick={() => pay(o)}>
                    {busy === o.id ? 'Please wait…' : 'Pay online'}
                  </button>
                )}{' '}
                {o.paymentStatus === 'PENDING' && (
                  <button className="btn btn-ghost" disabled={busy === o.id} onClick={() => verify(o.id)}>
                    Check payment
                  </button>
                )}{' '}
                {o.status === 'PLACED' && o.paymentStatus !== 'PAID' && (
                  <button className="btn btn-ghost" disabled={busy === o.id} onClick={() => cancel(o)}>
                    Cancel order
                  </button>
                )}
              </>
            }
          />
        ))
      )}
      <Pager data={data} onPage={setPage} />
    </>
  )
}
