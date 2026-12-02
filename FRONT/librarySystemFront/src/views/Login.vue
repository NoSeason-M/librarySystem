<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { loginApi, getCaptchaApi } from '../api/auth'

import AppLogo from '../components/AppLogo.vue'
import AnimatedCharacters from '../components/AnimatedCharacters.vue'
import ContactModal from '../components/ContactModal.vue'
import BrandEntrance from '../components/BrandEntrance.vue'
import { initAnimatedCharacters, type AnimatedCharacters as CharAnim } from '../lib/animatedCharacters'
import { shouldPlayBrandEntrance } from '../lib/brandEntrance'

const router = useRouter()

// ---------- Form State ----------
const form = reactive({
  username: '',
  password: '',
  captchaKey: '',
  captchaCode: '',
})

const loading = ref(false)
const errorMsg = ref('')
const rememberMe = ref(false)
const loginFailedCount = ref(0)
const showCaptcha = ref(false)

// Forgot password
const showForgotModal = ref(false)
const forgotEmail = ref('')
const forgotLoading = ref(false)
const forgotMsg = ref('')
const forgotError = ref('')
const newPassword = ref('')

// Contact modal
const showContact = ref(false)

// 品牌入场动画：仅当本页会话首次路由就是登录页时播放一次
// 刷新可播（模块重新求值）；注册页返回 / 退出登录不播（模块状态在 SPA 跳转中保留）
const showEntrance = ref(shouldPlayBrandEntrance())
function handleEntranceDone() {
  showEntrance.value = false
}

// ---------- 动画角色引擎 ----------
const pageRoot = ref<HTMLElement | null>(null)
let charAnim: CharAnim | null = null

async function handleForgotPassword() {
  if (!forgotEmail.value.trim()) { forgotError.value = '请输入邮箱地址'; return }
  forgotLoading.value = true
  forgotError.value = ''
  forgotMsg.value = ''
  newPassword.value = ''
  try {
    const http = await import('../api/index')
    const result: any = await http.default.post('/auth/forgot-password', { email: forgotEmail.value.trim() })
    forgotMsg.value = result.message || '密码已重置'
    newPassword.value = result.newPassword || ''
  } catch (err: any) {
    forgotError.value = err.message || '重置失败'
  } finally {
    forgotLoading.value = false
  }
}

function openForgotModal() {
  showForgotModal.value = true
  forgotEmail.value = ''
  forgotMsg.value = ''
  forgotError.value = ''
  newPassword.value = ''
}

function closeForgotModal() {
  showForgotModal.value = false
}

// ---------- Captcha ----------
const captchaImage = ref('')

async function loadCaptcha() {
  try {
    const data = await getCaptchaApi()
    captchaImage.value = data.captchaImage
    form.captchaKey = data.captchaKey
    form.captchaCode = ''
    showCaptcha.value = true
  } catch {
    // captcha server error — non-critical, login still works without it
    showCaptcha.value = false
  }
}

// ---------- Login ----------
async function handleLogin() {
  if (!form.username.trim()) {
    errorMsg.value = '请输入用户名'
    charAnim?.triggerLoginError()
    return
  }
  if (!form.password) {
    errorMsg.value = '请输入密码'
    charAnim?.triggerLoginError()
    return
  }

  loading.value = true
  errorMsg.value = ''

  try {
    const params: any = {
      username: form.username.trim(),
      password: form.password,
    }
    // Add captcha if visible
    if (showCaptcha.value) {
      params.captchaKey = form.captchaKey
      params.captchaCode = form.captchaCode
    }

    const data = await loginApi(params)
    localStorage.setItem('accessToken', data.accessToken)
    localStorage.setItem('refreshToken', data.refreshToken)
    localStorage.setItem('userId', String(data.userId))
    localStorage.setItem('username', data.username)
    localStorage.setItem('realName', data.realName)
    localStorage.setItem('roles', JSON.stringify(data.roles))
    localStorage.setItem('permissions', JSON.stringify(data.permissions || []))
    localStorage.setItem('menus', JSON.stringify(data.menus || []))

    loginFailedCount.value = 0
    // Redirect based on role
    if (data.roles.includes('ROLE_ADMIN') || data.roles.includes('ROLE_LIBRARIAN') || data.roles.includes('ROLE_CATALOGER')) {
      router.push('/admin')
    } else {
      router.push('/home')
    }
  } catch (err: any) {
    loginFailedCount.value++
    // Show captcha after 3 failed attempts (per PRD 5.2 security requirement)
    if (loginFailedCount.value >= 3) {
      loadCaptcha()
    }
    errorMsg.value = err.message || '登录失败，请检查用户名或密码'
    charAnim?.triggerLoginError()
  } finally {
    loading.value = false
  }
}

