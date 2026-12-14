<script setup>
import router from '@/router'
import { nextTick, watch, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useChannelStore } from '@/stores/channel'
import { useNavigationStore } from '@/stores/navigation'

// 获取当前路由
const route = useRoute()

// 使用频道 store 和导航 store
const channelStore = useChannelStore()
const navigationStore = useNavigationStore()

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

    // 立即返回顶部
    navigationStore.scrollToTop('instant')
    router.replace(`/explore${item.path}`)
}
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

@media (min-width: 961px) {
    .channel-container {
        justify-content: safe center;
    }
}

@media (max-width: 960px) {
    .channel-container {
        scrollbar-width: none;
    }
}
</style>
