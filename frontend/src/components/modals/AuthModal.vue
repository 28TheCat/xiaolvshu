<template>
  <div class="auth-modal-overlay animating" v-click-outside.mousedown="closeModal" v-escape-key="closeModal">
    <div class="auth-modal scale-in" @click.stop>
      <button class="close-btn" aria-label="关闭" @click="closeModal"><SvgIcon name="close" /></button>
      <div class="auth-content">
        <div class="auth-header"><h2 class="auth-title">{{ loginMode ? '登录小红书' : '注册小红书' }}</h2><p class="auth-subtitle">{{ loginMode ? (loginType === 'password' ? '使用手机号和密码' : '使用手机号验证码') : '使用手机号注册' }}</p></div>
        <div v-if="loginMode" class="login-type-switch" role="tablist" aria-label="登录方式">
          <button type="button" role="tab" :aria-selected="loginType === 'password'" :class="{ active: loginType === 'password' }" @click="loginType = 'password'; message = ''">密码登录</button>
          <button type="button" role="tab" :aria-selected="loginType === 'code'" :class="{ active: loginType === 'code' }" @click="loginType = 'code'; message = ''">验证码登录</button>
        </div>
        <form class="auth-form" @submit.prevent="submit">
          <div class="form-group"><label class="form-label" for="auth-phone">手机号</label><input id="auth-phone" v-model.trim="phone" class="form-input" inputmode="numeric" maxlength="11" autocomplete="username" placeholder="请输入手机号" /></div>
          <div v-if="!loginMode || loginType === 'password'" class="form-group"><label class="form-label" for="auth-password">密码</label><input id="auth-password" v-model="password" class="form-input" type="password" :autocomplete="loginMode ? 'current-password' : 'new-password'" placeholder="请输入密码" /></div>
          <div v-if="!loginMode" class="form-group"><label class="form-label" for="auth-confirm">确认密码</label><input id="auth-confirm" v-model="confirm" class="form-input" type="password" autocomplete="new-password" placeholder="请再次输入密码" /></div>
          <div v-if="!loginMode || loginType === 'code'" class="form-group"><label class="form-label" for="auth-code">手机验证码</label><div class="form-input-with-button"><input id="auth-code" v-model.trim="code" class="form-input" inputmode="numeric" maxlength="6" autocomplete="one-time-code" placeholder="请输入验证码" /><button class="email-code-btn" type="button" :disabled="sending || countdown > 0" @click="sendCode">{{ countdown ? `${countdown}秒后重发` : (sending ? '发送中...' : '获取验证码') }}</button></div></div>
          <div v-if="message" class="unified-message" role="alert">{{ message }}</div>
          <button class="submit-btn" type="submit" :disabled="busy">{{ busy ? '处理中...' : (loginMode ? '登录' : '注册') }}</button>
        </form>
        <div class="auth-switch"><span class="switch-text">{{ loginMode ? '还没有账号？' : '已有账号？' }}</span><button class="switch-btn" type="button" :disabled="busy" @click="loginMode = !loginMode; message = ''">{{ loginMode ? '立即注册' : '立即登录' }}</button></div>
      </div>
    </div>
  </div>
</template>
<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { authApi } from '@/api/index.js'
import { useUserStore } from '@/stores/user.js'
import { useScrollLock } from '@/composables/useScrollLock'
const props = defineProps({ initialMode: { type: String, default: 'login' } })
const emit = defineEmits(['close', 'success', 'open-reset-password'])
const store = useUserStore()
const { lock, unlock } = useScrollLock()
const loginMode = ref(props.initialMode !== 'register')
const loginType = ref('password')
const phone = ref(''), password = ref(''), confirm = ref(''), code = ref(''), message = ref('')
const busy = ref(false), sending = ref(false), countdown = ref(0)
let timer
onMounted(lock)
onUnmounted(() => { unlock(); clearInterval(timer) })
function closeModal() { emit('close') }
async function sendCode() {
  message.value = ''
  if (!/^1[0-9]{10}$/.test(phone.value)) { message.value = '请输入有效的手机号'; return }
  sending.value = true
  try {
    const result = await authApi.sendPhoneCode(phone.value)
    if (!result.success) { message.value = result.message || '发送验证码失败'; return }
    if (result.data?.code) window.alert(`验证码：${result.data.code}`)
    message.value = '验证码已发送'
    countdown.value = 180
    timer = setInterval(() => { if (--countdown.value <= 0) clearInterval(timer) }, 1000)
  } finally { sending.value = false }
}
async function submit() {
  if (busy.value) return
  message.value = ''
  if (!/^1[0-9]{10}$/.test(phone.value)) { message.value = '请输入有效的手机号'; return }
  const passwordLogin = loginMode.value && loginType.value === 'password'
  const codeLogin = loginMode.value && loginType.value === 'code'
  if (passwordLogin && !password.value.trim()) { message.value = '请输入密码'; return }
  if (passwordLogin && new TextEncoder().encode(password.value).length > 72) { message.value = '密码不能超过 72 字节'; return }
  if (codeLogin && !/^[0-9]{6}$/.test(code.value)) { message.value = '请输入 6 位验证码'; return }
  if (!loginMode.value) {
    if (password.value.length < 8 || password.value.length > 72 || new TextEncoder().encode(password.value).length > 72) { message.value = '密码需为 8–72 个字符，且不超过 72 字节'; return }
    if (password.value !== confirm.value) { message.value = '两次输入的密码不一致'; return }
    if (!/^[0-9]{6}$/.test(code.value)) { message.value = '请输入 6 位验证码'; return }
  }
  busy.value = true
  try {
    const result = loginMode.value
      ? await store.login(passwordLogin ? { phone: phone.value, password: password.value } : { phone: phone.value, code: code.value })
      : await store.register({ phone: phone.value, password: password.value, code: code.value })
    if (!result.success) {
      if (result.errorCode === 'AUTH-20004' || result.errorCode === 'USER-20004') {
        message.value = '该手机号已注册，请切换到登录'
        loginMode.value = true
        loginType.value = 'password'
      } else {
        message.value = result.message || '操作失败'
      }
      return
    }
    if (!loginMode.value) { loginMode.value = true; code.value = ''; message.value = '注册成功，请登录'; return }
    emit('success'); closeModal()
  } catch { message.value = '网络错误，请稍后重试' } finally { busy.value = false }
}
</script>

