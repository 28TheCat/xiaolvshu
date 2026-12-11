<script setup>
import router from '@/router'
import { nextTick, onMounted, onUnmounted, watch, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useChannelStore } from '@/stores/channel'
import { useNavigationStore } from '@/stores/navigation'

// 获取当前路由
const route = useRoute()

// 使用频道 store 和导航 store
const channelStore = useChannelStore()
const navigationStore = useNavigationStore()

// 定义emit事件，用于触发父组件的刷新
const emit = defineEmits(['channel-reload'])

// 防抖相关状态
const isAnimating = ref(false) // 是否正在播放动画
const pendingChannelId = ref(null) // 等待切换的频道ID
const currentRequestChannelId = ref(null) // 当前正在请求的频道ID
const animationTimer = ref(null) // 动画计时器

const channelBar = ref(null)

watch([() => channelStore.activeChannelId, () => channelStore.channels], async () => {
    await nextTick()
    channelBar.value?.querySelector('[aria-pressed="true"]')?.scrollIntoView({
        block: 'nearest',
        inline: 'nearest',
        behavior: 'instant'
    })
}, { flush: 'post' })

// 监听路由变化，更新活跃频道
watch(() => route.path, (newPath) => {
    // 如果当前路由是 /explore，重定向到当前选中的频道
    if (newPath === '/explore') {
        const currentChannelPath = channelStore.getChannelPath(channelStore.activeChannelId)
        router.replace(`/explore${currentChannelPath}`)
        return
    }

    // 否则根据路由更新活跃频道
    const channelId = channelStore.getChannelIdByPath(newPath)
    channelStore.setActiveChannel(channelId)
}, { immediate: true })

function handleTabChange(item) {
    // 如果切换到相同频道，不执行任何操作
    if (channelStore.activeChannelId === item.id) return

    // 更新 store 中的活跃频道（UI立即响应）
    channelStore.setActiveChannel(item.id)

    // 立即返回顶部
    navigationStore.scrollToTop('instant')

    // 如果当前正在播放动画
    if (isAnimating.value) {
        // 进入防抖模式：只记录最后一次点击的频道，不发起新请求
        pendingChannelId.value = item.id
        return
    }

    // 立即开始新的切换流程
    startChannelSwitch(item)
}

function startChannelSwitch(item) {
    // 设置动画状态
    isAnimating.value = true
    currentRequestChannelId.value = item.id
    pendingChannelId.value = null

    // 触发父组件的刷新动画
    emit('channel-reload')

    // 使用replace代替push，避免在浏览器历史记录中添加新条目
    router.replace(`/explore${item.path}`).then(() => {

        // 设置动画计时器（1200ms）
        animationTimer.value = setTimeout(() => {
            // 动画结束
            isAnimating.value = false

            // 检查是否有等待中的频道切换
            if (pendingChannelId.value && pendingChannelId.value !== currentRequestChannelId.value) {
                // 有等待中的频道，开始第二次切换
                const targetChannel = channelStore.channels.find(channel => channel.id === pendingChannelId.value)
                if (targetChannel) {
                    startChannelSwitch(targetChannel)
                    return
                }
            }

            // 没有等待中的频道，重置状态
            currentRequestChannelId.value = null
            pendingChannelId.value = null
        }, 1200)
    })
}


// 组件挂载时检查当前路由
onMounted(() => {
    // 如果当前路由是 /explore，重定向到当前选中的频道
    if (route.path === '/explore') {
        const currentChannelPath = channelStore.getChannelPath(channelStore.activeChannelId)
        router.replace(`/explore${currentChannelPath}`)
        return
    }

    // 否则根据路由设置活跃频道
    const channelId = channelStore.getChannelIdByPath(route.path)
    channelStore.setActiveChannel(channelId)
    currentRequestChannelId.value = channelId
})

// 组件卸载时清理计时器
onUnmounted(() => {
    if (animationTimer.value) {
        clearTimeout(animationTimer.value)
    }
})
</script>

<template>
    <nav ref="channelBar" class="channel-container" aria-label="发现频道">
        <button v-for="item in channelStore.channels" :key="item.id" type="button"
            class="channel-button" :aria-pressed="channelStore.activeChannelId === item.id"
            @click="handleTabChange(item)">
            {{ item.label }}
        </button>
    </nav>
</template>

<style scoped>
.channel-container {
    position: sticky;
    top: 72px;
    z-index: 50;
    display: flex;
    align-items: center;
    gap: 2px;
    padding: 18px var(--community-gutter);
    overflow-x: auto;
    scroll-padding-inline: var(--community-gutter);
    scrollbar-width: thin;
    scrollbar-color: var(--bg-color-tertiary) transparent;
    background: var(--bg-color-primary);
}

.channel-button {
    flex: 0 0 auto;
    padding: 10px 16px;
    border: 0;
    border-radius: 999px;
    background: transparent;
    color: var(--text-color-secondary);
    font-size: 16px;
    line-height: 20px;
    cursor: pointer;
}

.channel-button:hover {
    background: var(--bg-color-secondary);
    color: var(--text-color-primary);
}

.channel-button[aria-pressed='true'] {
    color: var(--text-color-primary);
    background: var(--bg-color-secondary);
    font-weight: 700;
}

.channel-button:focus-visible {
    outline: 2px solid var(--primary-color);
    outline-offset: -2px;
}

@media (max-width: 960px) {
    .channel-container {
        scrollbar-width: none;
    }
}
</style>
