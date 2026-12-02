<template>
  <div ref="pageRef" class="login-page">
    <AmbientBackground :variants="bgVariants" :interval="14000" />
    <div class="spotlight"></div>

    <div class="login-shell">
      <!-- ================= 左：品牌宣传区 ================= -->
      <section class="visual">
        <div class="visual-scrim"></div>

        <div class="visual-content">
          <a class="brand" href="/" @click.prevent="goHome">
            <span class="brand-badge">
              <img class="brand-logo" :src="logoUrl" alt="STO logo" />
            </span>
            <span class="brand-text">
              <span class="brand-name">STO</span>
              <span class="brand-sub">Smart Teacher Online</span>
            </span>
          </a>

          <div class="visual-hero">
            <div
              v-for="(src, idx) in heroSlides"
              :key="src"
              class="hero-slide"
              :class="{ active: idx === heroIndex }"
            >
              <img :src="src" alt="AI 教师课堂插画 {{ idx + 1 }}" />
            </div>
            <div class="hero-dots">
              <span
                v-for="(_, idx) in heroSlides"
                :key="idx"
                class="hero-dot"
                :class="{ on: idx === heroIndex }"
                @click="heroIndex = idx; resetHeroTimer()"
              ></span>
            </div>
          </div>

          <div class="visual-copy">
            <h1 class="hero-title">
              <span
                v-for="(ch, i) in heroChars"
                :key="i"
                :style="{ animationDelay: `${0.18 + i * 0.075}s` }"
              >{{ ch }}</span>
            </h1>
            <p class="visual-sub">与虚拟教师，随时开课</p>
            <ul class="feature-list">
              <li v-for="item in features" :key="item.title">
                <span class="feature-dot"></span>
                <strong>{{ item.title }}</strong>
              </li>
            </ul>
          </div>

          <button class="ghost-link" type="button" @click="goHome">← 返回首页</button>
        </div>
      </section>

      <!-- ================= 右：表单区 ================= -->
      <section class="panel">
        <div class="form-wrap" :class="{ shake }">
          <Transition name="view" mode="out-in">
            <!-- ---------- 登录 ---------- -->
            <div v-if="view === 'login'" key="login" class="view">
              <header class="view-head">
                <h2>登录 STO</h2>
                <p>选择身份后输入账号信息</p>
              </header>

              <div class="seg" role="tablist">
                <span class="seg-thumb" :style="thumbStyle"></span>
                <button
                  class="seg-btn"
                  :class="{ active: mode === 'ADMIN' }"
                  type="button"
                  role="tab"
                  @click="switchMode('ADMIN')"
                >
                  管理员
                </button>
                <button
                  class="seg-btn"
                  :class="{ active: mode === 'STUDENT' }"
                  type="button"
                  role="tab"
                  @click="switchMode('STUDENT')"
                >
                  学生
                </button>
              </div>

              <p class="mode-hint">
                {{ mode === 'ADMIN' ? '演示账号：admin / admin123' : '演示账号：student / 123456' }}
              </p>

              <div class="field">
                <label for="login-account">{{ accountLabel }}</label>
                <div class="input-wrap" :class="{ invalid: errors.username }">
                  <input
                    id="login-account"
                    v-model="loginForm.username"
                    :placeholder="accountPlaceholder"
                    autocomplete="username"
                    @keyup.enter="submitLogin"
                  />
                </div>
                <p v-if="errors.username" class="err">{{ errors.username }}</p>
              </div>

              <div class="field">
                <label for="login-password">密码</label>
                <div class="input-wrap" :class="{ invalid: errors.password }">
                  <input
                    id="login-password"
                    v-model="loginForm.password"
                    :type="showPwd ? 'text' : 'password'"
                    placeholder="请输入密码"
                    autocomplete="current-password"
                    @keyup.enter="submitLogin"
                  />
                  <button class="eye" type="button" :aria-label="showPwd ? '隐藏密码' : '显示密码'" @click="showPwd = !showPwd">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
                      <path d="M2 12s3.6-6.5 10-6.5S22 12 22 12s-3.6 6.5-10 6.5S2 12 2 12Z" stroke-linejoin="round" />
                      <circle cx="12" cy="12" r="2.8" />
                      <path v-if="!showPwd" d="M4 4l16 16" stroke-linecap="round" />
                    </svg>
                  </button>
                </div>
                <p v-if="errors.password" class="err">{{ errors.password }}</p>
              </div>

              <div class="field">
                <label for="login-captcha">图形验证码</label>
                <div class="captcha-row">
                  <div class="input-wrap" :class="{ invalid: errors.captcha }">
                    <input
                      id="login-captcha"
                      v-model="loginForm.captcha"
                      maxlength="4"
                      placeholder="请输入右侧字符"
                      autocomplete="off"
                      @keyup.enter="submitLogin"
                    />
                  </div>
                  <CaptchaCanvas ref="captchaRef" />
                </div>
                <p v-if="errors.captcha" class="err">{{ errors.captcha }}</p>
              </div>

              <div class="row-between">
                <label class="remember">
                  <input v-model="loginForm.remember" type="checkbox" />
                  <span>记住我</span>
                </label>
                <button class="link" type="button" @click="goView('reset')">忘记密码？</button>
              </div>

              <p v-if="errors.form" class="form-err">{{ errors.form }}</p>

              <button class="submit" type="button" :disabled="loading" @click="submitLogin">
                <span v-if="!loading">登 录</span>
                <span v-else class="spinner" aria-label="登录中"></span>
              </button>

              <p class="switch-line">
                还没有账号？<button class="link" type="button" @click="goView('register')">立即注册</button>
              </p>
            </div>

            <!-- ---------- 注册 ---------- -->
            <div v-else-if="view === 'register'" key="register" class="view">
              <header class="view-head">
                <h2>注册学生账号</h2>
                <p>使用手机号完成注册，注册后自动登录</p>
              </header>

              <div class="field">
                <label for="reg-phone">手机号</label>
                <div class="input-wrap" :class="{ invalid: errors.phone }">
                  <input id="reg-phone" v-model="regForm.phone" maxlength="11" placeholder="请输入 11 位手机号" />
                </div>
                <p v-if="errors.phone" class="err">{{ errors.phone }}</p>
              </div>

              <div class="field">
                <label for="reg-sms">短信验证码</label>
                <div class="captcha-row">
                  <div class="input-wrap" :class="{ invalid: errors.sms }">
                    <input id="reg-sms" v-model="regForm.sms" maxlength="6" placeholder="请输入 6 位验证码" />
                  </div>
                  <button class="sms-btn" type="button" :disabled="smsState.seconds > 0" @click="sendSms(regForm.phone, false)">
                    {{ smsState.seconds > 0 ? `${smsState.seconds}s 后重发` : '获取验证码' }}
                  </button>
                </div>
                <p v-if="errors.sms" class="err">{{ errors.sms }}</p>
              </div>

              <div class="field">
                <label for="reg-pwd">设置密码</label>
                <div class="input-wrap" :class="{ invalid: errors.password }">
                  <input id="reg-pwd" v-model="regForm.password" type="password" maxlength="20" placeholder="6-20 位字母或数字" />
                </div>
                <p v-if="errors.password" class="err">{{ errors.password }}</p>
              </div>

              <div class="field">
                <label for="reg-confirm">确认密码</label>
                <div class="input-wrap" :class="{ invalid: errors.confirm }">
                  <input id="reg-confirm" v-model="regForm.confirm" type="password" maxlength="20" placeholder="请再次输入密码" @keyup.enter="submitRegister" />
                </div>
                <p v-if="errors.confirm" class="err">{{ errors.confirm }}</p>
              </div>

              <button class="submit" type="button" :disabled="loading" @click="submitRegister">
                <span v-if="!loading">注册并登录</span>
                <span v-else class="spinner"></span>
              </button>

              <p class="switch-line">
                已有账号？<button class="link" type="button" @click="goView('login')">返回登录</button>
              </p>
            </div>

            <!-- ---------- 找回密码 ---------- -->
            <div v-else key="reset" class="view">
              <header class="view-head">
                <h2>找回密码</h2>
                <p>通过注册手机号验证后重置密码</p>
              </header>

              <div class="field">
                <label for="reset-phone">手机号</label>
                <div class="input-wrap" :class="{ invalid: errors.phone }">
                  <input id="reset-phone" v-model="resetForm.phone" maxlength="11" placeholder="请输入注册时的手机号" />
                </div>
                <p v-if="errors.phone" class="err">{{ errors.phone }}</p>
              </div>

              <div class="field">
                <label for="reset-sms">短信验证码</label>
                <div class="captcha-row">
                  <div class="input-wrap" :class="{ invalid: errors.sms }">
                    <input id="reset-sms" v-model="resetForm.sms" maxlength="6" placeholder="请输入 6 位验证码" />
                  </div>
                  <button class="sms-btn" type="button" :disabled="smsState.seconds > 0" @click="sendSms(resetForm.phone, true)">
                    {{ smsState.seconds > 0 ? `${smsState.seconds}s 后重发` : '获取验证码' }}
                  </button>
                </div>
                <p v-if="errors.sms" class="err">{{ errors.sms }}</p>
              </div>

              <div class="field">
                <label for="reset-pwd">新密码</label>
                <div class="input-wrap" :class="{ invalid: errors.password }">
                  <input id="reset-pwd" v-model="resetForm.password" type="password" maxlength="20" placeholder="6-20 位字母或数字" />
                </div>
                <p v-if="errors.password" class="err">{{ errors.password }}</p>
              </div>

              <div class="field">
                <label for="reset-confirm">确认新密码</label>
                <div class="input-wrap" :class="{ invalid: errors.confirm }">
                  <input id="reset-confirm" v-model="resetForm.confirm" type="password" maxlength="20" placeholder="请再次输入新密码" @keyup.enter="submitReset" />
                </div>
                <p v-if="errors.confirm" class="err">{{ errors.confirm }}</p>
              </div>

              <button class="submit" type="button" :disabled="loading" @click="submitReset">
                <span v-if="!loading">重置密码</span>
                <span v-else class="spinner"></span>
              </button>

              <p class="switch-line">
                想起密码了？<button class="link" type="button" @click="goView('login')">返回登录</button>
              </p>
            </div>
          </Transition>
        </div>
      </section>
    </div>

    <SmsCodeNotice ref="smsRef" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AmbientBackground from '@/components/AmbientBackground.vue'
