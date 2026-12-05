import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { api } from './api'
import { useAuth } from './AuthContext'

const CartContext = createContext(null)
const EMPTY = { items: [], total: 0 }

export function CartProvider({ children }) {
  const { user } = useAuth()
  const buyerId = user?.role === 'BUYER' ? user.id : null
  const [cart, setCart] = useState(EMPTY)
  const [loading, setLoading] = useState(false)
  const [pending, setPending] = useState(0)
  const [error, setError] = useState('')
  const queue = useRef(Promise.resolve())

  const refresh = useCallback(async () => {
    setLoading(true)
    try {
      setCart(await api('/api/buyer/cart'))
      setError('')
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    setCart(EMPTY)
    setError('')
    if (buyerId) refresh()
  }, [buyerId, refresh])

  function change(request) {
    setPending((n) => n + 1)
    const run = queue.current.then(async () => {
      try {
        setCart(await request())
        setError('')
        return true
      } catch (e) {
        setError(e.message)
        return false
      } finally {
        setPending((n) => n - 1)
      }
    })
    queue.current = run
    return run
  }

  const setQty = (productId, quantity) =>
    change(() => api(`/api/buyer/cart/${productId}`, { method: 'PUT', body: { quantity } }))

  const add = (product) => {
    const current = cart.items.find((i) => i.productId === product.id)
    return setQty(product.id, (current?.quantity || 0) + 1)
  }

  const remove = (productId) => change(() => api(`/api/buyer/cart/${productId}`, { method: 'DELETE' }))

  const clear = () => setCart(EMPTY)
  const count = cart.items.reduce((n, i) => n + i.quantity, 0)

  return (
    <CartContext.Provider
      value={{ items: cart.items, total: cart.total, count, loading, busy: pending > 0, error, add, setQty, remove, clear, refresh }}
    >
      {children}
    </CartContext.Provider>
  )
}

export const useCart = () => useContext(CartContext)
