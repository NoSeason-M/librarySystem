<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { registerApi } from '../api/auth'
import type { LoginResult } from '../api/auth'
import AppLogo from '../components/AppLogo.vue'
import AnimatedCharacters from '../components/AnimatedCharacters.vue'
import ContactModal from '../components/ContactModal.vue'
import { initAnimatedCharacters, type AnimatedCharacters as CharAnim } from '../lib/animatedCharacters'

const router = useRouter()

const form = reactive({
  username: '',
  realName: '',
  email: '',
  phone: '',
  readerType: 'STUDENT',
  password: '',
  confirmPassword: '',
  agreeTerms: false,
})

const loading = ref(false)
const errorMsg = ref('')
const registered = ref<LoginResult | null>(null)

// Contact modal
const showContact = ref(false)

// ---------- 动画角色引擎 ----------
const pageRoot = ref<HTMLElement | null>(null)
let charAnim: CharAnim | null = null

const readerTypes = [
  { value: 'STUDENT', label: '学生' },
  { value: 'TEACHER', label: '教师' },
  { value: 'STAFF', label: '职工' },
  { value: 'EXTERNAL', label: '校外' },
]

function validate(): boolean {
  if (!form.username.trim()) {
    errorMsg.value = '请输入用户名'
    return false
  }
  if (!form.realName.trim()) {
    errorMsg.value = '请输入真实姓名'
    return false
  }
  if (!form.email.trim()) {
    errorMsg.value = '请输入邮箱'
    return false
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) {
    errorMsg.value = '请输入有效的邮箱地址'
    return false
  }
  if (!form.password) {
    errorMsg.value = '请输入密码'
    return false
  }
  if (form.password.length < 6) {
    errorMsg.value = '密码至少需要 6 位字符'
    return false
  }
  if (form.password !== form.confirmPassword) {
    errorMsg.value = '两次输入的密码不一致'
    return false
  }
  if (!form.agreeTerms) {
    errorMsg.value = '请先同意服务条款'
    return false
  }
  return true
}

async function handleRegister() {
  errorMsg.value = ''
  registered.value = null
  if (!validate()) {
    charAnim?.triggerLoginError()
    return
  }

  loading.value = true
  try {
    const result = await registerApi({
      username: form.username.trim(),
      realName: form.realName.trim(),
      email: form.email.trim(),
      phone: form.phone.trim(),
      readerType: form.readerType,
      password: form.password,
      confirmPassword: form.confirmPassword,
    })
    registered.value = result
    // Auto-redirect to login after 3 seconds
    setTimeout(() => {
      router.push('/login')
    }, 3000)
  } catch (err: any) {
    errorMsg.value = err.message || '注册失败，请稍后重试'
    charAnim?.triggerLoginError()
  } finally {
    loading.value = false
  }
}

function goToLogin() {
  router.push('/login')
}

// Start the animated characters engine
onMounted(() => {
  if (pageRoot.value) {
    charAnim = initAnimatedCharacters(pageRoot.value)
  }
})

onBeforeUnmount(() => {
  charAnim?.destroy()
  charAnim = null
})
</script>

<template>
  <div class="register-page" ref="pageRoot">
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
          <h1>Create an Account</h1>
          <p>加入我们的图书馆社区</p>
        </div>

        <!-- Error message -->
        <div v-if="errorMsg" class="error-msg">{{ errorMsg }}</div>

        <!-- Registration Success Result -->
        <div v-if="registered" class="register-result">
          <div class="register-result__icon">✅</div>
          <h2 class="register-result__title">注册成功！</h2>
          <div class="register-result__item">
            <span class="register-result__label">你的用户名：</span>
            <span class="register-result__value">{{ registered.username }}</span>
          </div>
          <div class="register-result__item">
            <span class="register-result__label">你的密码：</span>
            <span class="register-result__value">{{ form.password }}</span>
          </div>
          <p class="register-result__hint">即将跳转到登录页...</p>
          <button class="btn-login" @click="router.push('/login')">
            <span class="btn-text">前往登录</span>
            <span class="btn-hover-content">
              <span>前往登录</span>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
            </span>
          </button>
        </div>

        <!-- Form fields (hidden after registration) -->
        <form v-else @submit.prevent="handleRegister">
          <!-- Username + Real Name -->
          <div class="row-2col">
            <div class="form-group">
              <label for="reg-username">用户名</label>
              <div class="input-wrapper">
                <input id="reg-username" v-model="form.username" type="text" placeholder="请输入用户名" data-char-email />
              </div>
            </div>
            <div class="form-group">
              <label for="reg-realname">真实姓名</label>
              <div class="input-wrapper">
                <input id="reg-realname" v-model="form.realName" type="text" placeholder="请输入真实姓名" />
              </div>
            </div>
          </div>

          <!-- Email -->
          <div class="form-group">
            <label for="reg-email">邮箱</label>
            <div class="input-wrapper">
              <input id="reg-email" v-model="form.email" type="email" placeholder="请输入邮箱" />
            </div>
          </div>

          <!-- Phone -->
          <div class="form-group">
            <label for="reg-phone">手机号码</label>
            <div class="input-wrapper">
              <input id="reg-phone" v-model="form.phone" type="tel" placeholder="请输入手机号码" />
            </div>
          </div>

          <!-- Reader Type + Password -->
          <div class="row-2col">
            <div class="form-group">
              <label for="reg-reader-type">读者类型</label>
              <div class="input-wrapper">
                <select id="reg-reader-type" v-model="form.readerType">
                  <option v-for="t in readerTypes" :key="t.value" :value="t.value">{{ t.label }}</option>
                </select>
              </div>
            </div>
            <div class="form-group">
              <label for="reg-password">密码</label>
              <div class="input-wrapper">
                <input id="reg-password" v-model="form.password" type="password" placeholder="••••••••" data-char-password />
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
          </div>

          <!-- Confirm Password -->
          <div class="form-group">
            <label for="reg-confirm">确认密码</label>
            <div class="input-wrapper">
              <input id="reg-confirm" v-model="form.confirmPassword" type="password" placeholder="••••••••" />
            </div>
          </div>

          <!-- Terms -->
          <label class="terms-row">
            <input v-model="form.agreeTerms" type="checkbox" />
            <span>我已阅读并同意《服务条款》和《隐私政策》</span>
          </label>

          <!-- Register Button -->
          <button type="submit" class="btn-login" :disabled="loading">
            <span class="btn-text">
              <span v-if="loading" class="spinner"></span>
              <span v-else>注 册</span>
            </span>
            <span class="btn-hover-content">
              <span>注 册</span>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
            </span>
          </button>

          <div class="signup-link">
            已有账号？ <a href="#" @click.prevent="goToLogin">立即登录</a>
          </div>
        </form>
      </div>
    </div>
    </div>

    <!-- Contact Modal -->
    <ContactModal :visible="showContact" @close="showContact = false" />
  </div>