import CaptchaCanvas from '@/components/CaptchaCanvas.vue'
import SmsCodeNotice from '@/components/SmsCodeNotice.vue'
import { createSmsCode, mockRegister, mockResetPassword, phoneExists } from '@/api/mock-auth'
import { login } from '@/api'
import { useUserStore } from '@/stores/user'
import logoUrl from '@/assets/logo.png'
import heroUrl3 from '@/assets/login-hero3.png'
import heroUrl4 from '@/assets/login-hero4.png'
import heroUrl5 from '@/assets/login-hero5.png'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const bgVariants = ['aurora', 'mesh']
const heroSlides = [heroUrl3, heroUrl4, heroUrl5]
const heroIndex = ref(0)
let heroTimer = null

function startHeroTimer() {
  heroTimer = setInterval(() => {
    heroIndex.value = (heroIndex.value + 1) % heroSlides.length
  }, 4200)
}
function resetHeroTimer() {
  if (heroTimer) { clearInterval(heroTimer); startHeroTimer() }
}

// ---------- 交互动效 ----------
const heroChars = ['欢', '迎', '回', '来']
const pageRef = ref(null)

function onPageMove(e) {
  const el = pageRef.value
  if (!el) return
  el.style.setProperty('--sx', `${e.clientX}px`)
  el.style.setProperty('--sy', `${e.clientY}px`)
}