function goToRegister() {
  router.push('/register')
}

// Start the animated characters engine + pre-fill remembered username
onMounted(() => {
  if (pageRoot.value) {
    charAnim = initAnimatedCharacters(pageRoot.value)
  }
  const saved = localStorage.getItem('rememberedUsername')
  if (saved) {
    form.username = saved
    rememberMe.value = true
  }
})

onBeforeUnmount(() => {
  charAnim?.destroy()
  charAnim = null
})
</script>

<template>
  <div class="login-page" ref="pageRoot">
    <!-- 品牌入场动画：全屏覆盖，播完淡出 -->
    <transition name="brand-fade">
      <BrandEntrance v-if="showEntrance" @done="handleEntranceDone" />
    </transition>

    <!-- 左右面板的外框卡片（带阴影） -->
    <div class="page-shell">
    <!-- Left Panel -->
    <div class="left-panel">
      <div class="logo">
        <span class="logo-chip"><AppLogo :size="20" color="#1a1a2e" /></span>
        <span>LibraryOS</span>
      </div>

      <div class="characters-wrapper">
        <AnimatedCharacters />
      </div>

      <div class="footer-links">
        <a href="#" @click.prevent>隐私政策</a>
        <a href="#" @click.prevent>服务条款</a>
        <a href="#" @click.prevent="showContact = true">联系我们</a>
      </div>
    </div>

    <!-- Right Panel -->
    <div class="right-panel">
      <div class="form-container">
        <div class="sparkle-icon">
          <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M12 2L13.5 9H10.5L12 2Z" fill="#1a1a2e"/>
            <path d="M12 22L10.5 15H13.5L12 22Z" fill="#1a1a2e"/>
            <path d="M2 12L9 10.5V13.5L2 12Z" fill="#1a1a2e"/>
            <path d="M22 12L15 13.5V10.5L22 12Z" fill="#1a1a2e"/>
          </svg>
        </div>
        <div class="form-header">
          <h1>Welcome back!</h1>
          <p>请输入你的登录信息</p>
        </div>

        <form @submit.prevent="handleLogin">
          <!-- Username -->
          <div class="form-group">
            <label for="login-username">用户名</label>
            <div class="input-wrapper">
              <input id="login-username" v-model="form.username" type="text" placeholder="请输入用户名" data-char-email />
            </div>
          </div>

          <!-- Password -->
          <div class="form-group">
            <label for="login-password">密码</label>
            <div class="input-wrapper">
              <input id="login-password" v-model="form.password" type="password" placeholder="••••••••" data-char-password />
              <button type="button" class="toggle-password" data-char-toggle aria-label="切换密码可见性">
                <svg data-char-eye width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="display:none;">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path>
                  <circle cx="12" cy="12" r="3"></circle>
                </svg>
                <svg data-char-eye-off width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"></path>
                  <line x1="1" y1="1" x2="23" y2="23"></line>
                </svg>
              </button>
            </div>
          </div>

          <!-- Captcha (shown after failed attempts) -->
          <div v-if="showCaptcha" class="form-group">
            <label for="login-captcha">验证码</label>
            <div class="captcha-row">
              <div class="input-wrapper">
                <input id="login-captcha" v-model="form.captchaCode" type="text" maxlength="4" placeholder="输入验证码" />
              </div>
              <div class="captcha-image" @click="loadCaptcha">
                <img v-if="captchaImage" :src="captchaImage" alt="验证码" />
              </div>
            </div>
          </div>

          <!-- Options -->
          <div class="form-options">
            <label class="remember-me">
              <input v-model="rememberMe" type="checkbox" /> 记住我
            </label>
            <a href="#" class="forgot-link" @click.prevent="openForgotModal">忘记密码？</a>
          </div>

          <!-- Error message -->
          <div v-if="errorMsg" class="error-msg">{{ errorMsg }}</div>

          <!-- Login Button -->
          <button type="submit" class="btn-login" :disabled="loading">
            <span class="btn-text">
              <span v-if="loading" class="spinner"></span>
              <span v-else>登 录</span>
            </span>
            <span class="btn-hover-content">
              <span>登 录</span>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
            </span>
          </button>
        </form>

        <div class="signup-link">
          还没有账号？ <a href="#" @click.prevent="goToRegister">立即注册</a>
        </div>
      </div>
    </div>
    </div>

    <!-- Forgot Password Modal -->
    <div v-if="showForgotModal" class="modal-overlay" @click.self="closeForgotModal">
      <div class="modal">
        <div class="modal__header">
          <h2 class="modal__title">忘记密码</h2>
          <button class="modal__close" @click="closeForgotModal">✕</button>
        </div>
        <div class="modal__body">
          <p class="modal__desc">请输入注册邮箱，我们将为你重置密码。</p>
          <div class="field">
            <label class="field-label">邮箱</label>
            <div class="input-box">
              <input v-model="forgotEmail" type="email" placeholder="请输入邮箱" @keyup.enter="handleForgotPassword" />
            </div>
          </div>
          <div v-if="forgotError" class="msg msg--error">{{ forgotError }}</div>
          <div v-if="forgotMsg" class="msg msg--success">
            <p>{{ forgotMsg }}</p>
            <p v-if="newPassword" class="new-pwd">新密码： <strong>{{ newPassword }}</strong></p>
            <p class="pwd-hint">登录后请及时修改密码。</p>
          </div>
        </div>
        <div class="modal__footer">
          <button class="btn-cancel" @click="closeForgotModal">取消</button>
          <button class="btn-primary" :disabled="forgotLoading" @click="handleForgotPassword">
            <span v-if="forgotLoading" class="spinner"></span>
            <span v-else>重置密码</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Contact Modal -->
    <ContactModal :visible="showContact" @close="showContact = false" />
  </div>
