import { useEffect, useState } from 'react'
import { api } from '../api'
import { useCart } from '../CartContext'
import Pager from '../components/Pager'
import { CATEGORIES, money } from '../format'

const EMPTY = { q: '', category: '', minPrice: '', maxPrice: '', location: '' }

export default function Browse() {
  const [filters, setFilters] = useState(EMPTY)
  const [data, setData] = useState(null)
  const [applied, setApplied] = useState(EMPTY)
  const products = data?.items
  const [error, setError] = useState('')
  const [added, setAdded] = useState(null)
  const cart = useCart()

  function search(f = filters, page = 0) {
    setApplied(f)
    const params = new URLSearchParams({ page })
    Object.entries(f).forEach(([k, v]) => v !== '' && params.set(k, v))
    setError('')
    api('/api/buyer/products?' + params.toString())
      .then(setData)
      .catch((e) => setError(e.message))
  }
  useEffect(() => {
    search(EMPTY)
  }, [])

  const set = (name) => (e) => setFilters((f) => ({ ...f, [name]: e.target.value }))

  function onSubmit(e) {
    e.preventDefault()
    search()
  }
  function clearFilters() {
    setFilters(EMPTY)
    search(EMPTY)
  }
  async function addToCart(p) {
    if (!(await cart.add(p))) return
    setAdded(p.id)
    setTimeout(() => setAdded((id) => (id === p.id ? null : id)), 1200)
  }

  return (
    <>
      <h1>Browse Produce</h1>
      <p className="muted">Fresh produce from local farmers.</p>

      <form className="card form-card" onSubmit={onSubmit}>
        <div className="filters">
          <label>
            Search
            <input placeholder="e.g. tomato" value={filters.q} onChange={set('q')} />
          </label>
          <label>
            Category
            <select value={filters.category} onChange={set('category')}>
              <option value="">All</option>
              {Object.entries(CATEGORIES).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </select>
          </label>
          <label>
            Min price
            <input type="number" min="0" step="0.01" value={filters.minPrice} onChange={set('minPrice')} />
          </label>
          <label>
            Max price
            <input type="number" min="0" step="0.01" value={filters.maxPrice} onChange={set('maxPrice')} />
          </label>
          <label>
            Farm location
            <input placeholder="e.g. Cebu" value={filters.location} onChange={set('location')} />
          </label>
        </div>
        <button className="btn btn-primary" style={{ width: 'auto' }}>
          Search
        </button>{' '}
        <button type="button" className="btn btn-ghost" onClick={clearFilters}>
          Clear
        </button>
      </form>

      {(error || cart.error) && <div className="alert alert-error">{error || cart.error}</div>}
      {!products ? (
        <p className="muted">Loading…</p>
      ) : products.length === 0 ? (
        <p className="muted">No produce matches your search.</p>
      ) : (
        <div className="grid">
          {products.map((p) => (
            <article key={p.id} className="card product">
              <span className="badge badge-cat">{CATEGORIES[p.category]}</span>
              <h2>{p.name}</h2>
              <div className="price">
                {money(p.price)} <small>/ {p.unit}</small>
              </div>
              {p.description && <p className="muted">{p.description}</p>}
              <p className="muted" style={{ margin: '0 0 .5rem' }}>
                {p.farmName} · {p.farmLocation}
                <br />
                {p.quantity} {p.unit} available
              </p>
              <button className="btn btn-primary" disabled={cart.busy} onClick={() => addToCart(p)}>
                {added === p.id ? 'Added ✓' : 'Add to cart'}
              </button>
            </article>
          ))}
        </div>
      )}
      <Pager data={data} onPage={(p) => search(applied, p)} />
    </>
  )
}
