// Live password strength: length, upper case, number, symbol
export function scorePassword(pw) {
  let score = 0
  if (pw.length >= 8) score++
  if (/[A-Z]/.test(pw) && /[a-z]/.test(pw)) score++
  if (/\d/.test(pw)) score++
  if (/[^A-Za-z0-9]/.test(pw)) score++
  return score
}

const LABELS = ['Too short', 'Weak', 'Fair', 'Good', 'Strong']

export default function PasswordStrength({ password }) {
  if (!password) return null
  const score = scorePassword(password)
  return (
    <div className="strength">
      <div className="bar"><span style={{ width: `${score * 25}%` }} className={`s${score}`} /></div>
      <small>{LABELS[score]} - use 8+ characters with upper case, a number and a symbol</small>
    </div>
  )
}
