import { useEffect, useState } from 'react'
import { api } from '../api'
import Pager from '../components/Pager'
import { CATEGORIES, money } from '../format'

const EMPTY = { name: '', category: 'VEGETABLES', description: '', price: '', unit: 'kg', quantity: '' }

function validate(f) {
  const e = {}
  if (!f.name.trim()) e.name = 'Product name is required'
  if (f.price === '' || Number(f.price) <= 0) e.price = 'Price must be greater than 0'
  else if (!/^\d+(\.\d{1,2})?$/.test(String(f.price))) e.price = 'Price can have at most 2 decimals'
  if (!f.unit.trim()) e.unit = 'Unit is required (for example kg, bunch, piece)'
  if (f.quantity === '' || !Number.isInteger(Number(f.quantity)) || Number(f.quantity) < 0)
    e.quantity = 'Quantity must be a whole number, 0 or more'
  return e
}

export default function MyListings() {
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const products = data?.items
  const [form, setForm] = useState(EMPTY)
  const [editId, setEditId] = useState(null)
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [saving, setSaving] = useState(false)
  const [removing, setRemoving] = useState(null)

  const load = () =>
    api(`/api/farmer/products?page=${page}`)
      .then((d) => (d.items.length === 0 && d.page > 0 ? setPage(d.page - 1) : setData(d)))
      .catch((e) => setError(e.message))
  useEffect(() => {
    load()
  }, [page])

  const set = (name) => (e) => {
    setSuccess('')
    setForm((f) => ({ ...f, [name]: e.target.value }))
  }

  function startEdit(p) {
    setEditId(p.id)
    setErrors({})
    setError('')
    setSuccess('')
    setForm({
      name: p.name,
      category: p.category,
      description: p.description || '',
      price: String(p.price),
      unit: p.unit,
      quantity: String(p.quantity),
    })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  function reset() {
    setEditId(null)
    setForm(EMPTY)
    setErrors({})
  }

  async function submit(e) {
    e.preventDefault()
    setError('')
    setSuccess('')
    const v = validate(form)
    setErrors(v)
    if (Object.keys(v).length) return
    setSaving(true)
    try {
      const body = { ...form, price: Number(form.price), quantity: Number(form.quantity) }
      if (editId) await api(`/api/farmer/products/${editId}`, { method: 'PUT', body })
      else await api('/api/farmer/products', { method: 'POST', body })
      setSuccess(editId ? 'Listing updated.' : 'Listing added.')
      reset()
      await load()
    } catch (err) {
      setError(err.message)
      setErrors(err.errors || {})
    } finally {
      setSaving(false)
    }
  }

  async function remove(p) {
    if (!window.confirm(`Remove "${p.name}" from the marketplace?`)) return
    setError('')
    setRemoving(p.id)
    try {
      await api(`/api/farmer/products/${p.id}`, { method: 'DELETE' })
      if (editId === p.id) reset()
      setSuccess('Listing removed.')
      await load()
    } catch (err) {
      setError(err.message)
    } finally {
      setRemoving(null)
    }
  }

  const field = (name, label, props = {}) => (
    <label>
      {label}
      <input className={errors[name] ? 'invalid' : ''} value={form[name]} onChange={set(name)} {...props} />
      {errors[name] && <span className="field-error">{errors[name]}</span>}
    </label>
  )

  return (
    <>
      <h1>My Listings</h1>
      <p className="muted">Add the produce you sell. Buyers see a listing only while it has stock.</p>

      <form className="card form-card" onSubmit={submit} noValidate>
        <h2>{editId ? 'Edit listing' : 'Add a listing'}</h2>
        {error && <div className="alert alert-error">{error}</div>}
        {success && <div className="alert alert-success">{success}</div>}
        <div className="two-col">
          {field('name', 'Product name', { maxLength: 120 })}
          <label>
            Category
            <select value={form.category} onChange={set('category')}>
              {Object.entries(CATEGORIES).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </select>
          </label>
        </div>
        <div className="two-col">
          {field('price', 'Price per unit (₱)', { inputMode: 'decimal' })}
          {field('unit', 'Unit (kg, bunch, piece…)', { maxLength: 20 })}
        </div>
        {field('quantity', 'Quantity in stock', { inputMode: 'numeric' })}
        <label>
          Description (optional)
          <input value={form.description} onChange={set('description')} maxLength={1000} />
        </label>
        <button className="btn btn-primary" disabled={saving} style={{ width: 'auto' }}>
          {saving ? 'Saving…' : editId ? 'Save changes' : 'Add listing'}
        </button>{' '}
        {editId && (
          <button type="button" className="btn btn-ghost" onClick={reset}>
            Cancel edit
          </button>
        )}
      </form>

      <section className="card">
        <h2>Your listings</h2>
        {!products ? (
          <p className="muted">Loading…</p>
        ) : products.length === 0 ? (
          <p className="muted">No listings yet. Add your first product above.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Product</th>
                  <th>Category</th>
                  <th>Price</th>
                  <th>Stock</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {products.map((p) => (
                  <tr key={p.id}>
                    <td>{p.name}</td>
                    <td>{CATEGORIES[p.category]}</td>
                    <td>
                      {money(p.price)} / {p.unit}
                    </td>
                    <td>{p.quantity === 0 ? <span className="badge badge-out">Sold out</span> : `${p.quantity} ${p.unit}`}</td>
                    <td style={{ whiteSpace: 'nowrap' }}>
                      <button className="btn btn-ghost" onClick={() => startEdit(p)}>
                        Edit
                      </button>{' '}
                      <button className="btn btn-ghost" disabled={removing === p.id} onClick={() => remove(p)}>
                        Remove
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <Pager data={data} onPage={setPage} />
      </section>
    </>
  )
}
