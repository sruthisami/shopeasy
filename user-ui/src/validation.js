// Field rules used by every form. They match the backend's @Valid rules exactly,
// so users see the problem before sending; the backend still checks again.

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/      // name@domain.tld
const PHONE = /^[6-9]\d{9}$/                       // Indian mobile: 10 digits, starts with 6-9
const NAME = /^[A-Za-z][A-Za-z .'-]*$/             // letters, plus space . ' - inside the name

export function validateEmail(email) {
  if (!email?.trim()) return 'Email is required'
  if (!EMAIL.test(email.trim())) return 'Enter a valid email, e.g. name@example.com'
  return null
}

export function validatePhone(phone) {
  if (!phone?.trim()) return 'Mobile number is required'
  if (!PHONE.test(phone.trim())) return 'Enter a 10-digit mobile number starting with 6, 7, 8 or 9'
  return null
}

export function validateName(value, label, min) {
  const v = value?.trim() || ''
  if (!v) return `${label} is required`
  if (v.length < min) return `${label} must be at least ${min} characters`
  if (v.length > 50) return `${label} must be 50 characters or fewer`
  if (!NAME.test(v)) return `${label} can contain letters only`
  return null
}

export function validatePassword(password) {
  if (!password) return 'Password is required'
  if (password.length < 8) return 'At least 8 characters'
  if (password.length > 64) return '64 characters at most'
  return null
}

/** Profile fields (used by Register and by Edit profile). Returns { field: message } */
export function validateProfile({ firstName, lastName, phone }) {
  const errors = {}
  const f = validateName(firstName, 'First name', 2); if (f) errors.firstName = f
  const l = validateName(lastName, 'Last name', 1); if (l) errors.lastName = l
  const p = validatePhone(phone); if (p) errors.phone = p
  return errors
}

/** All registration fields. Returns { field: message }, empty when everything is valid */
export function validateRegister(form) {
  const errors = validateProfile(form)
  const e = validateEmail(form.email); if (e) errors.email = e
  const pw = validatePassword(form.password); if (pw) errors.password = pw
  if (!form.acceptedTerms) errors.acceptedTerms = 'Please accept the Terms of Use and Privacy Policy'
  return errors
}

/** Address form (same rules as the backend's AddressRequest). */
export function validateAddress(a) {
  const errors = {}
  if (!['Home', 'Office', 'Other'].includes(a.label)) errors.label = 'Choose Home, Office or Other'
  if (!a.line1?.trim()) errors.line1 = 'Address line is required'
  if (a.pincode && !/^\d{6}$/.test(a.pincode.trim())) errors.pincode = 'Enter a 6-digit pincode'
  if (a.landmark && a.landmark.length > 120) errors.landmark = '120 characters at most'
  if (a.deliveryInstructions && a.deliveryInstructions.length > 255) errors.deliveryInstructions = '255 characters at most'
  return errors
}
