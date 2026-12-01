import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'

const BUYER_TYPE = { HOUSEHOLD: 'Household', RESTAURANT: 'Small restaurant', STORE: 'Store' }

const UPCOMING = {
  FARMER: [['/farmer/listings', 'Manage my listings'], ['/farmer/orders', 'Process orders'], ['/farmer/sales', 'View sales']],
  BUYER: [['/buyer/browse', 'Browse and search produce'], ['/buyer/cart', 'Open my cart'], ['/buyer/orders', 'Track my orders']],
}

/** Shared dashboard for FARMER and BUYER. Data comes from the role-protected backend endpoint. */
export default function ProfileDashboard({ role }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api(role === 'FARMER' ? '/api/farmer/dashboard' : '/api/buyer/dashboard')
      .then(setData)
      .catch((e) => setError(e.message))
  }, [role])

  if (error) return <div className="alert alert-error">{error}</div>
  if (!data) return <p className="muted">Loading dashboard…</p>

  const p = data.profile
  const rows =
    role === 'FARMER'
      ? [
          ['Farm name', p.farmName],
          ['Farm location', p.farmLocation],
          ['Email', p.email],
          ['Phone', p.phone || '—'],
        ]
      : [
          ['Buyer type', BUYER_TYPE[p.buyerType] || '—'],
          ['Delivery address', p.deliveryAddress || '—'],
          ['Email', p.email],
          ['Phone', p.phone || '—'],
        ]

  return (
    <>
      <h1>{role === 'FARMER' ? 'Farmer Dashboard' : 'Buyer Dashboard'}</h1>
      <p className="muted">{data.welcome}</p>

      <div className="grid">
        <section className="card">
          <h2>Your profile</h2>
          <dl className="details">
            {rows.map(([k, v]) => (
              <div key={k}>
                <dt>{k}</dt>
                <dd>{v}</dd>
              </div>
            ))}
            <div>
              <dt>Member since</dt>
              <dd>{new Date(p.createdAt).toLocaleDateString()}</dd>
            </div>
          </dl>
          <p style={{ marginBottom: 0 }}>
            <Link to="/profile">Edit profile or change password</Link>
          </p>
        </section>

        <section className="card">
          <h2>Quick links</h2>
          <ul className="plain">
            {UPCOMING[role].map(([to, label]) => (
              <li key={to}>
                <Link to={to}>{label}</Link>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </>
  )
}