</template>

<style scoped>
/* ============ LOGIN PAGE ============ */
.login-page {
  display: grid;
  height: 100vh;
  padding: 20px;
  font-family: var(--font-sans, Inter, -apple-system, BlinkMacSystemFont, sans-serif);
  /* 背景渐变：取自卡片配色（左灰 #E9E9E9 → 右白 #FFFFFF），对角铺开 */
  background: linear-gradient(135deg, #e9e9e9 0%, #ffffff 100%);
}

/* ===== 左右面板外框卡片（柔和阴影） ===== */
.page-shell {
  display: grid;
  grid-template-columns: 1fr 1fr;
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(26, 26, 46, 0.08), 0 10px 34px rgba(26, 26, 46, 0.13);
}

/* ===== Left Panel ===== */
.left-panel {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  background: #E9E9E9;
  padding: 40px 48px;
  overflow: hidden;
  border-radius: 20px 0 0 20px;
}

.left-panel .logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 600;
  color: #1a1a2e;
  z-index: 10;
  position: relative;
}

.logo-chip {
  display: inline-flex;
}

.characters-wrapper {
  position: relative;
  z-index: 10;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  height: 420px;
}

.left-panel .footer-links {
  display: flex;
  gap: 28px;
  font-size: 13px;
  color: rgba(80,70,90,0.7);
  z-index: 10;
  position: relative;
}

.left-panel .footer-links a {
  color: inherit;
  text-decoration: none;
  transition: color 0.2s;
}

.left-panel .footer-links a:hover { color: #333; }

/* ===== Right Panel ===== */
.right-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  padding: 40px;
  overflow: hidden;
  border-radius: 0 20px 20px 0;
}

.form-container {
  width: 100%;
  max-width: 400px;
}

/* Sparkle icon */
.sparkle-icon {
  display: flex;
  justify-content: center;
  margin-bottom: 24px;
}

.sparkle-icon svg {
  width: 32px;
  height: 32px;
}

.form-header {
  text-align: center;
  margin-bottom: 36px;
}