onMounted(() => {
  window.addEventListener('pointermove', onPageMove, { passive: true })
  startHeroTimer()
})

const features = [
  { title: '虚拟教师随时答疑' },
  { title: '课件智能解析' },
  { title: '学情数据可视化' }
]

// ---------- 视图与模式 ----------
const view = ref('login')
const mode = ref('ADMIN')
const loading = ref(false)
const shake = ref(false)
const showPwd = ref(false)

const thumbStyle = computed(() => ({
  transform: mode.value === 'ADMIN' ? 'translateX(0)' : 'translateX(100%)'
}))

const accountLabel = computed(() => (mode.value === 'ADMIN' ? '管理员账号' : '手机号'))
const accountPlaceholder = computed(() =>
  mode.value === 'ADMIN' ? '请输入管理员账号' : '请输入注册时使用的手机号'
)

// ---------- 表单 ----------
const loginForm = reactive({ username: '', password: '', captcha: '', remember: true })
const regForm = reactive({ phone: '', sms: '', password: '', confirm: '' })
const resetForm = reactive({ phone: '', sms: '', password: '', confirm: '' })
const errors = reactive({})

const captchaRef = ref(null)
const smsRef = ref(null)

const smsState = reactive({ code: '', phone: '', seconds: 0 })
let smsTimer = null

