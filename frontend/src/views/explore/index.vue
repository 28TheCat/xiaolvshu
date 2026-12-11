<script setup>
import ChannelContainer from './components/ChannelContainer.vue';
import { onMounted, onUnmounted } from 'vue'
import { useEventStore } from '@/stores/event'

const eventStore = useEventStore()
let eventListenerKey = null

function handleFloatingBtnReload() {
  eventStore.triggerFloatingBtnReload()
}

onMounted(() => {
  // 监听刷新按钮事件
  eventListenerKey = eventStore.addEventListener('floating-btn-reload-request', handleFloatingBtnReload)
})

onUnmounted(() => {
  if (eventListenerKey) {
    eventStore.removeEventListener(eventListenerKey)
  }
})
</script>

<template>
  <div class="explore-container">
    <h1 class="explore-title">发现</h1>
    <ChannelContainer />
    <main class="explore-main" aria-label="笔记推荐">
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.explore-container {
  padding-top: 72px;
  min-height: 100vh;
  background: var(--bg-color-primary);
  transition: background-color 0.2s ease;
}

.explore-title {
  position: absolute;
  width: 1px;
  height: 1px;
  margin: 0;
  overflow: hidden;
  clip-path: inset(50%);
}

.explore-main {
  padding: 6px 0 24px;
  width: 100%;
  box-sizing: border-box;
  overflow-x: hidden;
  background: var(--bg-color-primary);
  transition: background-color 0.2s ease;
}
</style>