.form-header h1 {
  font-size: 28px;
  font-weight: 700;
  color: #1a1a2e;
  letter-spacing: -0.5px;
  margin-bottom: 6px;
}

.form-header p {
  font-size: 14px;
  color: #888;
  margin: 0;
}

/* Form fields */
.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: #333;
  margin-bottom: 8px;
}

.form-group .input-wrapper {
  position: relative;
}

.form-group input {
  width: 100%;
  height: 48px;
  border: none;
  border-bottom: 1.5px solid #e0e0e0;
  padding: 0 40px 0 0;
  font-size: 15px;
  font-family: inherit;
  color: #1a1a2e;
  background: transparent;
  outline: none;
  transition: border-color 0.3s;
}

.form-group input:focus {
  border-bottom-color: #5B21B6;
}

.form-group input::placeholder {
  color: #ccc;
}

.form-group input[type="password"]:not(:placeholder-shown) {
  font-family: inherit;
  letter-spacing: 2px;
}

.toggle-password {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  cursor: pointer;
  color: #666;
  padding: 6px;
  transition: color 0.2s;
}

.toggle-password:hover { color: #333; }

/* Captcha row */
.captcha-row {
  display: flex;
  gap: 12px;
  align-items: center;
}

.captcha-row .input-wrapper {
  flex: 1;
}

.captcha-image {
  width: 96px;
  height: 40px;
  border-radius: 8px;
  background: #E0E7FF;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  overflow: hidden;
  flex-shrink: 0;
}

.captcha-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* Remember & Forgot */
.form-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.remember-me {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #555;
  cursor: pointer;
}

.remember-me input[type="checkbox"] {
  width: 16px;
  height: 16px;
  accent-color: #5B21B6;
  cursor: pointer;
}

.forgot-link {
  font-size: 13px;
  color: #5B21B6;
  text-decoration: none;
  font-weight: 500;
  transition: opacity 0.2s;
}

.forgot-link:hover { opacity: 0.8; }

/* Error message */
.error-msg {
  display: block;
  padding: 10px 14px;
  font-size: 13px;
  color: #dc2626;
  background: rgba(220,38,38,0.08);
  border: 1px solid rgba(220,38,38,0.2);
  border-radius: 10px;
  margin-bottom: 16px;
}

/* Buttons */
.btn-login {
  position: relative;
  width: 100%;
  height: 50px;
  border-radius: 25px;
  border: 1.5px solid #1a1a2e;
  background: #1a1a2e;
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
  overflow: hidden;
  margin-bottom: 14px;
  transition: all 0.3s;
}

.btn-login:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  pointer-events: none;
}

.btn-login .btn-text {
  display: inline-block;
  transition: all 0.3s;
}

.btn-login .btn-hover-content {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: #5B21B6;
  color: #fff;
  opacity: 0;
  transition: all 0.3s;
  border-radius: 25px;
}

.btn-login:hover .btn-text {
  transform: translateX(40px);
  opacity: 0;
}

.btn-login:hover .btn-hover-content {
  opacity: 1;
}

