import { createContext, useContext, useEffect, useState } from 'react'
import { useAuth } from './AuthContext'

// The cart lives in the browser (localStorage, one cart per buyer). Only product ids and quantities are
// sent at checkout; the server re-reads prices and stock from the database.
const CartContext = createContext(null)
const keyFor = (user) => (user ? `farmlink-cart-${user.id}` : null)

function load(key) {
  try {
    return key ? JSON.parse(localStorage.getItem(key)) || [] : []
  } catch {
    return []
  }
}

export function CartProvider({ children }) {
  const { user } = useAuth()
  const key = user?.role === 'BUYER' ? keyFor(user) : null
  const [items, setItems] = useState([])

  useEffect(() => setItems(load(key)), [key])
  useEffect(() => {
    if (!key) return
    try {
      localStorage.setItem(key, JSON.stringify(items))
    } catch {
      /* storage unavailable: cart still works for this page view */
    }
  }, [items, key])

  // item = { productId, name, unit, price, farmName, max, quantity }
  function add(product, qty = 1) {
    setItems((cur) => {
      const hit = cur.find((i) => i.productId === product.id)
      const max = product.quantity
      if (hit) {
        return cur.map((i) =>
          i.productId === product.id ? { ...i, max, price: product.price, quantity: Math.min(max, i.quantity + qty) } : i
        )
      }
      return [
        ...cur,
        {
          productId: product.id,
          name: product.name,
          unit: product.unit,
          price: product.price,
          farmName: product.farmName,
          max,
          quantity: Math.min(max, qty),
        },
      ]
    })
  }
  const setQty = (id, quantity) =>
    setItems((cur) => cur.map((i) => (i.productId === id ? { ...i, quantity: Math.max(1, Math.min(i.max, quantity)) } : i)))
  const remove = (id) => setItems((cur) => cur.filter((i) => i.productId !== id))
  const clear = () => setItems([])
  const count = items.reduce((n, i) => n + i.quantity, 0)
  const total = items.reduce((n, i) => n + i.quantity * i.price, 0)

  return <CartContext.Provider value={{ items, add, setQty, remove, clear, count, total }}>{children}</CartContext.Provider>
}

export const useCart = () => useContext(CartContext)
