import { Link } from 'react-router-dom'

export default function Footer() {
  return (
    <footer className="footer">
      <span>© {new Date().getFullYear()} ShopEasy</span>
      <Link to="/privacy">Privacy Policy</Link>
      <Link to="/terms">Terms of Use</Link>
    </footer>
  )
}
