export default function Pager({ data, onPage }) {
  if (!data || data.totalPages <= 1) return null
  return (
    <p className="row-between">
      <button type="button" className="btn btn-ghost" disabled={data.page === 0} onClick={() => onPage(data.page - 1)}>
        Previous
      </button>
      <span className="muted">
        Page {data.page + 1} of {data.totalPages}
      </span>
      <button type="button" className="btn btn-ghost" disabled={data.page + 1 >= data.totalPages} onClick={() => onPage(data.page + 1)}>
        Next
      </button>
    </p>
  )
}
