<template>
    <nav class="footer" aria-label="主导航">
        <div class="footer-container">
            <div class="footer-list">
                <ul>
                    <li v-for="item in footerList" :key="item.icon"
                        :class="{ 'notification-item': item.icon === 'notification' }">

                        <template v-if="item.icon === 'home'">
                            <a href="/explore" @click="handleExploreClick" class="footer-link"
                                :class="{ active: route.path.startsWith('/explore') }"
                                :aria-current="route.path.startsWith('/explore') ? 'page' : undefined">
                                <SvgIcon :name="item.icon" class="icon"
                                    width="24" height="24" />
                                <span class="nav-label">{{ item.label }}</span>
                            </a>
                        </template>
                        <template v-else>
                            <RouterLink :to="item.path" class="footer-link"
                                :class="{ active: route.path === item.path }">
                                <img v-if="item.icon === 'user' && userStore.isLoggedIn" :src="userAvatar"
                                    class="footer-avatar" alt="" width="24" height="24"
                                    @error.once="event => event.target.src = defaultAvatar" />
                                <SvgIcon v-else :name="item.icon" width="24" height="24" />
                                <span class="nav-label">{{ item.label }}</span>
                            </RouterLink>
                        </template>
                        <div v-if="item.icon === 'notification' && unreadCount > 0" class="count">{{ unreadCount > 99 ?
                            '···' : unreadCount }}
                        </div>
                    </li>
                </ul>
            </div>
        </div>
    </nav>
</template>

<script setup>
import SvgIcon from '@/components/SvgIcon.vue'
import { ref, computed, onMounted, watch } from 'vue'
import { useRouteUtils } from '@/composables/useRouteUtils'
import { useUserStore } from '@/stores/user'
import { useNotificationStore } from '@/stores/notification'
import { getDefaultAvatar } from '@/utils/imageUtils'
import defaultAvatar from '@/assets/imgs/avatar.png'

const { route, handleExploreClick } = useRouteUtils()
const userStore = useUserStore()
const notificationStore = useNotificationStore()
const userAvatar = computed(() =>
    userStore.userInfo?.avatar || getDefaultAvatar(userStore.userInfo?.user_id)
)

// 从store获取未读通知数量
const unreadCount = computed(() => notificationStore.unreadCount)

// 底部导航配置
const footerList = ref([
    { label: '发现', icon: 'home', path: '/explore' },
    { label: '发布', icon: 'publish', path: '/publish' },
    { label: '通知', icon: 'notification', path: '/notification' },
    { label: '我', icon: 'user', path: '/user' },
])

// 监听登录状态变化
watch(() => userStore.isLoggedIn, (newValue) => {
    if (newValue) {
        notificationStore.fetchUnreadCount()
    } else {
        notificationStore.clearUnreadCount()
    }
}, { immediate: true })

// 监听路由变化，当从通知页面离开时刷新未读数量
watch(() => route.path, (newPath, oldPath) => {
    if (oldPath === '/notification' && newPath !== '/notification' && userStore.isLoggedIn) {
        // 延迟一下再获取，确保通知已被标记为已读
        setTimeout(() => {
            notificationStore.fetchUnreadCount()
        }, 500)
    }
})

onMounted(() => {
    if (userStore.isLoggedIn) {
        notificationStore.fetchUnreadCount()
    }
})
</script>

<style scoped>
.footer {
    position: fixed;
    bottom: 0;
    left: 0;
    right: 0;
    height: 48px;
    background-color: var(--bg-color-primary);
    z-index: 999;
    max-width: 1440px;
    margin: 0 auto;
    width: 100%;
    padding-bottom: constant(safe-area-inset-bottom);
    padding-bottom: env(safe-area-inset-bottom);
}

.footer-container {
    max-width: 1200px;
    margin: 0 auto;
    height: 100%;
    padding: 0 20px;
    box-sizing: border-box;
    width: 100%;
}

@media (max-width: 960px) {
    .footer-container {
        padding: 0 16px;
    }
}

@media (max-width: 768px) {
    .footer-container {
        padding: 0 12px;
    }
}

@media (max-width: 480px) {
    .footer-container {
        padding: 0 8px;
    }
}

.footer-list {
    width: 100%;
    height: 100%;
    position: relative;
}

.footer-list ul {
    display: flex;
    align-items: center;
    justify-content: space-around;
    height: 100%;
    width: 100%;
    padding: 0;
    margin: 0;
}

.footer-list ul li {
    flex: 1;
    list-style: none;
    height: 100%;
    padding: 0;
    position: relative;
    display: flex;
    justify-content: center;
    align-items: center;
}

.footer-link {
    display: flex;
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    color: var(--text-color-tertiary);
    text-decoration: none;
}

.footer-link.active {
    color: var(--text-color-primary);
}

.nav-label {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip-path: inset(50%);
}

.footer-avatar {
    border-radius: 50%;
    object-fit: cover;
}

.notification-item .count {
    position: absolute;
    width: 18px;
    height: 18px;
    border-radius: 50%;
    background-color: var(--danger-color);
    color: white;
    font-size: 11px;
    display: flex;
    align-items: center;
    justify-content: center;
    z-index: 1000;
    top: 3px;
    right: 25%;
}
</style>
