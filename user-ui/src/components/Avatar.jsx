// Shows the profile photo, or the user's initials when there is none
export default function Avatar({ user, photoUrl, size = 64 }) {
  const initials = `${user?.firstName?.[0] || ''}${user?.lastName?.[0] || ''}`
  return photoUrl
    ? <img className="avatar" src={photoUrl} alt="Profile photo" style={{ width: size, height: size }} />
    : <div className="avatar" style={{ width: size, height: size }} aria-hidden="true">{initials}</div>
}
