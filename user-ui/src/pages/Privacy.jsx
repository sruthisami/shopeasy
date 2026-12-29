import { Link } from 'react-router-dom'

// Plain-language privacy policy. Version 2026-12 (the same version is stored with each user's consent).
export default function Privacy() {
  return (
    <article className="card legal">
      <h1>Privacy Policy</h1>
      <p className="muted">Version 2026-12 · Applies to the ShopEasy account (user) service.</p>

      <h2>1. What we collect</h2>
      <ul>
        <li><b>Account:</b> name, email, mobile number and a securely hashed password (we never store your actual password).</li>
        <li><b>Addresses:</b> the delivery addresses you add, including the map location you choose.</li>
        <li><b>Size &amp; beauty profile (optional):</b> gender, sizes, body measurements, hair, beard and skin details you choose to share.</li>
        <li><b>Preferences:</b> language, currency, favourite categories and which messages you want.</li>
        <li><b>Profile photo (optional).</b></li>
        <li><b>Security data:</b> when you last logged in, and short-lived records used to stop password guessing.</li>
      </ul>

      <h2>2. Why we use it</h2>
      <ul>
        <li>To create and protect your account, and to deliver your orders to the right address.</li>
        <li>To suggest sizes and products that suit you, but only if you fill in the size &amp; beauty profile.</li>
        <li>To send order updates and, only if you switch them on, offers by email, SMS or WhatsApp.</li>
      </ul>
      <p>We do not sell your personal data. Your size, body and beauty details are never shown to other users.</p>

      <h2>3. How long we keep it</h2>
      <p>We keep your data while your account is open. When you delete your account, your name, email, mobile, addresses,
        size &amp; beauty profile, preferences and photo are removed. Verification and reset codes expire after 15 to 30 minutes.</p>

      <h2>4. Your choices and rights</h2>
      <ul>
        <li><b>See and download</b> your data: Profile → <i>Download my data</i>.</li>
        <li><b>Correct</b> it: edit your profile, addresses and preferences at any time.</li>
        <li><b>Remove</b> optional data: clear your size &amp; beauty profile or photo at any time.</li>
        <li><b>Stop messages:</b> switch off offers in Preferences.</li>
        <li><b>Delete</b> your account: Profile → <i>Delete account</i>.</li>
      </ul>

      <h2>5. Security</h2>
      <p>Passwords are hashed with BCrypt, connections use short-lived login tokens, repeated wrong passwords lock the account
        for 15 minutes, and only authorised staff can view account details.</p>

      <h2>6. Contact</h2>
      <p>Questions about your data: <b>privacy@shopeasy.example</b></p>

      <p className="muted small">This sample policy is written for the ShopEasy learning project. A real shop should have its policy
        reviewed by a lawyer for the laws that apply to it, such as India's Digital Personal Data Protection Act, 2023.</p>
      <p><Link to="/terms">Terms of Use</Link></p>
    </article>
  )
}
