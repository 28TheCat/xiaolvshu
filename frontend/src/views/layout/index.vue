<template>
  <div class="layout-container">
    <Sidebar v-if="showSidebar" />
    <div class="main-content" :class="{ 'with-sidebar': showSidebar }">
      <LayoutHeader />
      <div class="content-wrapper">
        <router-view />
      </div>
      <LayoutFooter v-if="!showSidebar" />
    </div>
  </div>
</template>

<script setup>
import { useMediaQuery } from '@vueuse/core'
import Sidebar from './components/Sidebar.vue'
import LayoutHeader from './components/LayoutHeader.vue'
import LayoutFooter from './components/LayoutFooter.vue'

const showSidebar = useMediaQuery('(min-width: 961px)')
</script>

<style scoped>
.layout-container {
  --community-width: 1500px;
  --community-navigation-width: 1728px;
  --community-sidebar-width: 210px;
  --community-sidebar-offset: max(0px, calc((100% - var(--community-width)) / 2));
  --community-gutter: 26px;
  width: min(100%, var(--community-width));
  min-height: 100vh;
  margin: 0 auto;
  box-sizing: border-box;
}

.main-content {
  min-width: 0;
  min-height: 100vh;
}

.main-content.with-sidebar {
  margin-inline-start: var(--community-sidebar-width);
}

.content-wrapper {
  display: flex;
  flex-direction: column;
  width: 100%;
  box-sizing: border-box;
}

@media (max-width: 960px) {
  .layout-container {
    --community-gutter: 22px;
  }

  .content-wrapper {
    padding-bottom: calc(48px + env(safe-area-inset-bottom));
  }
}

@media (max-width: 540px) {
  .layout-container {
    --community-gutter: clamp(14px, 5.35vw, 22px);
  }
}
</style>
