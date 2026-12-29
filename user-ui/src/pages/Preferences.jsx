import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { label, LANGUAGES, CATEGORIES } from '../labels.js'
import FieldError from '../components/FieldError.jsx'

// Shopping and notification preferences. Marketing messages are OFF until the user turns them on.
const TOGGLES = [
  { key: 'orderUpdates', text: 'Order and delivery updates', hint: 'Recommended - status of your orders' },
  { key: 'marketingEmails', text: 'Offers and news by email', hint: 'Sales, new arrivals, recommendations' },
  { key: 'smsNotifications', text: 'SMS messages', hint: 'Offers by text message' },
  { key: 'whatsappNotifications', text: 'WhatsApp messages', hint: 'Offers on WhatsApp' },
]

export default function Preferences() {
  const [form, setForm] = useState(null)
  const [errors, setErrors] = useState({})
  const [note, setNote] = useState('')

  useEffect(() => { api.preferences().then(setForm).catch((e) => setNote(e.message)) }, [])

  const toggleCategory = (c) => setForm((f) => ({
    ...f, favouriteCategories: f.favouriteCategories.includes(c)
      ? f.favouriteCategories.filter((x) => x !== c) : [...f.favouriteCategories, c],
  }))

  const save = async (e) => {
    e.preventDefault()
    setErrors({}); setNote('')
    try { setForm(await api.savePreferences(form)); setNote('Saved') }
    catch (err) { setErrors(err.fieldErrors || {}); setNote(err.message) }
  }

  if (!form) return <p className="muted">{note || 'Loading...'}</p>

  return (
    <form className="stack" onSubmit={save}>
      <section className="card">
        <h1>Preferences</h1>
        <div className="grid2">
          <label>Language
            <select value={form.language} onChange={(e) => setForm({ ...form, language: e.target.value })}>
              {LANGUAGES.map((l) => <option key={l.code} value={l.code}>{l.name}</option>)}
            </select>
            <FieldError errors={errors} name="language" />
          </label>
          <label>Currency
            <select value={form.currency} onChange={(e) => setForm({ ...form, currency: e.target.value })}>
              <option value="INR">₹ Indian rupee (INR)</option>
              <option value="USD">$ US dollar (USD)</option>
            </select>
            <FieldError errors={errors} name="currency" />
          </label>
        </div>
      </section>

      <section className="card">
        <h2>Favourite categories</h2>
        <fieldset className="chips">
          <legend className="sr-only">Favourite categories</legend>
          {CATEGORIES.map((c) => (
            <label key={c} className={`chip ${form.favouriteCategories.includes(c) ? 'on' : ''}`}>
              <input type="checkbox" checked={form.favouriteCategories.includes(c)} onChange={() => toggleCategory(c)} /> {label(c)}
            </label>
          ))}
        </fieldset>
      </section>

      <section className="card">
        <h2>Notifications</h2>
        <p className="muted">We never send marketing messages unless you switch them on here. You can switch them off at any time.</p>
        <div className="toggles">
          {TOGGLES.map((t) => (
            <label key={t.key} className="check toggle-row">
              <input type="checkbox" checked={form[t.key]} onChange={(e) => setForm({ ...form, [t.key]: e.target.checked })} />
              <span><b>{t.text}</b><br /><small className="muted">{t.hint}</small></span>
            </label>
          ))}
        </div>
      </section>

      <section className="card">
        {note && <p className={note === 'Saved' ? 'ok' : 'error'}>{note}</p>}
        <button>Save preferences</button>
      </section>
    </form>
  )
}
