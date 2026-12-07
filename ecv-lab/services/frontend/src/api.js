// Every request goes to the API Gateway (same origin: nginx forwards /api and /auth).
let onUnauthorized = () => {}
export function setUnauthorizedHandler(fn) { onUnauthorized = fn }

export async function api(path, { method = 'GET', body } = {}) {
  const token = localStorage.getItem('token')
  const res = await fetch(path, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  })
  if (res.status === 401 && path.startsWith('/api/')) onUnauthorized()
  if (!res.ok) {
    let message = `${res.status} ${res.statusText}`
    try {
      const data = await res.json()
      message = data.error || data.message || message
    } catch { /* not JSON */ }
    throw new Error(message)
  }
  return res.status === 204 ? null : res.json()
}
