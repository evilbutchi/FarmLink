import { PAYMENT_LABEL, STATUS_LABEL, money } from '../format'

export default function OrderCard({ order, role, actions }) {
  return (
    <article className="card">
      <div className="row-between">
        <h2 style={{ margin: 0 }}>Order #{order.id}</h2>
        <span>
          <span className="badge">{PAYMENT_LABEL[order.paymentStatus]}</span>{' '}
          <span className={`badge status-${order.status.toLowerCase()}`}>{STATUS_LABEL[order.status]}</span>
        </span>
      </div>
      <p className="muted" style={{ margin: '.25rem 0 .75rem' }}>
        {new Date(order.createdAt).toLocaleString()} ·{' '}
        {role === 'FARMER'
          ? `Buyer: ${order.buyerName}${order.buyerPhone ? ' (' + order.buyerPhone + ')' : ''}`
          : `Farm: ${order.farmName}, ${order.farmLocation}`}
      </p>
      <div className="table-wrap">
        <table>
          <tbody>
            {order.items.map((i) => (
              <tr key={i.productId}>
                <td>{i.productName}</td>
                <td>
                  {i.quantity} {i.unit} × {money(i.unitPrice)}
                </td>
                <td style={{ textAlign: 'right' }}>{money(i.lineTotal)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p className="row-between" style={{ margin: '.6rem 0 0' }}>
        <span className="muted">
          Deliver to: {order.deliveryAddress}
          {order.note ? ` · Note: ${order.note}` : ''}
        </span>
        <strong>{money(order.total)}</strong>
      </p>
      {actions && <div style={{ marginTop: '.75rem' }}>{actions}</div>}
    </article>
  )
}
