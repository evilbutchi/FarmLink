import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import { useAuth } from '../AuthContext'
import { useCart } from '../CartContext'
import { money } from '../format'

export default function Cart() {
  const cart = useCart()
  const { user } = useAuth()
  const [address, setAddress] = useState(user.deliveryAddress || '')
  const [note, setNote] = useState('')
  const [error, setError] = useState('')
  const [errors, setErrors] = useState({})
  const [placing, setPlacing] = useState(false)
  const [placed, setPlaced] = useState(null)

  async function checkout(e) {
    e.preventDefault()
    setError('')
    const errs = {}
    if (!address.trim()) errs.deliveryAddress = 'Delivery address is required'
    setErrors(errs)
    if (Object.keys(errs).length) return
    setPlacing(true)
    try {
      const orders = await api('/api/buyer/orders', {
        method: 'POST',
        body: {
          items: cart.items.map((i) => ({ productId: i.productId, quantity: i.quantity })),
          deliveryAddress: address,
          note,
        },
      })
      cart.clear()
      setPlaced(orders)
    } catch (err) {
      setError(err.message)
      setErrors(err.errors || {})
    } finally {
      setPlacing(false)
    }
  }

  if (placed)
    return (
      <>
        <h1>Order placed</h1>
        <div className="alert alert-success">
          {placed.length === 1 ? 'Your order was sent to the farmer.' : `Your cart was split into ${placed.length} orders, one per farm.`}
        </div>
        <Link className="btn btn-primary" style={{ display: 'inline-block', width: 'auto' }} to="/buyer/orders">
          View my orders
        </Link>
      </>
    )

  return (
    <>
      <h1>Cart</h1>
      {cart.items.length === 0 ? (
        <p className="muted">
          Your cart is empty. <Link to="/buyer/browse">Browse produce</Link>
        </p>
      ) : (
        <>
          <section className="card">
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Product</th>
                    <th>Price</th>
                    <th>Qty</th>
                    <th>Subtotal</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {cart.items.map((i) => (
                    <tr key={i.productId}>
                      <td>
                        {i.name}
                        <br />
                        <small className="muted">{i.farmName}</small>
                      </td>
                      <td>
                        {money(i.price)} / {i.unit}
                      </td>
                      <td>
                        <input
                          type="number"
                          min="1"
                          max={i.max}
                          value={i.quantity}
                          style={{ width: '5rem', margin: 0 }}
                          onChange={(e) => cart.setQty(i.productId, parseInt(e.target.value, 10) || 1)}
                        />
                      </td>
                      <td>{money(i.price * i.quantity)}</td>
                      <td>
                        <button className="btn btn-ghost" onClick={() => cart.remove(i.productId)}>
                          Remove
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <p className="row-between" style={{ marginBottom: 0 }}>
              <strong>Estimated total</strong>
              <strong>{money(cart.total)}</strong>
            </p>
          </section>

          <form className="card form-card" onSubmit={checkout} noValidate>
            <h2>Checkout</h2>
            {error && <div className="alert alert-error">{error}</div>}
            <label>
              Delivery address
              <input
                className={errors.deliveryAddress ? 'invalid' : ''}
                value={address}
                onChange={(e) => setAddress(e.target.value)}
                maxLength={250}
              />
              {errors.deliveryAddress && <span className="field-error">{errors.deliveryAddress}</span>}
            </label>
            <label>
              Note for the farmer (optional)
              <input value={note} onChange={(e) => setNote(e.target.value)} maxLength={300} />
            </label>
            <p className="hint">Final prices and stock are confirmed by the server when you place the order.</p>
            <button className="btn btn-primary" disabled={placing} style={{ width: 'auto' }}>
              {placing ? 'Placing order…' : 'Place order'}
            </button>
          </form>
        </>
      )}
    </>
  )
}
