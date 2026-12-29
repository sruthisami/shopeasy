import { useEffect, useState } from 'react'
import { MapContainer, Marker, TileLayer, useMapEvents, useMap } from 'react-leaflet'
import L from 'leaflet'
import iconUrl from 'leaflet/dist/images/marker-icon.png'
import iconRetinaUrl from 'leaflet/dist/images/marker-icon-2x.png'
import shadowUrl from 'leaflet/dist/images/marker-shadow.png'
import { api } from '../api/client.js'
import { validateAddress } from '../validation.js'
import FieldError from '../components/FieldError.jsx'

// Vite bundles images differently, so point Leaflet's default pin at the bundled files
L.Icon.Default.mergeOptions({ iconUrl, iconRetinaUrl, shadowUrl })

const HYDERABAD = [17.385, 78.4867]
const MAX = 10
const EMPTY = { label: 'Home', line1: '', landmark: '', city: '', state: '', pincode: '', country: 'India', deliveryInstructions: '', isDefault: false }

// Clicking the map moves the pin
function ClickToMove({ onPick }) {
  useMapEvents({ click: (e) => onPick([e.latlng.lat, e.latlng.lng]) })
  return null
}

// Re-centres the map when the pin moves (e.g. after "Use my location")
function Recenter({ position }) {
  const map = useMap()
  useEffect(() => { map.setView(position, map.getZoom()) }, [position, map])
  return null
}