</template>

<style scoped>
/* ============ REGISTER PAGE ============ */
.register-page {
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
  overflow-y: auto;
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
  margin-bottom: 20px;
}

.sparkle-icon svg {
  width: 32px;
  height: 32px;
}

.form-header {
  text-align: center;
  margin-bottom: 28px;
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
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: #333;
  margin-bottom: 6px;
}

.form-group .input-wrapper {
  position: relative;
}

.form-group input,
.form-group select {
  width: 100%;
  height: 44px;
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

.form-group select {
  padding-right: 0;
  cursor: pointer;
}

.form-group input:focus,
.form-group select:focus {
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

/* Two-column row */
.row-2col {
  display: flex;
  gap: 16px;
}

.row-2col .form-group {
  flex: 1;
  min-width: 0;
}

/* Terms */
.terms-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #555;
  cursor: pointer;
  margin-bottom: 20px;
}

.terms-row input[type="checkbox"] {
  width: 16px;
  height: 16px;
  accent-color: #5B21B6;
  cursor: pointer;
  margin: 0;
}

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
  margin-top: 24px;
}

.signup-link a {
  color: #1a1a2e;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
}

.signup-link a:hover { text-decoration: underline; }

/* ===== Registration Result ===== */
.register-result {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
}
.register-result__icon { font-size: 48px; }
.register-result__title {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 20px;
  font-weight: 600;
  color: #1a1a2e;
  margin: 0;
}
.register-result__item {
  display: flex;
  gap: 8px;
  align-items: center;
  background: var(--bg-secondary, #F7F8FA);
  padding: 10px 16px;
  border-radius: 10px;
  width: 100%;
}
.register-result__label {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 13px;
  color: var(--text-muted, #888888);
  min-width: 110px;
}
.register-result__value {
  font-family: var(--font-mono, 'Geist Mono', monospace);
  font-size: 14px;
  font-weight: 600;
  color: #5B21B6;
}
.register-result__hint {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 12px;
  color: var(--text-muted, #888888);
  margin: 0;
}

/* ===== 入场动画 ===== */
.logo { animation: fadeDown 0.7s cubic-bezier(0.22, 0.7, 0.25, 1) 0.15s both; }
.characters-wrapper { animation: fadeUp 0.9s cubic-bezier(0.22, 0.7, 0.25, 1) 0.25s both; }
.left-panel .footer-links { animation: fadeUp 0.7s cubic-bezier(0.22, 0.7, 0.25, 1) 0.65s both; }

.sparkle-icon { animation: pop 0.6s cubic-bezier(0.34, 1.56, 0.64, 1) 0.3s both; }
.form-header { animation: fadeUp 0.7s cubic-bezier(0.22, 0.7, 0.25, 1) 0.35s both; }
form { animation: fadeUp 0.7s cubic-bezier(0.22, 0.7, 0.25, 1) 0.5s both; }
.signup-link { animation: fadeUp 0.6s cubic-bezier(0.22, 0.7, 0.25, 1) 0.7s both; }
.register-result { animation: fadeUp 0.6s cubic-bezier(0.22, 0.7, 0.25, 1) 0.1s both; }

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
  .sparkle-icon, .form-header, form, .signup-link, .register-result { animation: none; }
}

/* ===== Responsive ===== */
@media (max-width: 900px) {
  .page-shell { grid-template-columns: 1fr; }
  .left-panel { display: none; }
  .right-panel { padding: 24px; }
  .row-2col { flex-direction: column; gap: 0; }
}
</style>