.spinner {
  width: 18px;
  height: 18px;
  border: 2px solid #fff;
  border-top-color: transparent;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
  display: inline-block;
  vertical-align: middle;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* Sign up link */
.signup-link {
  text-align: center;
  font-size: 13px;
  color: #888;
  margin-top: 32px;
}

.signup-link a {
  color: #1a1a2e;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
}

.signup-link a:hover { text-decoration: underline; }

/* 品牌入场动画：覆盖层淡出 */
.brand-fade-leave-active { transition: opacity 0.6s ease, transform 0.6s ease; }
.brand-fade-leave-to { opacity: 0; transform: scale(1.05); }

/* ===== Forgot Password Modal ===== */
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.45); display: flex; align-items: center; justify-content: center; z-index: 1000; padding: 24px; }
.modal { width: 100%; max-width: 420px; background: var(--bg-primary,#FFF); border-radius: var(--card-radius,16px); display: flex; flex-direction: column; }
.modal__header { display: flex; justify-content: space-between; align-items: center; padding: 24px 28px 0; }
.modal__title { font-family: var(--font-sans,Inter); font-size: 20px; font-weight: 600; color: var(--text-primary,#1A1A1A); margin: 0; }
.modal__close { width: 32px; height: 32px; border-radius: 8px; background: var(--bg-secondary,#F7F8FA); border: none; font-size: 14px; color: var(--text-muted,#888); cursor: pointer; display: flex; align-items: center; justify-content: center; }
.modal__close:hover { background: var(--border,#E5E7EB); }
.modal__body { padding: 20px 28px; display: flex; flex-direction: column; gap: 14px; }
.modal__footer { display: flex; gap: 12px; justify-content: flex-end; padding: 16px 28px 24px; }
.modal__desc { font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-secondary,#666); margin: 0; line-height: 1.5; }
.field { display: flex; flex-direction: column; gap: 6px; }
.field-label { font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1A1A); }
.input-box { padding: 10px 14px; border-radius: var(--input-radius,12px); background: var(--bg-secondary,#F7F8FA); border: 1.5px solid var(--border,#E5E7EB); }
.input-box:focus-within { border-color: var(--accent,#6366F1); }
.input-box input { width: 100%; background: transparent; border: none; outline: none; font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-primary,#1A1A1A); }
.msg { padding: 10px 14px; border-radius: 8px; font-family: var(--font-sans,Inter); font-size: 13px; line-height: 1.5; }
.msg--error { background: rgba(248,113,113,0.1); color: var(--danger,#EF4444); }
.msg--success { background: rgba(16,185,129,0.1); color: var(--success,#10B981); }
.new-pwd { font-family: var(--font-mono,'Geist Mono',monospace); font-size: 14px; margin: 4px 0; }
.pwd-hint { font-size: 12px; opacity: 0.7; margin: 2px 0 0; }
.btn-cancel { padding: 10px 24px; border-radius: var(--button-radius,10px); background: var(--bg-primary,#FFF); color: var(--text-secondary,#666); font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 500; border: 1.5px solid var(--border,#E5E7EB); cursor: pointer; }
.btn-cancel:hover { background: var(--bg-secondary,#F7F8FA); }
.btn-primary { display: flex; align-items: center; justify-content: center; padding: 10px 24px; border-radius: var(--button-radius,10px); background: #5B21B6; color: #fff; font-size: 14px; font-weight: 600; transition: opacity 0.2s; border: none; cursor: pointer; }
.btn-primary:hover:not(:disabled) { opacity: 0.9; }
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }

/* ===== 入场动画 ===== */
.logo { animation: fadeDown 0.7s cubic-bezier(0.22, 0.7, 0.25, 1) 0.15s both; }
.characters-wrapper { animation: fadeUp 0.9s cubic-bezier(0.22, 0.7, 0.25, 1) 0.25s both; }
.left-panel .footer-links { animation: fadeUp 0.7s cubic-bezier(0.22, 0.7, 0.25, 1) 0.65s both; }

.sparkle-icon { animation: pop 0.6s cubic-bezier(0.34, 1.56, 0.64, 1) 0.3s both; }
.form-header { animation: fadeUp 0.7s cubic-bezier(0.22, 0.7, 0.25, 1) 0.35s both; }
form { animation: fadeUp 0.7s cubic-bezier(0.22, 0.7, 0.25, 1) 0.5s both; }
.signup-link { animation: fadeUp 0.6s cubic-bezier(0.22, 0.7, 0.25, 1) 0.7s both; }

@keyframes fadeUp {
  from { opacity: 0; translate: 0 26px; }
  to   { opacity: 1; translate: 0 0; }
}
@keyframes fadeDown {
  from { opacity: 0; translate: 0 -14px; }
  to   { opacity: 1; translate: 0 0; }
}
@keyframes pop {
  from { opacity: 0; transform: scale(0.55); }
  to   { opacity: 1; transform: scale(1); }
}

@media (prefers-reduced-motion: reduce) {
  .logo, .characters-wrapper, .left-panel .footer-links,
  .sparkle-icon, .form-header, form, .signup-link { animation: none; }
}

/* ===== Responsive ===== */
@media (max-width: 900px) {
  .page-shell { grid-template-columns: 1fr; }
  .left-panel { display: none; }
}
</style>
