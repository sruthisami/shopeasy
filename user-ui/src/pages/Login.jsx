import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { DEMO_MODE } from '../api/client.js'
import { validateEmail } from '../validation.js'

export default function Login() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [show, setShow] = useState(false)
  const [error, setError] = useState(params.get('expired') ? 'Your session ended. Please log in again.'
    : params.get('reset') ? 'Password changed. Please log in with your new password.' : '')
  const [busy, setBusy] = useState(false)

  const onSubmit = async (e) => {
    e.preventDefault()
    const emailError = validateEmail(email)
    if (emailError || !password) return setError(emailError || 'Enter your password')
    setBusy(true)
    setError('')
    try {
      await login(email, password)
      navigate('/profile')
    } catch (err) {
      // 401 = wrong email/password, 403 = locked after 5 attempts or blocked, 429 = gateway rate limit
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="card narrow">
      <h1>Log in</h1>
      <form onSubmit={onSubmit} noValidate>
        <label>Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" />
        </label>
        <label>Password
          <div className="row">
            <input type={show ? 'text' : 'password'} value={password}
                   onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" />
            <button type="button" className="secondary" onClick={() => setShow(!show)}>{show ? 'Hide' : 'Show'}</button>
          </div>
        </label>
        {error && <p className={params.get('reset') && !busy && error.startsWith('Password changed') ? 'ok' : 'error'}>{error}</p>}
        <button disabled={busy}>{busy ? 'Logging in...' : 'Log in'}</button>
      </form>
      <p className="muted"><Link to="/forgot-password">Forgot password?</Link></p>
      <p className="muted">New here? <Link to="/register">Create an account</Link></p>
      {DEMO_MODE && <p className="demo-note">Demo mode: any valid email and password logs you in. Use <b>admin@shopeasy.local</b> to see the Admin page.</p>}
    </section>
  )
}
