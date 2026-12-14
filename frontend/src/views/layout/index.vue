<template>
  <div class="layout-container" :class="{ 'explore-layout': isExplore }">
    <Sidebar v-if="showSidebar" />
    <div class="main-content" :class="{ 'with-sidebar': showSidebar }">
      <div id="explore-search" :class="{ 'search-space': showExploreSearch }"></div>
      <LayoutHeader :explore-search="showExploreSearch" />
      <div class="content-wrapper">
        <router-view v-slot="{ Component, route }">
          <keep-alive>
            <component :is="Component" v-if="route.meta.keepAlive" />
          </keep-alive>
          <component :is="Component" v-if="!route.meta.keepAlive" />
        </router-view>
      </div>
      <LayoutFooter v-if="!showSidebar" />
    </div>
  </div>
</template>

<script setup>
import { useMediaQuery } from '@vueuse/core'
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import Sidebar from './components/Sidebar.vue'
import LayoutHeader from './components/LayoutHeader.vue'
import LayoutFooter from './components/LayoutFooter.vue'

const desktop = useMediaQuery('(min-width: 961px)')
const exploreDesktop = useMediaQuery('(min-width: 960px)')
const hasRoomForSearch = useMediaQuery('(min-height: 540px)')
const route = useRoute()
const isExplore = computed(() => route.matched.some(record => record.name === 'explore'))
const showSidebar = computed(() => isExplore.value ? exploreDesktop.value : desktop.value)
const showExploreSearch = computed(() =>
  showSidebar.value && hasRoomForSearch.value && isExplore.value
)
</script>

<style scoped>
.layout-container {
  --search-max-width: 920px;
  --community-width: 1792px;
  --community-sidebar-width: clamp(156px, 15vw, 210px);
  --community-gutter: clamp(20px, 2vw, 32px);
  --community-sidebar-offset: calc(max(0px, (100% - var(--community-width)) / 2) + var(--community-gutter));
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

.search-space {
  position: relative;
  top: 73px;
  z-index: 60;
  min-height: 136px;
  max-width: var(--search-max-width);
  margin-inline: auto;
  width: calc(100% - 2 * var(--community-gutter));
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
/* 发现页的侧栏和笔记共用等宽网格，侧栏占一列及其右侧间距。 */
.explore-layout {
  --community-width: 1728px;
  --community-gutter: 12px;
  --explore-columns: 2;
  --explore-row-gap: 12px;
  --community-sidebar-width: calc((min(100%, var(--community-width)) - var(--community-gutter)) / (var(--explore-columns) + 1));
}

@media (min-width: 696px) {
  .explore-layout {
    --community-gutter: 24px;
    --explore-columns: 3;
    --explore-row-gap: 16px;
  }
}

@media (min-width: 1192px) {
  .explore-layout { --explore-columns: 4; }
}

@media (min-width: 1424px) {
  .explore-layout {
    --community-gutter: 32px;
    --explore-columns: 5;
  }
}
</style>