const PHONE_RE = /^1[3-9]\d{9}$/

function clearErrors() {
  Object.keys(errors).forEach((key) => delete errors[key])
}

function triggerShake() {
  shake.value = true
  setTimeout(() => {
    shake.value = false
  }, 460)
}

function goHome() {
  router.push('/')
}

function switchMode(next) {
  if (mode.value === next) return
  mode.value = next
  clearErrors()
  loginForm.captcha = ''
  captchaRef.value?.refresh()
}

function goView(next) {
  view.value = next
  clearErrors()
  clearInterval(smsTimer)
  smsState.seconds = 0
  smsState.code = ''
  smsState.phone = ''
}

// ---------- 短信验证码 ----------
function startCountdown() {
  smsState.seconds = 60
  clearInterval(smsTimer)
  smsTimer = setInterval(() => {
    smsState.seconds -= 1
    if (smsState.seconds <= 0) clearInterval(smsTimer)
  }, 1000)
}

function sendSms(phone, mustExist) {
  clearErrors()
  if (smsState.seconds > 0) return
  if (!PHONE_RE.test(phone)) {
    errors.phone = '请输入正确的 11 位手机号'
    return
  }
  if (mustExist && !phoneExists(phone)) {
    errors.phone = '该手机号未注册，请先注册账号'
    return
  }
  const code = createSmsCode()
  smsState.code = code
  smsState.phone = phone
  smsRef.value?.show(code, phone)
  startCountdown()
}

function checkSms(input, phone) {
  if (!/^\d{6}$/.test(input)) return '请输入 6 位数字验证码'
  if (!smsState.code) return '请先获取短信验证码'
  if (smsState.phone !== phone) return '手机号已变更，请重新获取验证码'
  if (input !== smsState.code) return '验证码不正确'
  return ''
}

// ---------- 登录 ----------
function validateLogin() {
  clearErrors()
  let ok = true
  if (!loginForm.username.trim()) {
    errors.username = mode.value === 'ADMIN' ? '请输入管理员账号' : '请输入手机号'
    ok = false
  }
  if (!loginForm.password) {
    errors.password = '请输入密码'
    ok = false
  }
  if (!loginForm.captcha.trim()) {
    errors.captcha = '请输入图形验证码'
    ok = false
  } else if (!captchaRef.value?.validate(loginForm.captcha)) {
    errors.captcha = '图形验证码不正确'
    captchaRef.value?.refresh()
    loginForm.captcha = ''
    ok = false
  }
  return ok
}

