import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { api } from '../api/client.js'
import { useAuth } from '../context/AuthContext.jsx'
import { validateProfile, validatePassword } from '../validation.js'
import PasswordStrength, { scorePassword } from '../components/PasswordStrength.jsx'
import FieldError from '../components/FieldError.jsx'
import Avatar from '../components/Avatar.jsx'

const MAX_PHOTO = 2 * 1024 * 1024
const PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp']

export default function Profile() {
  const { updateUser, logout } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const fileInput = useRef(null)

  const [profile, setProfile] = useState(null)
  const [photoUrl, setPhotoUrl] = useState(null)
  const [photoNote, setPhotoNote] = useState('')
  const [form, setForm] = useState({ firstName: '', lastName: '', phone: '' })
  const [errors, setErrors] = useState({})
  const [note, setNote] = useState('')
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '' })
  const [pwErrors, setPwErrors] = useState({})
  const [pwNote, setPwNote] = useState('')
  const [code, setCode] = useState('')
  const [verifyNote, setVerifyNote] = useState('')
  const [demoCode, setDemoCode] = useState('')
  const [confirmText, setConfirmText] = useState('')

  const load = async () => {
    const p = await api.me()                              // GET /users/me (served from Redis after the first call)
    setProfile(p)
    updateUser(p)
    setForm({ firstName: p.firstName || '', lastName: p.lastName || '', phone: p.phone || '' })
    setPhotoUrl(p.hasPhoto ? await api.getPhotoUrl() : null)
    if (p.demoVerificationCode) setDemoCode(p.demoVerificationCode)
  }
  useEffect(() => { load().catch((e) => setNote(e.message)) }, [])   // eslint-disable-line react-hooks/exhaustive-deps

  // ---- photo ----
  const onPhoto = async (e) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) return
    if (!PHOTO_TYPES.includes(file.type)) return setPhotoNote('Choose a JPEG, PNG or WebP image')
    if (file.size > MAX_PHOTO) return setPhotoNote('The image must be 2 MB or smaller')
    setPhotoNote('Uploading...')
    try { await api.uploadPhoto(file); setPhotoNote('Photo updated'); await load() }
    catch (err) { setPhotoNote(err.message) }
  }
  const removePhoto = async () => {
    await api.deletePhoto(); setPhotoNote('Photo removed'); await load()
  }

  // ---- email verification ----
  const sendCode = async () => {
    setVerifyNote('')
    try {
      const res = await api.sendVerificationCode()
      setVerifyNote(res.message)
      if (res.demoCode) setDemoCode(res.demoCode)
    } catch (err) { setVerifyNote(err.message) }      // 429 if asked again within a minute
  }
  const confirm = async (e) => {
    e.preventDefault()
    if (!/^\d{6}$/.test(code)) return setVerifyNote('Enter the 6-digit code')
    try { const p = await api.confirmEmail(code); setProfile(p); updateUser(p); setVerifyNote('') }
    catch (err) { setVerifyNote(err.message) }
  }

  // ---- details ----
  const save = async (e) => {
    e.preventDefault()
    const errs = validateProfile(form)
    setErrors(errs); setNote('')
    if (Object.keys(errs).length) return
    try {
      const p = await api.updateMe({ firstName: form.firstName.trim(), lastName: form.lastName.trim(), phone: form.phone.trim() })
      setProfile(p); updateUser(p); setNote('Saved')
    } catch (err) { setErrors(err.fieldErrors || {}); setNote(err.message) }
  }

  // ---- password ----
  const changePassword = async (e) => {
    e.preventDefault()
    const errs = {}
    if (!pw.currentPassword) errs.currentPassword = 'Enter your current password'
    const v = validatePassword(pw.newPassword)
    if (v) errs.newPassword = v
    else if (scorePassword(pw.newPassword) < 3) errs.newPassword = 'Too weak - add upper case, a number or a symbol'
    setPwErrors(errs); setPwNote('')
    if (Object.keys(errs).length) return
    try {
      await api.changePassword(pw.currentPassword, pw.newPassword)
      setPw({ currentPassword: '', newPassword: '' }); setPwNote('Password changed. Other devices have been logged out.')
    } catch (err) { setPwErrors(err.fieldErrors || {}); setPwNote(err.message) }
  }

  // ---- privacy ----
  const downloadData = async () => {
    const blob = await api.exportMyData()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url; a.download = 'shopeasy-my-data.json'; a.click()
    URL.revokeObjectURL(url)
  }
  const deleteAccount = async () => {
    await api.deleteMe()
    await logout()
    navigate('/login')
  }

  if (!profile) return <p className="muted">{note || 'Loading...'}</p>

  return (
    <div className="stack">
      {params.get('welcome') && <p className="banner ok-banner">Welcome to ShopEasy, {profile.firstName}! Your account is ready.</p>}

      <section className="card">
        <div className="profile-head">
          <Avatar user={profile} photoUrl={photoUrl} size={72} />
          <div>
            <h1>{profile.firstName} {profile.lastName}</h1>
            <p className="muted">
              {profile.email} · {profile.emailVerified
                ? <span className="pill ok">Email verified</span>
                : <span className="pill bad">Email not verified</span>}
            </p>
            {profile.createdAt && <p className="muted">Member since {new Date(profile.createdAt).toLocaleDateString('en-IN')}</p>}
          </div>
        </div>
        <div className="row wrap" style={{ marginTop: 12 }}>
          <input ref={fileInput} type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={onPhoto} />
          <button type="button" className="secondary" onClick={() => fileInput.current?.click()}>{photoUrl ? 'Change photo' : 'Add photo'}</button>
          {photoUrl && <button type="button" className="secondary" onClick={removePhoto}>Remove photo</button>}
          <small className="muted">JPEG, PNG or WebP, up to 2 MB</small>
        </div>
        {photoNote && <p className="muted">{photoNote}</p>}
      </section>

      {!profile.emailVerified && (
        <section className="card warn">
          <h2>Verify your email</h2>
          <p className="muted">We sent a 6-digit code to <b>{profile.email}</b> when you registered. It is valid for 30 minutes.</p>
          {demoCode && <p className="demo-note">Demo mode: your code is <b>{demoCode}</b></p>}
          <form onSubmit={confirm} className="row wrap">
            <input value={code} onChange={(e) => setCode(e.target.value.replace(/\D/g, ''))} placeholder="6-digit code"
                   inputMode="numeric" maxLength={6} autoComplete="one-time-code" style={{ maxWidth: 180 }} />
            <button>Verify</button>
            <button type="button" className="secondary" onClick={sendCode}>Send a new code</button>
          </form>
          {verifyNote && <p className="muted">{verifyNote}</p>}
        </section>
      )}

      <section className="card">
        <h2>Edit details</h2>
        <form onSubmit={save} noValidate>
          <div className="grid2">
            <label>First name<input value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} /><FieldError errors={errors} name="firstName" /></label>
            <label>Last name<input value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} /><FieldError errors={errors} name="lastName" /></label>
          </div>
          <label>Mobile<input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} inputMode="numeric" maxLength={10} /><FieldError errors={errors} name="phone" /></label>
          {note && <p className={note === 'Saved' ? 'ok' : 'error'}>{note}</p>}
          <button>Save changes</button>
        </form>
      </section>

      <section className="card">
        <h2>Change password</h2>
        <form onSubmit={changePassword} noValidate>
          <label>Current password<input type="password" value={pw.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} autoComplete="current-password" /><FieldError errors={pwErrors} name="currentPassword" /></label>
          <label>New password<input type="password" value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} autoComplete="new-password" />
            <PasswordStrength password={pw.newPassword} /><FieldError errors={pwErrors} name="newPassword" />
          </label>
          {pwNote && <p className={pwNote.startsWith('Password changed') ? 'ok' : 'error'}>{pwNote}</p>}
          <button>Change password</button>
        </form>
      </section>

      <section className="card">
        <h2>Your data &amp; privacy</h2>
        <p className="muted">See what we store and why in the <Link to="/privacy">Privacy Policy</Link>. You can download a copy of your data at any time.</p>
        <button type="button" className="secondary" onClick={downloadData}>Download my data (JSON)</button>
      </section>

      <section className="card danger">
        <h2>Delete account</h2>
        <p className="muted">This removes your name, email, mobile, addresses, size &amp; beauty profile, preferences and photo. It can't be undone. Type <b>DELETE</b> to confirm.</p>
        <div className="row wrap">
          <input value={confirmText} onChange={(e) => setConfirmText(e.target.value)} placeholder="DELETE" style={{ maxWidth: 180 }} />
          <button className="danger-btn" disabled={confirmText !== 'DELETE'} onClick={deleteAccount}>Delete my account</button>
        </div>
      </section>
    </div>
  )
}
