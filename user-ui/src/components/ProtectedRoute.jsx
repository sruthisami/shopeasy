import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

// Pages inside this wrapper need a logged-in user; adminOnly pages also need ROLE_ADMIN.
// (This only hides pages. The real protection is the backend: /admin/** answers 403 to non-admins.)
export default function ProtectedRoute({ children, adminOnly = false }) {
  const { user, isAdmin } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (adminOnly && !isAdmin) return <Navigate to="/profile" replace />
  return children
}
