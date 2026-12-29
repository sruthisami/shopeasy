import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { useAuth } from '../context/AuthContext.jsx'

// Admin user management: search, filter, block / unblock. The backend allows this only for ROLE_ADMIN.
const STATUSES = ['', 'ACTIVE', 'BLOCKED', 'DELETED']

export default function Admin() {
  const { user } = useAuth()
  const [q, setQ] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [note, setNote] = useState('')

  const load = (p = page) => api.adminUsers({ q, status, page: p, size: 10 })
    .then((d) => { setData(d); setPage(d.page) })
    .catch((e) => setNote(e.message))

  useEffect(() => { load(0) }, [status])   // eslint-disable-line react-hooks/exhaustive-deps

  const search = (e) => { e.preventDefault(); load(0) }

  const act = async (u, action) => {
    const verb = action === 'block' ? 'Block' : 'Unblock'
    if (!window.confirm(`${verb} ${u.email}?`)) return
    setNote('')
    try {
      if (action === 'block') await api.blockUser(u.id)
      else await api.unblockUser(u.id)
      setNote(`${u.email} ${action === 'block' ? 'blocked' : 'unblocked'}`)
      load()
    } catch (err) { setNote(err.message) }
  }

  return (
    <section className="card">
      <h1>User management</h1>
      <form className="row wrap" onSubmit={search}>
        <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search email, name or mobile" style={{ flex: 1, minWidth: 220 }} />
        <select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Status">
          {STATUSES.map((s) => <option key={s} value={s}>{s ? s.charAt(0) + s.slice(1).toLowerCase() : 'All statuses'}</option>)}
        </select>
        <button>Search</button>
      </form>
      {note && <p className="muted">{note}</p>}
      {data && (
        <>
          <p className="muted">{data.totalElements} user(s)</p>
          <div className="table-wrap">
            <table>
              <thead><tr><th>ID</th><th>Name</th><th>Email</th><th>Mobile</th><th>Status</th><th>Verified</th><th>Joined</th><th>Last login</th><th /></tr></thead>
              <tbody>
                {data.content.map((u) => {
                  const admin = u.roles.includes('ROLE_ADMIN')
                  return (
                    <tr key={u.id}>
                      <td>{u.id}</td>
                      <td>{u.firstName} {u.lastName} {admin && <span className="pill info">Admin</span>}</td>
                      <td>{u.email}</td>
                      <td>{u.phone || '-'}</td>
                      <td><span className={`pill ${u.status === 'ACTIVE' ? 'ok' : 'bad'}`}>{u.status}</span></td>
                      <td>{u.emailVerified ? 'Yes' : 'No'}</td>
                      <td>{u.createdAt ? new Date(u.createdAt).toLocaleDateString('en-IN') : '-'}</td>
                      <td>{u.lastLoginAt ? new Date(u.lastLoginAt).toLocaleString('en-IN') : '-'}</td>
                      <td>
                        {u.status === 'ACTIVE' && !admin && u.id !== user.id && <button className="secondary" onClick={() => act(u, 'block')}>Block</button>}
                        {u.status === 'BLOCKED' && <button className="secondary" onClick={() => act(u, 'unblock')}>Unblock</button>}
                      </td>
                    </tr>
                  )
                })}
                {data.content.length === 0 && <tr><td colSpan="9" className="muted">No users found</td></tr>}
              </tbody>
            </table>
          </div>
          <div className="row between" style={{ marginTop: 12 }}>
            <button className="secondary" disabled={page === 0} onClick={() => load(page - 1)}>Previous</button>
            <span className="muted">Page {data.totalPages === 0 ? 0 : page + 1} of {data.totalPages}</span>
            <button className="secondary" disabled={page + 1 >= data.totalPages} onClick={() => load(page + 1)}>Next</button>
          </div>
        </>
      )}
    </section>
  )
}
