import { ref, computed } from 'vue'
import { defineStore } from 'pinia'
import { authApi, userApi } from '@/api/index.js'
import { useNotificationStore } from './notification'

export const useUserStore = defineStore('user', () => {
  // 状态
  const token = ref(localStorage.getItem('token') || '')
  const refreshToken = ref(localStorage.getItem('refreshToken') || '')
  const userInfo = ref(null)
  const isLoading = ref(false)
  // 邮箱验证码相关状态
  const isSendingEmailCode = ref(false)
  const emailCodeCountdown = ref(0)
  const emailCodeTimer = ref(null)

  // 计算属性
  const isLoggedIn = computed(() => {
    return !!token.value && (!!userInfo.value || !!localStorage.getItem('userInfo'))
  })

  // 登录
  const login = async (credentials) => {
    try {
      isLoading.value = true
      const response = await authApi.login(credentials)

      if (response.success && typeof response.data === 'string' && response.data) {
        const session = await authApi.isLogin(response.data)
        if (!session?.success || session.data !== true) {
          return { success: false, message: session?.message || '登录成功，但会话校验失败，请重试' }
        }
        const profile = await authApi.getCurrentUser(response.data)
        if (!profile?.success || !profile.data?.user_id) {
          return { success: false, message: profile?.message || '无法获取当前用户信息，请稍后重试' }
        }
        localStorage.setItem('userInfo', JSON.stringify(profile.data))
        localStorage.setItem('token', response.data)
        localStorage.removeItem('refreshToken')
        userInfo.value = profile.data
        token.value = response.data
        refreshToken.value = ''
        return { success: true }
      } else {
        return {
          success: false,
          message: response.message || '登录失败'
        }
      }
    } catch {
      return {
        success: false,
        message: '登录失败，请稍后重试'
      }
    } finally {
      isLoading.value = false
    }
  }

  // 注册
  const register = async (userData) => {
    try {
      isLoading.value = true
      const response = await authApi.register(userData)

      if (response.success) {
        return { success: true }
      } else {
        return { success: false, message: response.message || '注册失败', errorCode: response.errorCode }
      }
    } catch (error) {
      console.error('注册失败:', error)
      return {
        success: false,
        message: error.message || '网络错误，请稍后重试'
      }
    } finally {
      isLoading.value = false
    }
  }

  // 退出登录
  const logout = async () => {
    if (token.value) {
      const response = await authApi.logout()
      if (!response.success) return { success: false, message: response.message || '退出失败' }
    }
    token.value = ''
    refreshToken.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem('userInfo')
    try { useNotificationStore().resetUnreadCount() } catch (error) { console.error(error) }
    return { success: true }
  }

  // 初始化用户信息（从localStorage恢复）
  const initUserInfo = () => {
    const savedUserInfo = localStorage.getItem('userInfo')
    if (savedUserInfo && token.value) {
      try {
        userInfo.value = JSON.parse(savedUserInfo)
      } catch (error) {
        console.error('解析用户信息失败:', error)
        // 清除无效数据
        localStorage.removeItem('userInfo')
        localStorage.removeItem('token')
        localStorage.removeItem('refreshToken')
        token.value = ''
        refreshToken.value = ''
      }
    }
  }

  // 刷新token
  const refreshUserToken = async () => {
    try {
      if (!refreshToken.value) {
        throw new Error('无刷新令牌')
      }

      const response = await authApi.refreshToken({ refresh_token: refreshToken.value })
      if (response.success && response.data) {
        token.value = response.data.access_token
        refreshToken.value = response.data.refresh_token
        localStorage.setItem('token', response.data.access_token)
        localStorage.setItem('refreshToken', response.data.refresh_token)
        return true
      }
      throw new Error(response.message || '刷新令牌失败')
    } catch (error) {
      console.error('刷新token失败:', error)
      // token刷新失败，清除登录状态
      await logout()
      // 不再强制刷新页面，让组件自己处理未登录情况
      return false
    }
  }

  // 获取当前用户信息
  const getCurrentUser = async () => {
    const currentToken = token.value
    if (!currentToken) return null
    try {
      const response = await authApi.getCurrentUser(currentToken)
      if (token.value !== currentToken) return null

      if (response.success && response.data?.user_id) {
        localStorage.setItem('userInfo', JSON.stringify(response.data))
        userInfo.value = response.data
        return userInfo.value
      }
      if (response.errorCode === 'COMMON_401') {
        token.value = ''
        refreshToken.value = ''
        userInfo.value = null
        localStorage.removeItem('token')
        localStorage.removeItem('refreshToken')
        localStorage.removeItem('userInfo')
      }
      return null
    } catch (error) {
      console.error('获取当前用户信息失败:', error)
      return null
    }
  }

  // 获取用户统计信息
  const getUserStats = async (userId) => {
    try {
      const response = await userApi.getUserStats(userId)

      if (response.success) {
        return response.data
      } else {
        console.error('获取用户统计信息失败:', response.message)
        return null
      }
    } catch (error) {
      console.error('获取用户统计信息失败:', error)
      return null
    }
  }

  // 更新用户信息
  const updateUserInfo = (newUserInfo) => {
    if (userInfo.value) {
      // 合并新的用户信息
      userInfo.value = {
        ...userInfo.value,
        ...newUserInfo
      }

      // 更新localStorage中的用户信息
      localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    }
  }

  // 发送邮箱验证码
  const sendEmailCode = async (email) => {
    try {
      isSendingEmailCode.value = true
      const response = await authApi.sendEmailCode(email)

      if (response.success) {
        startEmailCodeCountdown()
        return { success: true, message: '验证码已发送，请查收邮箱' }
      } else {
        return { success: false, message: response.message || '发送验证码失败' }
      }
    } catch (error) {
      console.error('发送验证码失败:', error)
      return { success: false, message: '网络错误，请稍后重试' }
    } finally {
      isSendingEmailCode.value = false
    }
  }

  // 绑定邮箱
  const bindEmail = async (data) => {
    try {
      const response = await authApi.bindEmail(data)

      if (response.success) {
        // 更新本地用户信息
        if (userInfo.value) {
          userInfo.value.email = data.email
          localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        }
        return { success: true, message: '邮箱绑定成功' }
      } else {
        return { success: false, message: response.message || '绑定邮箱失败' }
      }
    } catch (error) {
      console.error('绑定邮箱失败:', error)
      return { success: false, message: '网络错误，请稍后重试' }
    }
  }

  // 解除邮箱绑定
  const unbindEmail = async () => {
    try {
      const response = await authApi.unbindEmail()

      if (response.success) {
        // 更新本地用户信息
        if (userInfo.value) {
          userInfo.value.email = ''
          localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        }
        return { success: true, message: '邮箱解绑成功' }
      } else {
        return { success: false, message: response.message || '解绑邮箱失败' }
      }
    } catch (error) {
      console.error('解绑邮箱失败:', error)
      return { success: false, message: '网络错误，请稍后重试' }
    }
  }

  // 开始邮箱验证码倒计时
  const startEmailCodeCountdown = () => {
    emailCodeCountdown.value = 60
    // 清除之前的定时器
    if (emailCodeTimer.value) {
      clearInterval(emailCodeTimer.value)
    }
    emailCodeTimer.value = setInterval(() => {
      emailCodeCountdown.value--
      if (emailCodeCountdown.value <= 0) {
        clearInterval(emailCodeTimer.value)
        emailCodeTimer.value = null
      }
    }, 1000)
  }

  // 清除邮箱验证码倒计时
  const clearEmailCodeCountdown = () => {
    if (emailCodeTimer.value) {
      clearInterval(emailCodeTimer.value)
      emailCodeTimer.value = null
    }
    emailCodeCountdown.value = 0
  }

  return {
    // 状态
    token,
    refreshToken,
    userInfo,
    isLoading,

    // 邮箱验证码相关状态
    isSendingEmailCode,
    emailCodeCountdown,

    // 计算属性
    isLoggedIn,

    // 方法
    login,
    register,
    logout,
    initUserInfo,
    getCurrentUser,
    refreshUserToken,
    getUserStats,
    updateUserInfo,

    // 邮箱验证码相关方法
    sendEmailCode,
    clearEmailCodeCountdown,
    bindEmail,
    unbindEmail
  }
})
