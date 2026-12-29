import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { DEMO_MODE } from '../api/client.js'

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth()
  const navigate = useNavigate()

  const onLogout = async () => {
    await logout()
    navigate('/login')
  }

  return (
    <header className="nav">
      <span className="brand">ShopEasy{DEMO_MODE && <small className="demo-tag">demo</small>}</span>
      {user ? (
        <nav>
          <NavLink to="/profile">Profile</NavLink>
          <NavLink to="/addresses">Addresses</NavLink>
          <NavLink to="/style">Size &amp; beauty</NavLink>
          <NavLink to="/preferences">Preferences</NavLink>
          {isAdmin && <NavLink to="/admin">Admin</NavLink>}
          <button className="link" onClick={onLogout}>Log out</button>
        </nav>
      ) : (
        <nav>
          <NavLink to="/login">Log in</NavLink>
          <NavLink to="/register">Register</NavLink>
        </nav>
      )}
    </header>
  )
}
