// REAL API client: every backend call in one place. Adds the JWT, renews it with the
// refresh token when it expires, and turns error JSON into a readable message.
// All calls go to /api/v1/... -> the API Gateway (Vite proxy in dev, nginx in Docker).
export const DEMO_MODE = false

const ACCESS_KEY = 'shopeasy.token'
const REFRESH_KEY = 'shopeasy.refresh'
const USER_KEY = 'shopeasy.user'

export const tokenStore = {
  get: () => sessionStorage.getItem(ACCESS_KEY),
  getRefresh: () => sessionStorage.getItem(REFRESH_KEY),
  set: (access, refresh) => {
    sessionStorage.setItem(ACCESS_KEY, access)
    if (refresh) sessionStorage.setItem(REFRESH_KEY, refresh)
  },
  clear: () => {
    sessionStorage.removeItem(ACCESS_KEY)
    sessionStorage.removeItem(REFRESH_KEY)
    sessionStorage.removeItem(USER_KEY)
  },
}

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.message || `Request failed (${status})`)
    this.status = status
    this.fieldErrors = body?.fieldErrors || null
  }
}

// Only one refresh at a time, even if several requests get 401 together
let refreshing = null
async function refreshTokens() {
  const refreshToken = tokenStore.getRefresh()
  if (!refreshToken) return false
  if (!refreshing) {
    refreshing = fetch('/api/v1/auth/refresh', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken }),
    })
      .then(async (res) => {
        if (!res.ok) return false
        const data = await res.json()
        tokenStore.set(data.accessToken, data.refreshToken)
        sessionStorage.setItem(USER_KEY, JSON.stringify(data.user))
        return true
      })
      .catch(() => false)
      .finally(() => { refreshing = null })
  }
  return refreshing
}

async function send(method, path, { json, form, raw } = {}, retry = true) {
  const headers = {}
  if (json !== undefined) headers['Content-Type'] = 'application/json'
  const token = tokenStore.get()
  if (token) headers.Authorization = `Bearer ${token}`

  const res = await fetch(`/api/v1${path}`, {
    method,
    headers,
    body: form ?? (json !== undefined ? JSON.stringify(json) : undefined),
  })

  // Access token expired or revoked: try the refresh token once, then repeat the request
  if (res.status === 401 && retry && !path.startsWith('/auth/')) {
    if (await refreshTokens()) return send(method, path, { json, form, raw }, false)
    tokenStore.clear()
    window.location.assign('/login?expired=1')
    throw new ApiError(401, { message: 'Session expired' })
  }
  if (res.status === 429) throw new ApiError(429, { message: 'Too many requests - please wait a moment and try again' })
  if (res.status === 204) return null
  if (!res.ok) throw new ApiError(res.status, await res.json().catch(() => null))
  return raw ? res : res.json()
}

const get = (p) => send('GET', p)
const post = (p, json) => send('POST', p, { json })
const put = (p, json) => send('PUT', p, { json })
const patch = (p, json) => send('PATCH', p, { json })
const del = (p) => send('DELETE', p)

export const api = {
  // account
  register: (data) => post('/auth/register', data),
  login: (email, password) => post('/auth/login', { email, password }),
  logout: () => send('POST', '/auth/logout', { json: { refreshToken: tokenStore.getRefresh() } }, false),
  forgotPassword: (email) => post('/auth/forgot-password', { email }),
  resetPassword: (email, code, newPassword) => post('/auth/reset-password', { email, code, newPassword }),
  me: () => get('/users/me'),
  updateMe: (data) => put('/users/me', data),
  deleteMe: () => del('/users/me'),
  changePassword: (currentPassword, newPassword) => patch('/users/me/password', { currentPassword, newPassword }),

  // email verification
  sendVerificationCode: () => post('/users/me/email-verification'),
  confirmEmail: (code) => post('/users/me/email-verification/confirm', { code }),

  // profile photo: returns a URL for <img src>, or null when there is no photo
  getPhotoUrl: async () => {
    try {
      const res = await send('GET', '/users/me/photo', { raw: true })
      return URL.createObjectURL(await res.blob())
    } catch (e) {
      if (e.status === 404) return null
      throw e
    }
  },
  uploadPhoto: (file) => {
    const form = new FormData()
    form.append('file', file)
    return send('PUT', '/users/me/photo', { form })
  },
  deletePhoto: () => del('/users/me/photo'),

  // addresses
  addresses: () => get('/users/me/addresses'),
  addAddress: (data) => post('/users/me/addresses', data),
  updateAddress: (id, data) => put(`/users/me/addresses/${id}`, data),
  setDefaultAddress: (id) => patch(`/users/me/addresses/${id}/default`),
  deleteAddress: (id) => del(`/users/me/addresses/${id}`),

  // size & beauty
  styleOptions: () => get('/style-options'),
  styleProfile: () => get('/users/me/style-profile'),
  saveStyleProfile: (data) => put('/users/me/style-profile', data),
  deleteStyleProfile: () => del('/users/me/style-profile'),

  // preferences
  preferences: () => get('/users/me/preferences'),
  savePreferences: (data) => put('/users/me/preferences', data),

  // privacy: downloads shopeasy-my-data.json
  exportMyData: async () => {
    const res = await send('GET', '/users/me/export', { raw: true })
    return res.blob()
  },

  // admin
  adminUsers: ({ q = '', status = '', page = 0, size = 20 } = {}) =>
    get(`/admin/users?${new URLSearchParams({ q, status, page, size })}`),
  blockUser: (id) => patch(`/admin/users/${id}/block`),
  unblockUser: (id) => patch(`/admin/users/${id}/unblock`),
}
