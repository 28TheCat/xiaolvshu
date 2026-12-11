<script setup>
import { computed, ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { useMediaQuery } from '@vueuse/core'
import SvgIcon from '@/components/SvgIcon.vue'
import wordmark from '@/assets/imgs/xiaohongshu-wordmark.png'
import DropdownMenu from '@/components/menu/DropdownMenu.vue'
import CommonMenu from '@/components/menu/CommonMenu.vue'
import SearchDropdown from './SearchDropdown.vue'
import { useSearchHistoryStore } from '@/stores/searchHistory'
import router from '@/router'

const route = useRoute()
const searchHistoryStore = useSearchHistoryStore()

const isCompact = useMediaQuery('(max-width: 695px)')
const showSidebar = useMediaQuery('(min-width: 961px)')
const isSearchPage = computed(() => route.path.startsWith('/search_result'))
const mobileSearchOpen = ref(false)
const showSearch = computed(() => !isCompact.value || mobileSearchOpen.value || isSearchPage.value)

const searchText = ref('')
const showSearchDropdown = ref(false)
const isSearchEditMode = ref(false)
const searchDropdownRef = ref(null)
const searchInput = ref(null)
const searchTrigger = ref(null)

watch([isSearchPage, () => route.query.keyword], ([searchPage, keyword]) => {
    searchText.value = searchPage && typeof keyword === 'string' ? keyword : ''
    if (searchPage) {
        mobileSearchOpen.value = false
    }
}, { immediate: true })

function handleSearchFocus() {
    showSearchDropdown.value = true
}

function handleSearchBlur() {
    if (isSearchEditMode.value) {
        return
    }

    setTimeout(() => {
        if (!isSearchEditMode.value && document.activeElement !== searchInput.value) {
            showSearchDropdown.value = false
        }
    }, 200)
}

function openMobileSearch() {
    mobileSearchOpen.value = true
    nextTick(() => searchInput.value?.focus())
}

function closeMobileSearch() {
    mobileSearchOpen.value = false
    searchText.value = ''
    showSearchDropdown.value = false
    isSearchEditMode.value = false
    nextTick(() => searchTrigger.value?.focus())
}

function clearInput() {
    searchText.value = ''
    showSearchDropdown.value = true
    searchInput.value?.focus()
}

// 搜索功能
function handleSearch(keyword = null) {
    // 如果传入的是事件对象，忽略它
    const searchKeyword = (typeof keyword === 'string' ? keyword : searchText.value).trim()

    // 跳转到搜索结果页面的all tab（即使搜索词为空也跳转）
    router.push({
        name: 'search_result_tab',
        params: { tab: 'all' },
        query: searchKeyword ? { keyword: searchKeyword } : {}
    })

    // 如果有搜索关键词，添加到搜索历史
    if (searchKeyword) {
        searchHistoryStore.addSearchRecord(searchKeyword)
        // 更新搜索框内容
        searchText.value = searchKeyword
    }

    // 隐藏下拉菜单
    showSearchDropdown.value = false

    searchInput.value?.blur()
}

// 处理搜索下拉菜单的搜索事件
function handleDropdownSearch(keyword) {
    handleSearch(keyword)
}

// 处理搜索历史编辑模式变化
function handleEditModeChange(isEditMode) {
    isSearchEditMode.value = isEditMode
}

// 处理聚焦搜索框事件
function handleFocusSearch() {
    nextTick(() => searchInput.value?.focus())
}

// 处理搜索框键盘操作
function handleKeyDown(event) {
    if (event.key === 'Enter') {
        // 中文输入法选词的回车不触发搜索
        if (event.isComposing) return
        // 有高亮候选时回车选中候选，否则按当前输入搜索
        if (searchDropdownRef.value && searchDropdownRef.value.selectActive()) return
        handleSearch()
        return
    }

    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
        if (searchDropdownRef.value && searchDropdownRef.value.moveActive(event.key === 'ArrowDown' ? 1 : -1)) {
            event.preventDefault()
        }
        return
    }

    if (event.key === 'Escape') {
        if (isCompact.value && mobileSearchOpen.value && !isSearchPage.value) {
            closeMobileSearch()
        } else {
            showSearchDropdown.value = false
        }
    }
}

// 点击外部关闭搜索下拉菜单
function handleClickOutside(event) {
    // 如果正在编辑模式，不关闭
    if (isSearchEditMode.value) {
        return
    }

    // 检查点击的元素是否在搜索区域内
    const searchContainer = event.target.closest('.search-bar-container')
    if (!searchContainer && showSearchDropdown.value) {
        showSearchDropdown.value = false
    }
}

// 生命周期钩子
onMounted(() => {
    document.addEventListener('click', handleClickOutside)
})
onUnmounted(() => {
    document.removeEventListener('click', handleClickOutside)
})
</script>

