import { Link } from 'react-router-dom'

export default function Terms() {
  return (
    <article className="card legal">
      <h1>Terms of Use</h1>
      <p className="muted">Version 2026-12</p>

      <h2>1. Your account</h2>
      <ul>
        <li>Give true details and keep your password secret. You are responsible for activity on your account.</li>
        <li>One person, one account. Accounts may not be sold or shared.</li>
        <li>Tell us straight away if you think someone else has used your account.</li>
      </ul>

      <h2>2. Acceptable use</h2>
      <p>Don't misuse ShopEasy: no fake accounts, no attempts to access other people's data, no automated attacks
        (for example, repeated password guessing), and no harmful uploads. We may block accounts that break these rules.</p>

      <h2>3. Your content</h2>
      <p>You may upload a profile photo. Only upload images you have the right to use. We use your photo only to show it on your account.</p>

      <h2>4. Closing your account</h2>
      <p>You can delete your account at any time from your Profile. We may block an account that breaks these terms;
        you can contact support to ask for a review.</p>

      <h2>5. Changes</h2>
      <p>If these terms or the <Link to="/privacy">Privacy Policy</Link> change, we will show the new version and ask you to accept it again where required.</p>

      <p className="muted small">Sample terms for the ShopEasy learning project, not legal advice.</p>
    </article>
  )
}