async function submitLogin() {
  if (loading.value) return
  if (!validateLogin()) {
    triggerShake()
    return
  }

  loading.value = true
  try {
    const res = await login({
      username: loginForm.username.trim(),
      password: loginForm.password
    })
    const data = res.data
    if (data.role !== mode.value) {
      throw new Error(mode.value === 'ADMIN'
        ? '该账号不是管理员账号，请切换为学生登录'
        : '该账号不是学生账号，请切换为管理员登录')
    }
    userStore.setLogin(data, loginForm.remember)
    ElMessage.success(`欢迎回来，${data.realName || data.username}`)
    const redirect = route.query.redirect
    router.replace(typeof redirect === 'string' && redirect ? redirect : '/')
  } catch (error) {
    errors.form = error.response?.data?.message || error.message
    captchaRef.value?.refresh()
    loginForm.captcha = ''
    triggerShake()
  } finally {
    loading.value = false
  }
}

// ---------- 注册 ----------
function validateRegister() {
  clearErrors()
  let ok = true

  if (!PHONE_RE.test(regForm.phone)) {
    errors.phone = '请输入正确的 11 位手机号'
    ok = false
  }
  const smsError = checkSms(regForm.sms, regForm.phone)
  if (smsError) {
    errors.sms = smsError
    ok = false
  }
  if (regForm.password.length < 6 || regForm.password.length > 20) {
    errors.password = '密码长度需为 6-20 位'
    ok = false
  }
  if (regForm.confirm !== regForm.password) {
    errors.confirm = '两次输入的密码不一致'
    ok = false
  }
  return ok
}

async function submitRegister() {
  if (loading.value) return
  if (!validateRegister()) {
    triggerShake()
    return
  }

  loading.value = true
  try {
    const res = await mockRegister({
      name: `同学${regForm.phone.slice(-4)}`,
      phone: regForm.phone,
      password: regForm.password
    })
    userStore.setLogin(res)
    ElMessage.success('注册成功，已为你自动登录')
    router.replace('/')
  } catch (error) {
    errors.phone = error.message
    triggerShake()
  } finally {
    loading.value = false
  }
}

// ---------- 找回密码 ----------
function validateReset() {
  clearErrors()
  let ok = true

  if (!PHONE_RE.test(resetForm.phone)) {
    errors.phone = '请输入正确的 11 位手机号'
    ok = false
  }
  const smsError = checkSms(resetForm.sms, resetForm.phone)
  if (smsError) {
    errors.sms = smsError
    ok = false
  }
  if (resetForm.password.length < 6 || resetForm.password.length > 20) {
    errors.password = '密码长度需为 6-20 位'
    ok = false
  }
  if (resetForm.confirm !== resetForm.password) {
    errors.confirm = '两次输入的密码不一致'
    ok = false
  }
  return ok
}

async function submitReset() {
  if (loading.value) return
  if (!validateReset()) {
    triggerShake()
    return
  }

  loading.value = true
  try {
    await mockResetPassword({ phone: resetForm.phone, password: resetForm.password })
    ElMessage.success('密码已重置，请使用新密码登录')
    loginForm.username = resetForm.phone
    loginForm.password = ''
    loginForm.captcha = ''
    goView('login')
    captchaRef.value?.refresh()
  } catch (error) {
    errors.phone = error.message
    triggerShake()
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(() => {
  clearInterval(smsTimer)
  if (heroTimer) clearInterval(heroTimer)
  window.removeEventListener('pointermove', onPageMove)
})
</script>

<style scoped>
.login-page {
  position: relative;
  height: 100vh;
  padding: 20px;
  background: var(--sto-body-bg);
  overflow: hidden;
}

.login-shell {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  width: min(1280px, 100%);
  height: 100%;
  margin: 0 auto;
}

/* 鼠标聚光：跟随光标在整页背景上投一层淡紫光 */
.spotlight {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  background: radial-gradient(
    460px circle at var(--sx, -999px) var(--sy, -999px),
    rgba(109, 74, 255, 0.12),
    rgba(109, 74, 255, 0) 70%
  );
}

/* ---------------- 左侧 ---------------- */
.visual {
  position: relative;
  overflow: hidden;
}

.visual-scrim {
  display: none;
}

/* 左侧主插画：羽化边缘融入动态紫背景 */
.visual-hero {
  position: relative;
  z-index: 2;
  flex: 1 1 0;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 0;
  margin: 2px 0 4px;
}

.hero-slide {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transform: translateY(6px) scale(0.97);
  transition: opacity 0.9s ease, transform 0.9s cubic-bezier(0.22, 1, 0.36, 1);
  pointer-events: none;
}
.hero-slide.active {
  opacity: 1;
  transform: none;
  pointer-events: auto;
}

.hero-slide img {
  width: 100%;
  max-width: 430px;
  max-height: 100%;
  object-fit: contain;
  animation: hero-breathe 9s ease-in-out infinite alternate;
}

.hero-dots {
  position: absolute;
  bottom: 8px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 6px;
  z-index: 3;
}
.hero-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgba(109, 74, 255, 0.35);
  cursor: pointer;
  transition: background 0.3s, transform 0.3s, width 0.3s;
}
.hero-dot.on {
  background: #6D4AFF;
  transform: scale(1.25);
  width: 18px;
  border-radius: 3px;
}

@keyframes hero-breathe {
  0% { transform: translate3d(0, 0, 0) scale(1); }
  100% { transform: translate3d(0, -12px, 0) scale(1.02); }
}

.visual-content {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 24px 40px;
  color: var(--sto-text-dark);
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  align-self: flex-start;
  color: var(--sto-text-dark);
}

.brand-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 44px;
  animation: logo-pop 0.85s cubic-bezier(0.34, 1.56, 0.64, 1) 0.05s both;
}