<template>
    <header class="layout-header">
        <div class="header-container">
            <RouterLink v-if="!isCompact || !showSearch" to="/" class="brand" aria-label="小红书首页">
                <img :src="wordmark" alt="小红书" width="68" height="32" />
            </RouterLink>

            <div v-if="showSearch" class="search-bar-container" role="search">
                <div class="search-bar">
                    <input ref="searchInput" v-model="searchText" type="search"
                        aria-label="搜索笔记或用户" placeholder="搜索小红书"
                        @keydown="handleKeyDown" @focus="handleSearchFocus" @blur="handleSearchBlur" />
                    <button v-if="searchText" type="button" class="icon-btn" aria-label="清除搜索"
                        @click="clearInput">
                        <SvgIcon name="close" width="16" height="16" />
                    </button>
                    <button type="button" class="icon-btn" aria-label="搜索" @click="handleSearch">
                        <SvgIcon name="search" width="20" height="20" />
                    </button>
                </div>
                <SearchDropdown ref="searchDropdownRef" :visible="showSearchDropdown" :searchText="searchText"
                    @search="handleDropdownSearch" @edit-mode-change="handleEditModeChange"
                    @focus-search="handleFocusSearch" @close="showSearchDropdown = false" />
            </div>

            <button v-if="isCompact && mobileSearchOpen && !isSearchPage" type="button"
                class="cancel-btn" @click="closeMobileSearch">取消</button>

            <div v-if="!showSidebar && (!isCompact || !showSearch)" class="header-actions">
                <button v-if="isCompact" ref="searchTrigger" type="button" class="icon-btn"
                    aria-label="打开搜索" @click="openMobileSearch">
                    <SvgIcon name="search" width="22" height="22" />
                </button>
                <DropdownMenu direction="down" menuClass="header-dropdown">
                    <template #trigger>
                        <button type="button" class="icon-btn" aria-label="更多菜单">
                            <SvgIcon name="menu" width="24" height="24" />
                        </button>
                    </template>
                    <template #menu>
                        <CommonMenu />
                    </template>
                </DropdownMenu>
            </div>
        </div>
    </header>
</template>

<style scoped>
.layout-header {
    height: 72px;
    background: var(--bg-color-primary);
    position: fixed;
    inset: 0 0 auto;
    z-index: 1000;
    box-sizing: border-box;
}

.header-container {
    max-width: var(--community-width);
    margin: 0 auto;
    height: 100%;
    padding: 0 var(--community-gutter);
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(0, 465px) minmax(0, 1fr);
    align-items: center;
    gap: 18px;
}

.brand {
    display: inline-flex;
    align-items: center;
    width: fit-content;
}

.brand img {
    display: block;
    width: 68px;
    height: auto;
}

.search-bar-container {
    min-width: 0;
    position: relative;
}

.header-actions {
    display: flex;
    align-items: center;
    justify-self: end;
    gap: 2px;
}

.search-bar {
    display: flex;
    align-items: center;
    gap: 4px;
    height: 42px;
    padding: 0 10px 0 16px;
    background: var(--bg-color-secondary);
    border: 1px solid transparent;
    border-radius: 999px;
    box-sizing: border-box;
}

.search-bar:focus-within {
    border-color: var(--primary-color);
}

.search-bar input {
    flex: 1;
    width: 100%;
    min-width: 0;
    padding: 0;
    border: 0;
    outline: 0;
    background: transparent;
    font-size: 16px;
    color: var(--text-color-primary);
    caret-color: var(--primary-color);
}

.search-bar input::-webkit-search-cancel-button {
    display: none;
}

.search-bar input::placeholder {
    color: var(--text-color-tertiary);
}

.icon-btn {
    display: grid;
    place-items: center;
    flex-shrink: 0;
    width: 32px;
    height: 32px;
    padding: 0;
    border: 0;
    border-radius: 50%;
    background: transparent;
    color: var(--text-color-secondary);
    cursor: pointer;
}

.header-actions .icon-btn {
    width: 40px;
    height: 40px;
}

.cancel-btn {
    min-height: 40px;
    padding: 0 4px;
    border: 0;
    background: transparent;
    color: var(--text-color-primary);
    font-size: 15px;
    cursor: pointer;
}

.icon-btn:hover {
    color: var(--text-color-primary);
    background: var(--bg-color-hover, var(--border-color-secondary));
}

:deep(.header-dropdown) {
    right: 0;
    left: auto;
}

@media (min-width: 961px) {
    .header-container {
        max-width: var(--community-navigation-width);
        padding-inline: 24px;
        grid-template-columns: minmax(0, 1fr) clamp(420px, 34vw, 530px) minmax(0, 1fr);
    }

    .search-bar {
        height: 40px;
    }
}

@media (min-width: 1424px) {
    .header-container {
        padding-inline: 32px;
    }
}

@media (max-width: 695px) {
    .header-container {
        display: flex;
        justify-content: space-between;
        gap: 12px;
    }

    .search-bar-container {
        flex: 1;
    }
}
</style>
