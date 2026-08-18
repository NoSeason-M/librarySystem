import http from './index'

export interface LoginParams {
  username: string
  password: string
  captchaKey?: string
  captchaCode?: string
}

export interface LoginResult {
  accessToken: string
  expiresIn: number
  refreshToken: string
  userId: number
  username: string
  realName: string
  roles: string[]
  permissions: string[]
  menus: number[]
}

export interface CaptchaResult {
  captchaKey: string
  captchaImage: string
}

export interface RegisterParams {
  username: string
  realName: string
  email: string
  phone: string
  readerType: string
  password: string
  confirmPassword: string
}

/** Login */
export async function loginApi(params: LoginParams): Promise<LoginResult> {
  return http.post('/auth/login', params) as any
}

/** Logout — send refreshToken so the backend can revoke it too */
export async function logoutApi(): Promise<void> {
  const refreshToken = localStorage.getItem('refreshToken') || ''
  return http.post('/auth/logout', { refreshToken }) as any
}

/** Logout helper — call API (best-effort), then always clear local session */
export async function doLogout(): Promise<void> {
  try {
    await logoutApi()
  } catch {
    /* ignore — always clear local state even if the request fails */
  }
  localStorage.clear()
}

/** Get captcha */
export async function getCaptchaApi(): Promise<CaptchaResult> {
  return http.get('/auth/captcha') as any
}

/** Refresh token */
export async function refreshTokenApi(refreshToken: string): Promise<{ accessToken: string; refreshToken: string; expiresIn: number }> {
  return http.post('/auth/refresh', { refreshToken }) as any
}

/** Register */
export async function registerApi(params: RegisterParams): Promise<any> {
  return http.post('/auth/register', params) as any
}

/** Get current user (roles + permissions) */
export async function meApi(): Promise<LoginResult> {
  return http.get('/auth/me') as any
}

/** Change password */
export async function changePassword(data: { oldPassword: string; newPassword: string; confirmPassword: string }): Promise<void> {
  return http.put('/auth/password', data) as any
}