@keyframes logo-pop {
  from {
    opacity: 0;
    transform: scale(0.5) rotate(-14deg);
  }
  to {
    opacity: 1;
    transform: scale(1) rotate(0deg);
  }
}

.brand-logo {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
  animation: brand-in 0.7s cubic-bezier(0.22, 1, 0.36, 1) 0.22s both;
}

@keyframes brand-in {
  from {
    opacity: 0;
    transform: translateX(-10px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.brand-name {
  font-family: var(--sto-font-display);
  font-size: 21px;
  font-weight: 800;
  letter-spacing: 0.06em;
}

.brand-sub {
  font-size: 11px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  opacity: 0.72;
}

.visual-copy {
  margin-top: auto;
  margin-bottom: 16px;
  max-width: 380px;
}

.visual-copy h1 {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 32px;
  font-weight: 800;
  letter-spacing: 0.02em;
  line-height: 1.2;
}

.hero-title span {
  display: inline-block;
  opacity: 0;
  transform: translateY(18px);
  animation: char-in 0.72s cubic-bezier(0.22, 1, 0.36, 1) forwards;
}

@keyframes char-in {
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.visual-sub {
  margin: 6px 0 16px;
  font-size: 13px;
  color: var(--sto-text-muted);
  letter-spacing: 0.04em;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.feature-list li {
  display: flex;
  align-items: center;
  gap: 10px;
}

.feature-dot {
  flex: none;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--sto-primary);
  box-shadow: 0 0 10px rgba(109, 74, 255, 0.7);
}

.feature-list strong {
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: var(--sto-text);
}

.ghost-link {
  align-self: flex-start;
  padding: 8px 16px;
  border: 1px solid rgba(109, 74, 255, 0.22);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.6);
  color: var(--sto-text);
  font-size: 13px;
  cursor: pointer;
  transition: background 0.25s ease, transform 0.25s ease;
}

.ghost-link:hover {
  background: #fff;
  transform: translateY(-2px);
}

/* ---------------- 右侧 ---------------- */
.panel {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px 28px;
}

.form-wrap {
  position: relative;
  width: 100%;
  max-width: 520px;
  padding: 32px 36px 26px;
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(18px);
  box-shadow: 0 28px 70px rgba(28, 12, 84, 0.16), 0 0 0 1px rgba(255, 255, 255, 0.6) inset;
  animation: card-in 0.65s cubic-bezier(0.22, 1, 0.36, 1) 0.1s both;
}

@keyframes card-in {
  from {
    opacity: 0;
    transform: translateY(22px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.form-wrap.shake {
  animation: card-shake 0.44s ease;
}

@keyframes card-shake {
  0%, 100% { transform: translateX(0); }
  18% { transform: translateX(-9px); }
  38% { transform: translateX(8px); }
  58% { transform: translateX(-5px); }
  78% { transform: translateX(3px); }
}

.view-head h2 {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 26px;
  font-weight: 800;
  color: var(--sto-text-dark);
}

.view-head p {
  margin: 6px 0 16px;
  font-size: 13px;
  color: var(--sto-text-muted);
}

/* 模式切换 */
.seg {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  padding: 4px;
  margin-bottom: 10px;
  border-radius: 999px;
  background: rgba(109, 74, 255, 0.08);
  box-shadow: 0 0 0 1px rgba(109, 74, 255, 0.1) inset;
}

.seg-thumb {
  position: absolute;
  top: 4px;
  left: 4px;
  width: calc(50% - 4px);
  height: calc(100% - 8px);
  border-radius: 999px;
  background: linear-gradient(135deg, #7e5dff, #6d4aff);
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.34);
  transition: transform 0.34s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.seg-btn {
  position: relative;
  z-index: 1;
  padding: 11px 0;
  border: none;
  background: transparent;
  color: var(--sto-text-muted);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: color 0.28s ease;
}

.seg-btn.active {
  color: #fff;
}

.mode-hint {
  margin: 0 0 14px;
  font-size: 12px;
  color: var(--sto-text-faint);
  text-align: center;
}

/* 字段 */
.field {
  margin-bottom: 13px;
}

.field label {
  display: block;
  margin-bottom: 7px;
  font-size: 13px;
  font-weight: 600;
  color: var(--sto-text-secondary);
}

.input-wrap {
  position: relative;
  display: flex;
  align-items: center;
  width: 100%;
  max-width: 100%;
  box-sizing: border-box;
  height: 46px;
  padding: 0 14px;
  overflow: hidden;
  border-radius: 13px;
  background: #f4f5fb;
  box-shadow: 0 0 0 1px rgba(43, 74, 122, 0.12) inset;
  transition: box-shadow 0.22s ease, background 0.22s ease;
}

.input-wrap:focus-within {
  background: #fff;
  box-shadow: 0 0 0 1.6px rgba(109, 74, 255, 0.6) inset, 0 0 0 4px rgba(109, 74, 255, 0.1);
}

.input-wrap.invalid {
  box-shadow: 0 0 0 1.6px rgba(226, 74, 96, 0.6) inset;
  animation: input-shake 0.3s ease;
}

@keyframes input-shake {
  0%, 100% { transform: translateX(0); }
  30% { transform: translateX(-4px); }
  70% { transform: translateX(4px); }
}

.input-wrap input {
  flex: 1 1 0;
  width: 100%;
  max-width: 100%;
  min-width: 0;
  height: 100%;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
}

.input-wrap input::placeholder {
  color: var(--sto-text-faint);
}

/* 浏览器自动填充会把输入框刷成淡蓝色，这里强制回正 */
.input-wrap input:-webkit-autofill,
.input-wrap input:-webkit-autofill:hover,
.input-wrap input:-webkit-autofill:focus,
.input-wrap input:-webkit-autofill:active {
  -webkit-text-fill-color: var(--sto-text-dark);
  -webkit-box-shadow: 0 0 0 1000px #f4f5fb inset;
  box-shadow: 0 0 0 1000px #f4f5fb inset;
  transition: background-color 9999s ease-in-out 0s;
  caret-color: var(--sto-primary);
}

.input-wrap:focus-within input:-webkit-autofill {
  -webkit-box-shadow: 0 0 0 1000px #ffffff inset;
  box-shadow: 0 0 0 1000px #ffffff inset;
}

.eye {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--sto-text-faint);
  cursor: pointer;
  flex: none;
}

.eye svg {
  width: 18px;
  height: 18px;
}

.eye:hover {
  color: var(--sto-primary);
}

.captcha-row {
  display: flex;
  gap: 10px;
  align-items: stretch;
}

.captcha-row .input-wrap {
  flex: 1 1 0;
  width: auto;
  min-width: 0;
}

.sms-btn {
  flex: none;
  min-width: 106px;
  padding: 0 14px;
  border: 1px solid rgba(109, 74, 255, 0.28);
  border-radius: 13px;
  background: rgba(109, 74, 255, 0.06);
  color: var(--sto-primary);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.22s ease, opacity 0.22s ease;
}

.sms-btn:hover:not(:disabled) {
  background: rgba(109, 74, 255, 0.14);
}

.sms-btn:disabled {
  cursor: not-allowed;
  opacity: 0.55;
  color: var(--sto-text-muted);
  border-color: rgba(43, 74, 122, 0.16);
  background: rgba(43, 74, 122, 0.05);
}

.err {
  margin: 6px 0 0;
  font-size: 12px;
  color: #e24a60;
}

.form-err {
  margin: 0 0 12px;
  padding: 9px 12px;
  border-radius: 10px;
  background: rgba(226, 74, 96, 0.1);
  color: #d33a50;
  font-size: 12.5px;
  text-align: center;
}

.row-between {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 2px 0 18px;
}

.remember {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  color: var(--sto-text-muted);
  cursor: pointer;
}

.remember input {
  width: 15px;
  height: 15px;
  accent-color: var(--sto-primary);
  cursor: pointer;
}

.link {
  padding: 0;
  border: none;
  background: none;
  color: var(--sto-primary);
  font-size: 12.5px;
  cursor: pointer;
}

.link:hover {
  text-decoration: underline;
}

.submit {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 48px;
  border: none;
  border-radius: 14px;
  background: linear-gradient(135deg, #7e5dff, #6d4aff);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.16em;
  cursor: pointer;
  box-shadow: 0 12px 26px rgba(109, 74, 255, 0.32);
  transition: transform 0.26s cubic-bezier(0.34, 1.56, 0.64, 1), box-shadow 0.26s ease, opacity 0.2s ease;
}

.submit:hover:not(:disabled) {
  transform: translateY(-2px) scale(1.012);
  box-shadow: 0 18px 34px rgba(109, 74, 255, 0.4);
}

.submit:active:not(:disabled) {
  transform: translateY(0) scale(0.985);
}

.submit:disabled {
  cursor: not-allowed;
  opacity: 0.75;
}

.spinner {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  border: 2.4px solid rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
  animation: spin 0.7s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.switch-line {
  margin: 18px 0 0;
  font-size: 12.5px;
  color: var(--sto-text-muted);
  text-align: center;
}

/* 视图切换 */
.view-enter-active,
.view-leave-active {
  transition: opacity 0.26s ease, transform 0.26s ease;
}
.view-enter-from {
  opacity: 0;
  transform: translateX(26px);
}
.view-leave-to {
  opacity: 0;
  transform: translateX(-26px);
}

/* ---------------- 响应式 ---------------- */
@media (max-width: 980px) {
  .login-page {
    height: auto;
    min-height: 100vh;
    padding: 0;
    overflow: visible;
  }
  .login-shell {
    grid-template-columns: 1fr;
    height: auto;
    min-height: 100vh;
  }
  .visual {
    min-height: 208px;
  }
  .visual-hero {
    display: none;
  }
  .visual-content {
    padding: 22px 24px;
  }
  .visual-copy {
    margin: 18px 0 0;
  }
  .visual-copy h1 {
    font-size: 26px;
  }
  .visual-sub {
    margin: 6px 0 0;
    font-size: 13px;
  }
  .feature-list,
  .ghost-link {
    display: none;
  }
  .panel {
    padding: 30px 24px 44px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .seg-thumb,
  .submit,
  .view-enter-active,
  .view-leave-active {
    transition: none;
  }
  .form-wrap.shake,
  .input-wrap.invalid,
  .spinner {
    animation: none;
  }
  .form-wrap,
  .brand-badge,
  .brand-text {
    animation: none;
  }
  .hero-title span {
    opacity: 1;
    transform: none;
    animation: none;
  }
  .spotlight {
    display: none;
  }
}
</style>
