<script setup>
import { RouterView } from 'vue-router'
import { defineAsyncComponent, onMounted, ref } from 'vue'
import { useUserStore } from '@/stores/user'
import { useAuthStore } from '@/stores/auth'
import { useAboutStore } from '@/stores/about'
import { useChangePasswordStore } from '@/stores/changePassword'
import { useKeyboardShortcutsStore } from '@/stores/keyboardShortcuts'
import { useAccountSecurityStore } from '@/stores/accountSecurity'
import { useVerifiedStore } from '@/stores/verified'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import { useConfirm } from '@/views/admin/composables/useConfirm'

const AuthModal = defineAsyncComponent(() => import('@/components/modals/AuthModal.vue'))
const ResetPasswordModal = defineAsyncComponent(() => import('@/components/modals/ResetPasswordModal.vue'))
const AboutModal = defineAsyncComponent(() => import('@/components/modals/AboutModal.vue'))
const ChangePasswordModal = defineAsyncComponent(() => import('@/components/modals/ChangePasswordModal.vue'))
const KeyboardShortcutsModal = defineAsyncComponent(() => import('@/components/modals/KeyboardShortcutsModal.vue'))
const AccountSecurityModal = defineAsyncComponent(() => import('@/components/modals/AccountSecurityModal.vue'))
const VerifiedModal = defineAsyncComponent(() => import('@/components/modals/VerifiedModal.vue'))

const userStore = useUserStore()
const authStore = useAuthStore()
const aboutStore = useAboutStore()
const changePasswordStore = useChangePasswordStore()
const keyboardShortcutsStore = useKeyboardShortcutsStore()
const accountSecurityStore = useAccountSecurityStore()
const verifiedStore = useVerifiedStore()
const { confirmState, handleConfirm, handleCancel } = useConfirm()

// 找回密码模态框状态
const showResetPasswordModal = ref(false)

const openResetPassword = () => {
  authStore.closeAuthModal()
  showResetPasswordModal.value = true
}

const closeResetPassword = () => {
  showResetPasswordModal.value = false
}

const backToLoginFromReset = () => {
  showResetPasswordModal.value = false
  authStore.openLoginModal()
}

// 恢复保存的主题色
const restoreThemeColor = () => {
  const savedColor = localStorage.getItem('theme-color')
  if (savedColor) {
    const root = document.documentElement

    // 将hex颜色转换为RGB
    const hexToRgb = (hex) => {
      const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(hex)
      return result ? {
        r: parseInt(result[1], 16),
        g: parseInt(result[2], 16),
        b: parseInt(result[3], 16)
      } : null
    }

    // 调整颜色亮度
    const adjustBrightness = (hex, percent) => {
      const rgb = hexToRgb(hex)
      if (!rgb) return hex

      const adjust = (color) => {
        const adjusted = Math.round(color * (1 + percent / 100))
        return Math.max(0, Math.min(255, adjusted))
      }

      const r = adjust(rgb.r)
      const g = adjust(rgb.g)
      const b = adjust(rgb.b)

      return `#${((1 << 24) + (r << 16) + (g << 8) + b).toString(16).slice(1)}`
    }

    // 设置主色
    root.style.setProperty('--primary-color', savedColor)

    // 设置深一些的主色（降低亮度10%）
    const darkColor = adjustBrightness(savedColor, -10)
    root.style.setProperty('--primary-color-dark', darkColor)

    // 设置半透明深一些的主色
    const rgb = hexToRgb(darkColor)
    if (rgb) {
      const shadowColor = `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0.3)`
      root.style.setProperty('--primary-color-shadow', shadowColor)
    }
  }
  else{
  // 设置默认主题色
    const root = document.documentElement
    root.style.setProperty('--primary-color', '#ff2442')
    root.style.setProperty('--primary-color-dark', '#b31f35')
    root.style.setProperty('--primary-color-shadow', 'rgba(255, 36, 66, 0.3)')
  }
}

// 应用启动时初始化用户信息和主题色
onMounted(() => {
  userStore.initUserInfo()
  restoreThemeColor()
})
</script>

<template>
  <div class="app-container">
    <RouterView />
    <AuthModal v-if="authStore.showAuthModal" :initial-mode="authStore.initialMode" @close="authStore.closeAuthModal"
      @success="authStore.closeAuthModal" @open-reset-password="openResetPassword" />
    <ResetPasswordModal v-if="showResetPasswordModal" @close="closeResetPassword"
      @back-to-login="backToLoginFromReset" />
    <AboutModal v-if="aboutStore.showAboutModal" @close="aboutStore.closeAboutModal" />
    <ChangePasswordModal v-if="changePasswordStore.showChangePasswordModal" :userInfo="userStore.userInfo"
      @close="changePasswordStore.closeChangePasswordModal" />
    <KeyboardShortcutsModal v-if="keyboardShortcutsStore.showKeyboardShortcutsModal"
      @close="keyboardShortcutsStore.closeKeyboardShortcutsModal" />
    <AccountSecurityModal v-if="accountSecurityStore.showAccountSecurityModal"
      v-model:visible="accountSecurityStore.showAccountSecurityModal"
      @close="accountSecurityStore.closeAccountSecurityModal" />
    <VerifiedModal v-if="verifiedStore.showVerifiedModal" @close="verifiedStore.closeVerifiedModal" />
    <ConfirmDialog v-model:visible="confirmState.visible" :title="confirmState.title" :message="confirmState.message"
      :type="confirmState.type" :confirm-text="confirmState.confirmText" :cancel-text="confirmState.cancelText"
      :show-cancel="confirmState.showCancel" @confirm="handleConfirm" @cancel="handleCancel" />
  </div>
</template>

<style>
.app-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  width: 100vw;
  min-width: 100%;
  background-color: var(--bg-color-primary);
  box-sizing: border-box;
  position: relative;
  overflow-x: clip;
  transition: background 0.2s ease;
}

body {
  margin: 0;
  padding: 0;
}
</style>
