import { Link } from 'react-router-dom'

export default function NotFound() {
  return (
    <div className="center-screen">
      <div className="card" style={{ maxWidth: 420, textAlign: 'center' }}>
        <h1>404</h1>
        <p>We could not find that page.</p>
        <Link className="btn btn-primary" to="/">
          Back to FarmLink
        </Link>
      </div>
    </div>
  )
}
