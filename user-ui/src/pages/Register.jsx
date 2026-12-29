import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api/client.js'
import { useAuth } from '../context/AuthContext.jsx'
import { validateRegister } from '../validation.js'
import PasswordStrength, { scorePassword } from '../components/PasswordStrength.jsx'
import FieldError from '../components/FieldError.jsx'

const EMPTY = { email: '', password: '', firstName: '', lastName: '', phone: '', acceptedTerms: false }

export default function Register() {
  const navigate = useNavigate()
  const { login } = useAuth()
  const [form, setForm] = useState(EMPTY)
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  const onSubmit = async (ev) => {
    ev.preventDefault()
    const e = validateRegister(form)                         // same rules as the backend
    if (!e.password && scorePassword(form.password) < 3) {
      e.password = 'Too weak - add upper case, a number or a symbol'
    }
    setErrors(e)
    if (Object.keys(e).length) return
    setBusy(true)
    setMessage('')
    try {
      await api.register({ ...form, email: form.email.trim(), phone: form.phone.trim() })
      await login(form.email, form.password)                 // stay logged in: no second trip to Login
      navigate('/profile?welcome=1')
    } catch (err) {
      setErrors(err.fieldErrors || {})                       // 400 from the backend, per field
      setMessage(err.message)                                // e.g. 409 "Email already registered"
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="card narrow">
      <h1>Create account</h1>
      <form onSubmit={onSubmit} noValidate>
        <div className="grid2">
          <label>First name<input value={form.firstName} onChange={set('firstName')} autoComplete="given-name" /><FieldError errors={errors} name="firstName" /></label>
          <label>Last name<input value={form.lastName} onChange={set('lastName')} autoComplete="family-name" /><FieldError errors={errors} name="lastName" /></label>
        </div>
        <label>Email<input type="email" value={form.email} onChange={set('email')} autoComplete="email" /><FieldError errors={errors} name="email" /></label>
        <label>Mobile<input value={form.phone} onChange={set('phone')} placeholder="9876543210" inputMode="numeric" maxLength={10} autoComplete="tel-national" /><FieldError errors={errors} name="phone" /></label>
        <label>Password<input type="password" value={form.password} onChange={set('password')} autoComplete="new-password" />
          <PasswordStrength password={form.password} /><FieldError errors={errors} name="password" />
        </label>
        <label className="check">
          <input type="checkbox" checked={form.acceptedTerms} onChange={(e) => setForm({ ...form, acceptedTerms: e.target.checked })} />
          <span>I agree to the <Link to="/terms" target="_blank">Terms of Use</Link> and the <Link to="/privacy" target="_blank">Privacy Policy</Link></span>
        </label>
        <FieldError errors={errors} name="acceptedTerms" />
        {message && <p className="error">{message}</p>}
        <button disabled={busy}>{busy ? 'Creating...' : 'Create account'}</button>
      </form>
      <p className="muted">Already registered? <Link to="/login">Log in</Link></p>
    </section>
  )
}