// Reverse geocoding: coordinates -> street address (OpenStreetMap Nominatim, free)
async function reverseGeocode([lat, lng]) {
  const res = await fetch(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lng}`)
  if (!res.ok) return null
  const d = await res.json()
  const a = d.address || {}
  return {
    line1: [a.house_number, a.road, a.suburb || a.neighbourhood].filter(Boolean).join(', ') || d.display_name?.split(',').slice(0, 2).join(','),
    city: a.city || a.town || a.village || a.county || '',
    state: a.state || '',
    pincode: (a.postcode || '').replace(/\s/g, '').slice(0, 6),
    country: a.country || '',
  }
}

export default function Addresses() {
  const [list, setList] = useState([])
  const [position, setPosition] = useState(HYDERABAD)
  const [form, setForm] = useState(EMPTY)
  const [editingId, setEditingId] = useState(null)
  const [errors, setErrors] = useState({})
  const [note, setNote] = useState('')

  const load = () => api.addresses().then(setList).catch((e) => setNote(e.message))
  useEffect(() => { load() }, [])

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  const pick = async (pos) => {
    setPosition(pos)
    try {
      const addr = await reverseGeocode(pos)
      if (addr) setForm((f) => ({ ...f, ...addr }))
    } catch { /* keep manual entry */ }
  }

  const useMyLocation = () => {
    if (!navigator.geolocation) return setNote('This browser has no location support')
    setNote('Finding your location...')
    navigator.geolocation.getCurrentPosition(
      (p) => { setNote(''); pick([p.coords.latitude, p.coords.longitude]) },
      () => setNote('Location permission denied - click on the map instead'),
      { enableHighAccuracy: true, timeout: 10000 },
    )
  }

  const startNew = () => { setEditingId(null); setForm(EMPTY); setErrors({}); setNote('') }

  const startEdit = (a) => {
    setEditingId(a.id)
    setForm({ label: a.label, line1: a.line1 || '', landmark: a.landmark || '', city: a.city || '', state: a.state || '',
      pincode: a.pincode || '', country: a.country || '', deliveryInstructions: a.deliveryInstructions || '', isDefault: a.isDefault })
    if (a.latitude != null) setPosition([Number(a.latitude), Number(a.longitude)])
    setErrors({}); setNote('')
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const save = async (e) => {
    e.preventDefault()
    const errs = validateAddress(form)
    setErrors(errs); setNote('')
    if (Object.keys(errs).length) return
    const body = {
      ...form,
      pincode: form.pincode?.trim() || null,
      latitude: Number(position[0].toFixed(6)),
      longitude: Number(position[1].toFixed(6)),
    }
    try {
      if (editingId) await api.updateAddress(editingId, body)
      else await api.addAddress(body)
      setNote(editingId ? 'Address updated' : 'Address saved')
      startNewKeepNote()
      load()
    } catch (err) { setErrors(err.fieldErrors || {}); setNote(err.message) }
  }
  const startNewKeepNote = () => { setEditingId(null); setForm(EMPTY); setErrors({}) }

  const makeDefault = async (id) => { await api.setDefaultAddress(id); load() }
  const remove = async (id) => {
    if (!window.confirm('Delete this address?')) return
    await api.deleteAddress(id)
    if (id === editingId) startNew()
    load()
  }

  const full = !editingId && list.length >= MAX

  return (
    <div className="stack">
      <section className="card">
        <div className="row between">
          <h1>{editingId ? 'Edit address' : 'Add an address'}</h1>
          {editingId && <button type="button" className="secondary" onClick={startNew}>+ Add another address</button>}
        </div>
        <p className="muted">Tag a location: use your current location, click the map or drag the pin. The address fills in automatically.</p>
        <div className="geo">
          <div className="map">
            <MapContainer center={position} zoom={14} scrollWheelZoom style={{ height: '100%' }}>
              <TileLayer attribution='&copy; OpenStreetMap contributors' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
              <Marker position={position} draggable
                      eventHandlers={{ dragend: (e) => { const ll = e.target.getLatLng(); pick([ll.lat, ll.lng]) } }} />
              <ClickToMove onPick={pick} />
              <Recenter position={position} />
            </MapContainer>
          </div>
          <form onSubmit={save} noValidate>
            <button type="button" className="secondary" onClick={useMyLocation}>Use my current location</button>
            <p className="coords">Lat {position[0].toFixed(6)} · Lng {position[1].toFixed(6)}</p>
            <label>Type
              <select value={form.label} onChange={set('label')}>
                <option>Home</option><option>Office</option><option>Other</option>
              </select>
              <FieldError errors={errors} name="label" />
            </label>
            <label>Address line<input value={form.line1} onChange={set('line1')} /><FieldError errors={errors} name="line1" /></label>
            <label>Landmark (optional)<input value={form.landmark} onChange={set('landmark')} placeholder="Near metro station" /><FieldError errors={errors} name="landmark" /></label>
            <div className="grid2">
              <label>City<input value={form.city} onChange={set('city')} /></label>
              <label>Pincode<input value={form.pincode} onChange={set('pincode')} inputMode="numeric" maxLength={6} /><FieldError errors={errors} name="pincode" /></label>
            </div>
            <div className="grid2">
              <label>State<input value={form.state} onChange={set('state')} /></label>
              <label>Country<input value={form.country} onChange={set('country')} /></label>
            </div>
            <label>Delivery instructions (optional)<input value={form.deliveryInstructions} onChange={set('deliveryInstructions')} placeholder="Leave at the security desk" /><FieldError errors={errors} name="deliveryInstructions" /></label>
            <label className="check"><input type="checkbox" checked={form.isDefault} onChange={(e) => setForm({ ...form, isDefault: e.target.checked })} /> Use as my default address</label>
            {note && <p className={note.startsWith('Address') ? 'ok' : 'muted'}>{note}</p>}
            {full && <p className="error">You have {MAX} addresses, the maximum. Delete one to add another.</p>}
            <div className="row wrap">
              <button disabled={full}>{editingId ? 'Save changes' : 'Save address'}</button>
              {editingId && <button type="button" className="secondary" onClick={startNew}>Cancel</button>}
            </div>
          </form>
        </div>
      </section>

      <section className="card">
        <h2>Saved addresses ({list.length}/{MAX})</h2>
        {list.length === 0 && <p className="muted">No addresses yet. Add your home, office or any other address above.</p>}
        <ul className="addr-list">
          {list.map((a) => (
            <li key={a.id} className={a.id === editingId ? 'editing' : ''}>
              <div>
                <strong>{a.label}</strong> {a.isDefault && <span className="pill ok">Default</span>}
                <div>{a.line1}{a.landmark ? `, ${a.landmark}` : ''}{a.city ? `, ${a.city}` : ''}{a.pincode ? ` - ${a.pincode}` : ''}</div>
                {a.deliveryInstructions && <div className="muted">Note: {a.deliveryInstructions}</div>}
                {a.latitude != null && (
                  <a className="muted" target="_blank" rel="noreferrer"
                     href={`https://www.openstreetmap.org/?mlat=${a.latitude}&mlon=${a.longitude}#map=17/${a.latitude}/${a.longitude}`}>
                    {Number(a.latitude).toFixed(5)}, {Number(a.longitude).toFixed(5)} - view on map
                  </a>
                )}
              </div>
              <div className="row wrap">
                {!a.isDefault && <button className="secondary" onClick={() => makeDefault(a.id)}>Set as default</button>}
                <button className="secondary" onClick={() => startEdit(a)}>Edit</button>
                <button className="secondary" onClick={() => remove(a.id)}>Delete</button>
              </div>
            </li>
          ))}
        </ul>
      </section>
    </div>
  )
}
