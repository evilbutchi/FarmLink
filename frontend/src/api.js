export const SESSION_EXPIRED = 'farmlink:session-expired'

const offline = () => {
  const err = new Error('Cannot reach the FarmLink server. Check your connection and try again.')
  err.errors = {}
  return err
}

function getCookie(name) {
  const hit = document.cookie.split('; ').find((c) => c.startsWith(name + '='))
  return hit ? decodeURIComponent(hit.split('=').slice(1).join('=')) : null
}

async function ensureCsrfToken() {
  if (!getCookie('XSRF-TOKEN')) {
    try {
      await fetch('/api/auth/csrf', { credentials: 'same-origin' })
    } catch {
      throw offline()
    }
  }
  return getCookie('XSRF-TOKEN')
}

export async function api(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (method !== 'GET') {
    const token = await ensureCsrfToken()
    if (token) headers['X-XSRF-TOKEN'] = token
  }

  let res
  try {
    res = await fetch(path, {
      method,
      headers,
      credentials: 'same-origin',
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw offline()
  }

  const text = await res.text()
  let data = null
  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = null
    }
  }

  if (!res.ok) {
    if (res.status === 401 && path !== '/api/auth/login' && path !== '/api/auth/me') {
      window.dispatchEvent(new Event(SESSION_EXPIRED))
    }
    const err = new Error(data?.message || `Request failed (${res.status})`)
    err.status = res.status
    err.errors = data?.errors || {}
    throw err
  }
  return data
}
