const tokenKey = 'system-token'
const userKey = 'system-user'
const roles = ['ADMIN', 'EMPLOYEE', 'CUSTOMER']

export function getSession() {
  const token = localStorage.getItem(tokenKey)
  try {
    const user = JSON.parse(localStorage.getItem(userKey) || 'null')
    return token && Number.isInteger(user?.id) && roles.includes(user.role) ? { token, user } : null
  } catch {
    return null
  }
}

export function saveSession({ token, user }) {
  localStorage.setItem(tokenKey, token)
  localStorage.setItem(userKey, JSON.stringify(user))
}

export function clearSession() {
  localStorage.removeItem(tokenKey)
  localStorage.removeItem(userKey)
}

export function authorizationHeaders() {
  const session = getSession()
  return session ? { Authorization: 'Bearer ' + session.token } : {}
}
