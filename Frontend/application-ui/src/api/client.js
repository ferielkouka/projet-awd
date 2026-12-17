// Client HTTP : ajoute l'identité, lit les erreurs Problem Details (RFC 9457).
let authSource = async () => ({})
export const setAuthSource = (fn) => { authSource = fn }

export class ApiError extends Error {
  constructor(status, detail, body) {
    super(detail || `HTTP ${status}`)
    this.status = status
    this.detail = detail
    this.body = body
  }
}

export async function request(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json', ...(await authSource()) }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  let res
  try {
    res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  } catch {
    throw new ApiError(0, null)
  }
  if (res.status === 204) return null
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { data = text }
  if (!res.ok) {
    // Gateway/proxy sans service derrière : 502/504 = service injoignable
    const status = res.status === 502 || res.status === 504 ? (data?.detail ? res.status : 0) : res.status
    throw new ApiError(status, data?.detail || data?.message || null, data)
  }
  return data
}
