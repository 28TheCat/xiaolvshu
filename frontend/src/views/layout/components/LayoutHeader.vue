<script setup>
import { computed, ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { useMediaQuery, useWindowScroll } from '@vueuse/core'
import SvgIcon from '@/components/SvgIcon.vue'
import wordmark from '@/assets/imgs/xiaohongshu-wordmark.png'
import DropdownMenu from '@/components/menu/DropdownMenu.vue'
import CommonMenu from '@/components/menu/CommonMenu.vue'
import SearchBox from '@/components/SearchBox.vue'
import SearchDropdown from './SearchDropdown.vue'
import { useSearchHistoryStore } from '@/stores/searchHistory'
import router from '@/router'

const route = useRoute()
const props = defineProps({ exploreSearch: Boolean })
const { y } = useWindowScroll()
const largeSearch = computed(() => props.exploreSearch && y.value < 116)
const searchHistoryStore = useSearchHistoryStore()

const isCompact = useMediaQuery('(max-width: 695px)')
const showSidebar = useMediaQuery('(min-width: 961px)')
const isSearchPage = computed(() => route.path.startsWith('/search_result'))
const mobileSearchOpen = ref(false)
const showSearch = computed(() => !isCompact.value || mobileSearchOpen.value || isSearchPage.value)

const searchText = ref('')
const questionMode = ref(false)
const showSearchDropdown = ref(false)
const isSearchEditMode = ref(false)
const searchDropdownRef = ref(null)
const searchInput = ref(null)
const searchTrigger = ref(null)

watch(largeSearch, expanded => {
    if (!expanded) {
        showSearchDropdown.value = false
        isSearchEditMode.value = false
        questionMode.value = false
    }
})

watch([isSearchPage, () => route.query.keyword], ([searchPage, keyword]) => {
    searchText.value = searchPage && typeof keyword === 'string' ? keyword : ''
    if (searchPage) {
        mobileSearchOpen.value = false
    }
}, { immediate: true })

function handleSearchFocus() {
    showSearchDropdown.value = largeSearch.value
}

function handleSearchBlur(event) {
    if (event.relatedTarget && !event.currentTarget.contains(event.relatedTarget) && !isSearchEditMode.value) {
        showSearchDropdown.value = false
    }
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

function handleSearch(keyword = null) {
    const text = (typeof keyword === 'string' ? keyword : searchText.value).trim()
    if (!text) return

    // 问题模式去掉常见问句前后缀，保留可检索的主题。
    const searchKeyword = questionMode.value
        ? text.replace(/^(?:请问|想问一下|想知道)\s*/, '')
            .replace(/^(?:如何|怎么才能|怎么|怎样)\s*/, '')
            .replace(/(?:怎么办|怎么样|吗|呢)?[？?！!。]*$/, '').trim() || text
        : text

    router.push({
        name: 'search_result_tab',
        params: { tab: questionMode.value ? 'posts' : 'all' },
        query: { keyword: searchKeyword }
    })
    searchHistoryStore.addSearchRecord(searchKeyword)
    searchText.value = searchKeyword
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
        // 选中候选时由下拉菜单提交，避免输入框重复提交。
        if (showSearchDropdown.value && searchDropdownRef.value?.selectActive()) {
            event.preventDefault()
        }
        return
    }

    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
        if (showSearchDropdown.value && searchDropdownRef.value && searchDropdownRef.value.moveActive(event.key === 'ArrowDown' ? 1 : -1)) {
            event.preventDefault()
        }
        return
    }

    if (event.key === 'Escape') {
        event.preventDefault()
        searchInput.value?.blur()
        if (isCompact.value && mobileSearchOpen.value && !isSearchPage.value) {
            closeMobileSearch()
        } else {
            showSearchDropdown.value = false
        }
    }
}

// 点击外部关闭搜索下拉菜单
function handleClickOutside(event) {
    const searchContainer = event.composedPath().some(node => node.classList?.contains('search-bar-container'))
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

            <Teleport defer to="#explore-search" :disabled="!largeSearch">
            <div v-if="showSearch" class="search-bar-container" :class="{ 'in-feed': largeSearch }" role="search" @focusout="handleSearchBlur">
                <SearchBox ref="searchInput" v-model="searchText" v-model:question="questionMode"
                    class="header-search" :expanded="largeSearch"
                    @open="handleSearchFocus" @input-keydown="handleKeyDown" @search="handleSearch">
                    <SearchDropdown ref="searchDropdownRef" :visible="showSearchDropdown" :searchText="searchText"
                        @search="handleDropdownSearch" @edit-mode-change="handleEditModeChange"
                        @focus-search="handleFocusSearch" @close="showSearchDropdown = false" />
                </SearchBox>
            </div>
            </Teleport>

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
    height: 40px;
    min-width: 0;
    position: relative;
}

.header-actions {
    display: flex;
    align-items: center;
    justify-self: end;
    gap: 2px;
}

.search-bar-container .header-search {
    position: absolute;
    top: 0;
    left: 50%;
    transform: translateX(-50%);
    width: 100%;
    z-index: 2;
}

.search-bar-container.in-feed {
    height: auto;
}

.search-bar-container.in-feed .header-search {
    position: relative;
    left: auto;
    transform: none;
    width: 100%;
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
        box-sizing: border-box;
        grid-template-columns: minmax(0, 1fr) min(46.5vw, 478px) minmax(0, 1fr);
    }

}

@media (min-width: 1424px) {
    .header-container {
        grid-template-columns: 1fr min(calc(33.333vw - 43px), 533px) 1fr;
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