<style scoped>
.auth-modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: var(--overlay-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
  opacity: 0;
  transition: opacity 0.2s ease;
  width: 100vw;
  height: 100%;
}

.auth-modal-overlay.animating {
  opacity: 1;
}

.auth-modal {
  background: var(--bg-color-primary);
  border-radius: 16px;
  width: 90%;
  max-width: 400px;
  max-height: 90vh;
  overflow-y: auto;
  position: relative;
  transform: scale(0.9);
  transition: transform 0.2s ease;
  box-shadow: 0 20px 40px var(--shadow-color);
}

.auth-modal.scale-in {
  transform: scale(1);
}

.close-btn {
  position: absolute;
  top: 16px;
  right: 16px;
  width: 30px;
  height: 30px;
  background: var(--bg-color-secondary);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1;
  border: none;
  cursor: pointer;
  padding: 5px;
  color: var(--text-color-primary);
  transition: all 0.2s ease;
}

.close-btn:hover {
  color: var(--text-color-secondary);
  transform: scale(1.1);
  transition: all 0.2s ease;
}

.auth-content {
  padding: 32px;
}

.auth-header {
  text-align: center;
  margin-bottom: 32px;
}

.auth-title {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-color-primary);
  margin: 0 0 8px 0;
}

.auth-subtitle {
  font-size: 14px;
  color: var(--text-color-secondary);
  margin: 0;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.login-type-switch {
  display: flex;
  gap: 8px;
  margin: -12px 0 20px;
  padding: 4px;
  border-radius: 10px;
  background: var(--bg-color-secondary);
}

.login-type-switch button {
  flex: 1;
  border: 0;
  border-radius: 7px;
  padding: 9px 12px;
  color: var(--text-color-secondary);
  background: transparent;
  cursor: pointer;
}

.login-type-switch button.active {
  color: var(--text-color-primary);
  background: var(--bg-color-primary);
  box-shadow: 0 1px 4px var(--shadow-color);
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-color-primary);
}

.form-input {
  padding: 12px 16px;
  border: 1px solid transparent;
  border-radius: 8px;
  font-size: 16px;
  background: var(--bg-color-secondary);
  color: var(--text-color-primary);
  caret-color: var(--primary-color);
  transition: border-color 0.2s ease;
}

.form-input:focus {
  outline: none;
  border-color: var(--primary-color);
}

.form-input.error {
  border-color: var(--primary-color);
}

.error-message {
  font-size: 12px;
  color: var(--primary-color);
  margin-top: -4px;
}

.submit-error {
  padding: 12px;
  background: rgba(var(--primary-color), 0.1);
  border: 1px solid var(--primary-color);
  border-radius: 8px;
  color: var(--primary-color);
  font-size: 14px;
  text-align: center;
}

.unified-message {
  display: flex;
  flex-direction: row;
  align-items: center;
  color: var(--primary-color);
  font-size: 14px;
  margin-bottom: 16px;
  text-align: center;
  justify-content: center;
  gap: 8px;
}

.submit-btn {
  padding: 14px 24px;
  background: var(--primary-color);
  color: white;
  border: none;
  border-radius: 999px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 48px;
}

.submit-btn:hover:not(:disabled) {
  background-color: var(--primary-color-dark);
}

.submit-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
}

.loading-spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top: 2px solid white;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% {
    transform: rotate(0deg);
  }

  100% {
    transform: rotate(360deg);
  }
}

.auth-switch {
  text-align: center;
  padding-top: 24px;
}

.switch-text {
  font-size: 14px;
  color: var(--text-color-secondary);
  margin-right: 8px;
}

.switch-btn {
  background: none;
  border: none;
  color: var(--primary-color);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  text-decoration: underline;
  transition: color 0.2s ease;
}

.switch-btn:hover {
  opacity: 0.8;
}

.forgot-password {
  text-align: center;
  margin-top: 8px;
}

.forgot-btn {
  background: none;
  border: none;
  color: var(--text-color-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: color 0.2s ease;
}

.forgot-btn:hover {
  color: var(--primary-color);
}

/* 邮箱验证码输入框和按钮样式 */
.form-input-with-button {
  display: flex;
  gap: 8px;
}

.form-input-with-button .form-input {
  flex: 1;
}

.email-code-btn {
  padding: 12px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  background: var(--primary-color);
  color: white;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.email-code-btn:hover:not(:disabled) {
  background-color: var(--primary-color-dark);
}

.email-code-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 响应式设计 */
@media (max-width: 480px) {
  .auth-content {
    padding: 24px;
  }

  .auth-title {
    font-size: 20px;
  }
}
</style>
