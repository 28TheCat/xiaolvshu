<script setup>
import BaseSkeleton from './skeleton/BaseSkeleton.vue'
import SimpleSpinner from './spinner/SimpleSpinner.vue'
import LikeButton from './LikeButton.vue'
import SvgIcon from './SvgIcon.vue'
import { defineAsyncComponent, ref, computed, nextTick, watch, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useLikeStore } from '@/stores/like.js'
import { useCollectStore } from '@/stores/collect.js'
import { useAuthStore } from '@/stores/auth'
import { getPostList } from '@/api/posts.js'
import { retryFailedImage } from '@/directives/index.js'
import { getThumbnailUrl } from '@/utils/imageUtils.js'

const DetailCard = defineAsyncComponent(() => import('./DetailCard.vue'))

const props = defineProps({
    explore: Boolean,
    refreshKey: {
        type: Number,
        default: 0
    },
    category: {
        type: [String, Number],
        default: null
    },
    searchKeyword: {
        type: String,
        default: ''
    },
    searchTag: {
        type: String,
        default: ''
    },
    userId: {
        type: [Number, String],
        default: null
    },
    type: {
        type: [String, Number],
        default: null
    },
    preloadedPosts: {
        type: Array,
        default: () => []
    },
    // 数据由父组件提供时，用它声明还有没有下一页；null 表示组件自己管分页
    externalHasMore: {
        type: Boolean,
        default: null
    }
})

const router = useRouter()
const userStore = useUserStore()
const likeStore = useLikeStore()
const collectStore = useCollectStore()
const authStore = useAuthStore()

// 定义emit事件
const emit = defineEmits(['follow', 'unfollow', 'like', 'collect', 'load-more'])

const loading = ref(true)
const loadingFirstPage = ref(true)
const loadingMore = ref(false)
const hasMore = ref(true)
const currentPage = ref(1)
const pageSize = 20
// 推荐流种子：首页不带 seed 让后端重新洗牌（刷新就换一批），翻页带回来同一个 seed 保证不重复
const feedSeed = ref(null)
const feedCursor = ref(null)
// 请求序号：并发加载时只认最后一次，避免旧结果（尤其是空结果）覆盖新数据
let contentRequestId = 0
// 外部数据源模式下，还有没有下一页由父组件声明，内部 hasMore 不参与判断
const canLoadMore = computed(() =>
    props.externalHasMore !== null ? props.externalHasMore : hasMore.value)

// DetailCard 相关状态
const showDetailCard = ref(false)
const selectedItem = ref(null)
const clickPosition = ref({ x: 0, y: 0 })

// 瀑布流相关状态
const containerRef = ref(null)
const columnsRef = ref(null)
const loadMoreSentinelRef = ref(null)
const columnCount = ref(2) // 当前列数
const columnGap = ref(10) // 列间距
const rowGap = ref(20)
const coverMinHeights = [56, 94, 72, 100, 84]
let columnWidth = 0
let containerObserver
let loadMoreObserver
const columns = ref([]) // 每列的内容数组
let columnEnds = []

// 定义数据数组
const contentList = ref([])
const snapshotLimit = pageSize
function snapshotKey() {
    const savedUser = userStore.userInfo || (() => { try { return JSON.parse(localStorage.getItem('userInfo') || 'null') } catch { return null } })()
    return `feed:first-page:${JSON.stringify([savedUser?.user_id || 'guest', props.category, props.searchKeyword, props.searchTag, props.userId, props.type])}`
}
function saveFirstPageSnapshot(items) {
    if (!items?.length) return
    try { sessionStorage.setItem(snapshotKey(), JSON.stringify(items.slice(0, snapshotLimit))) } catch {}
}
// 新加载内容的动画状态
const newItemAnimStates = ref({})

// 按信息流实际可用宽度分列，侧栏和嵌入式页面都计入布局。
function updateColumnCount() {
    const container = containerRef.value
    if (!container?.clientWidth) return

    const style = getComputedStyle(container)
    const { paddingLeft, paddingRight } = style
    const width = container.clientWidth - parseFloat(paddingLeft) - parseFloat(paddingRight)
    const exploreColumns = Number(style.getPropertyValue('--explore-columns'))
    const gap = exploreColumns ? parseFloat(paddingLeft) : (width < 540 ? 10 : 16)
    const count = exploreColumns || Math.max(2, Math.min(7, Math.floor((width + gap) / (192 + gap))))
    rowGap.value = parseFloat(style.getPropertyValue('--explore-row-gap')) || gap + 10
    columnWidth = (width - (count - 1) * gap) / count
    columnCount.value = count
    columnGap.value = gap
}

function getCoverMinHeight(columnIndex, rowIndex) {
    // 各列轮换横图的最小高度，竖图继续随原始宽高比撑开。
    return coverMinHeights[(columnIndex + rowIndex * 2) % coverMinHeights.length]
}

// 估算item高度（用于初始布局）
const estimateItemHeight = (item, columnIndex, rowIndex) => {
    // 基础高度：图片区域 + 标题 + 底部信息
    const baseHeight = 200 // 图片最小高度
    const bottomHeight = 50 // 底部信息区域高度

    // 根据标题长度调整高度
    const titleLines = Math.ceil((item.title?.length || 0) / 20) // 估算标题行数
    const adjustedTitleHeight = Math.min(titleLines * 20, 40) // 最多2行

    // 根据图片比例调整高度（如果有的话）
    const coverHeightRatio = Math.max(
        getCoverMinHeight(columnIndex, rowIndex) / 100,
        1 / Math.max(0.66, item.aspectRatio || 1.25)
    )
    const imageHeight = columnWidth
        ? columnWidth * coverHeightRatio
        : baseHeight

    if (props.explore) {
        const lines = Math.min(2, Math.ceil((item.title?.length || 0) / Math.max(1, Math.floor((columnWidth - 24) / 14))))
        return imageHeight + 52 + lines * 19.6
    }
    return imageHeight + adjustedTitleHeight + bottomHeight
}

function distributeContent(newItems) {
    if (!newItems || columns.value.length !== columnCount.value) {
        columns.value = Array.from({ length: columnCount.value }, () => [])
        columnEnds = Array(columnCount.value).fill(0)
        newItems = contentList.value
    } else {
        // 追加前读取各列实际高度，计入封面比例、标题换行和当前宽度。
        columns.value.forEach((column, index) => {
            const element = columnsRef.value?.children[index]
            if (column.length > 0 && element?.childElementCount === column.length) {
                columnEnds[index] = element.offsetHeight + rowGap.value
            }
        })
    }

    for (const item of newItems) {
        const index = columnEnds.indexOf(Math.min(...columnEnds))
        const column = columns.value[index]
        columnEnds[index] += estimateItemHeight(item, index, column.length) + rowGap.value
        column.push(item)
    }
}

// 初始化内容
async function initContent({ keepContent = false } = {}) {
    const requestId = ++contentRequestId

    if (!keepContent && contentList.value.length === 0) {
        try {
            const snapshot = JSON.parse(sessionStorage.getItem(snapshotKey()) || 'null')
            if (Array.isArray(snapshot) && snapshot.length) {
                contentList.value = snapshot
                likeStore.initPostsLikeStates(snapshot)
                collectStore.initPostsCollectStates(snapshot)
                updateColumnCount()
                distributeContent()
                keepContent = true
            }
        } catch {}
    }

    loadingFirstPage.value = true
    loading.value = !keepContent || loading.value || contentList.value.length === 0
    loadingMore.value = false
    newItemAnimStates.value = {}
    try {
        let content = []
        let nextHasMore = false
        let nextSeed = null
        let nextCursor = null

        // 优先使用预加载的笔记数据（来自搜索页面的筛选结果）
        if (props.preloadedPosts && props.preloadedPosts.length > 0) {
            content = props.preloadedPosts
        } else if (props.externalHasMore !== null) {
            // 数据由父组件提供：父组件还没给数据就保持空，绝不自己去请求，
            // 否则 /posts 的空结果会覆盖掉父组件的搜索结果
            content = []
        } else {
            // 使用笔记API服务
            // 调用参数已准备完成
            const result = await getPostList({
                page: 1,
                limit: pageSize,
                category: props.category,
                searchKeyword: props.searchKeyword,
                searchTag: props.searchTag,
                userId: props.userId,
                type: props.type
            })
            content = result.posts || []
            // 期间如果已经用更新的数据渲染过，丢弃这次结果，避免把新内容覆盖成空
            if (requestId !== contentRequestId) return
            // 记住本次的推荐种子，翻页要用（首页没带 seed，所以刷新等于换一批）
            nextSeed = result.seed || null
            nextCursor = result.nextCursor || null
            nextHasMore = result.hasMore !== false
            if (result.needLogin) {
                nextHasMore = false
                authStore.openLoginModal()
            }
        }

        currentPage.value = 1
        hasMore.value = nextHasMore
        feedSeed.value = nextSeed
        feedCursor.value = nextCursor
        contentList.value = content
        saveFirstPageSnapshot(content)

        // 初始化点赞状态到全局store
        likeStore.initPostsLikeStates(content)

        // 初始化收藏状态到全局store
        collectStore.initPostsCollectStates(content)

        // 更新列数并分配内容
        updateColumnCount()
        distributeContent()

    } catch (error) {
        if (requestId !== contentRequestId) return
        console.error('加载内容失败:', error)
        if (loading.value) {
            contentList.value = []
            hasMore.value = false
            distributeContent()
        }
    } finally {
        if (requestId === contentRequestId) {
            loading.value = false
            loadingFirstPage.value = false
        }
    }
}

/**
 * 追加一批笔记：只处理新增项，已渲染的部分保持不动，避免瀑布流整体重排
 */
function appendPosts(items) {
    if (!items || items.length === 0) return
    contentList.value = [...contentList.value, ...items]
    likeStore.initPostsLikeStates(items)
    collectStore.initPostsCollectStates(items)

    distributeContent(items)
}

// 加载更多内容
async function loadMoreContent() {
    if (loadingFirstPage.value) return
    // 数据由父组件提供时，翻页也交给父组件，这里只负责发触底通知
    if (props.externalHasMore !== null) {
        if (props.externalHasMore && !loadingMore.value) emit('load-more')
        return
    }

    // 如果使用预加载数据，不支持加载更多
    if (props.preloadedPosts && props.preloadedPosts.length > 0) {
        return
    }

    if (loadingMore.value || !canLoadMore.value) {
        return
    }
    loadingMore.value = true
    const requestId = contentRequestId

    try {
        // 使用笔记API服务
        const result = await getPostList({
            page: currentPage.value + 1,
            limit: pageSize,
            category: props.category,
            searchKeyword: props.searchKeyword,
            searchTag: props.searchTag,
            userId: props.userId,
            type: props.type,
            seed: feedSeed.value || undefined,
            cursor: feedCursor.value || undefined
        })

        if (requestId !== contentRequestId) return
        currentPage.value++
        const newContent = result.posts || []
        if (result.seed) feedSeed.value = result.seed
        if (result.nextCursor !== undefined) feedCursor.value = result.nextCursor
        hasMore.value = result.hasMore !== false

        // 如果没有新内容，说明没有更多数据了
        if (newContent.length === 0) {
            hasMore.value = false
            return
        }

        // 添加到现有内容列表
        contentList.value.push(...newContent)

        // 初始化新内容的点赞状态到全局store
        likeStore.initPostsLikeStates(newContent)

        // 初始化新内容的收藏状态到全局store
        collectStore.initPostsCollectStates(newContent)

        // 为新内容添加淡入动画状态
        const newAnimStates = {}
        newContent.forEach(item => {
            newAnimStates[item.id] = {
                isNew: true,
                fadeIn: false
            }
        })
        Object.assign(newItemAnimStates.value, newAnimStates)

        // 将新内容智能分配到各列
        distributeContent(newContent)

        // 延迟触发淡入动画
        nextTick(() => {
            setTimeout(() => {
                if (requestId !== contentRequestId) return
                newContent.forEach(item => {
                    if (newItemAnimStates.value[item.id]) {
                        newItemAnimStates.value[item.id].fadeIn = true
                    }
                })
            }, 100) // 100ms延迟确保DOM已渲染
        })

        // 加载完成

    } catch (error) {
        if (requestId !== contentRequestId) return
        console.error('加载更多内容失败:', error)
    } finally {
        if (requestId === contentRequestId) loadingMore.value = false
    }
}

// 是否正在处理滚动事件
let isScrollHandling = ref(false)

// 滚动监听函数
function handleScroll() {
    const scrollTop = window.pageYOffset || document.documentElement.scrollTop
    const windowHeight = window.innerHeight
    const documentHeight = document.documentElement.scrollHeight

    // 如果没有更多内容，严格限制滚动范围
    if (!hasMore.value && contentList.value.length > 0) {
        // 计算最大允许的滚动位置，确保底部不会有多余空间
        const maxScrollTop = Math.max(0, documentHeight - windowHeight - 10)
        if (scrollTop > maxScrollTop) {
            // 立即滚动到最大允许位置
            window.scrollTo({
                top: maxScrollTop,
                behavior: 'auto'
            })
            return
        }
    }

}

function observeLoadMoreSentinel() {
    loadMoreObserver?.disconnect()
    const sentinel = loadMoreSentinelRef.value
    if (!sentinel || loadingFirstPage.value || !canLoadMore.value) return

    loadMoreObserver = new IntersectionObserver(entries => {
        if (!entries.some(entry => entry.isIntersecting) ||
            loadingMore.value || isScrollHandling.value || !canLoadMore.value) return

        isScrollHandling.value = true
        loadMoreContent().finally(() => {
            isScrollHandling.value = false
        })
    }, {
        root: null,
        rootMargin: '0px 0px 160px 0px',
        threshold: 0
    })
    loadMoreObserver.observe(sentinel)
}

watch([loadingFirstPage, canLoadMore], async () => {
    await nextTick()
    observeLoadMoreSentinel()
}, { flush: 'post' })

// 窗口大小变化监听
function handleResize() {
    const oldColumnCount = columnCount.value
    updateColumnCount()
    if (oldColumnCount !== columnCount.value) distributeContent()
}

// 刷新时重新生成内容
watch([
    () => props.category,
    () => props.searchKeyword,
    () => props.searchTag,
    () => props.userId,
    () => props.type,
    () => props.refreshKey
], (next, previous) => {
    const keepContent = next.slice(0, -1).every((value, index) => value === previous[index])
    initContent({ keepContent: keepContent || next[5] !== previous[5] })
})

// 监听预加载笔记数据变化
watch(() => props.preloadedPosts, async (newPosts, oldPosts) => {
    if (!newPosts || !oldPosts) {
        await initContent()
        return
    }

    // 如果新数据和旧数据都存在且长度相同且内容相同，则跳过更新
    if (newPosts.length === oldPosts.length) {
        const isSameData = newPosts.every((post, index) =>
            oldPosts[index] && post.id === oldPosts[index].id
        )
        if (isSameData) {
            return
        }
    }

    // 追加场景：新数据是旧数据的超集，只渲染多出来的部分
    const isAppend = newPosts.length > oldPosts.length &&
        oldPosts.every((post, index) => newPosts[index] && post.id === newPosts[index].id)
    if (isAppend) {
        appendPosts(newPosts.slice(oldPosts.length))
        return
    }

    await initContent()
}, { deep: true })

// 处理浏览器后退/前进按钮
const handlePopState = (event) => {
    if (event.state && event.state.showDetailCard && showDetailCard.value) {
        // 如果当前显示DetailCard且历史状态表明应该显示，不做处理
        return
    }

    if (showDetailCard.value) {
        // 如果当前显示DetailCard但历史状态不支持，关闭DetailCard
        showDetailCard.value = false
        selectedItem.value = null
    }
}

// 初始加载
onMounted(() => {
    updateColumnCount()
    containerObserver = new ResizeObserver(handleResize)
    containerObserver.observe(containerRef.value)
    observeLoadMoreSentinel()
    initContent()
    window.addEventListener('scroll', handleScroll, { passive: true })
    window.addEventListener('popstate', handlePopState)
})

// 组件卸载时移除监听
const cleanup = () => {
    contentRequestId++
    window.removeEventListener('scroll', handleScroll)
    containerObserver?.disconnect()
    loadMoreObserver?.disconnect()
    window.removeEventListener('popstate', handlePopState)

}

onUnmounted(cleanup)

// 卡片链接地址：与 onCardClick 里推入的 URL 一致
const postUrl = (item) => `/post?id=${item.id}`

function onCardClick(item, event) {
    if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey || event.button !== 0) return
    event.preventDefault()
    // 记录点击位置
    clickPosition.value = {
        x: event.clientX,
        y: event.clientY
    }
    // 设置选中的item并显示详情卡片（使用深拷贝避免影响原始数据）
    selectedItem.value = JSON.parse(JSON.stringify(item))
    showDetailCard.value = true

    // 修改页面标题
    const originalTitle = document.title
    document.title = item.title || '笔记详情'

    // 使用History API添加历史记录并更新URL
    const newUrl = `/post?id=${item.id}`
    window.history.pushState(
        {
            previousUrl: window.location.pathname + window.location.search,
            showDetailCard: true,
            postId: item.id,
            originalTitle: originalTitle
        },
        item.title || '笔记详情',
        newUrl
    )
}

// 关闭详情卡片
function closeDetailCard() {
    showDetailCard.value = false
    selectedItem.value = null

    // 恢复原始页面标题
    if (window.history.state && window.history.state.originalTitle) {
        document.title = window.history.state.originalTitle
    }

    // 恢复原URL状态
    if (window.history.state && window.history.state.previousUrl) {
        window.history.replaceState(window.history.state, '', window.history.state.previousUrl)
    } else {
        // 如果没有前一个URL，回到当前页面的原始状态
        window.history.back()
    }
}

// 用户点击处理函数
function onUserClick(userId, event) {
    event.stopPropagation() // 阻止事件冒泡，避免触发卡片点击
    if (userId) {
        // 使用小红书号作为用户页面路径参数
        const userUrl = `${window.location.origin}/user/${userId}`
        window.open(userUrl, '_blank')
    }
}

// DetailCard事件处理函数
function handleDetailCardFollow(userId) {
    emit('follow', userId)
}

function handleDetailCardUnfollow(userId) {
    emit('unfollow', userId)
}

// 处理DetailCard的点赞事件
const handleDetailCardLike = (data) => {
    emit('like', data)
}

// 处理DetailCard的收藏事件
const handleDetailCardCollect = (data) => {
    emit('collect', data)
}

async function onLikeClick(item, willBeLiked, e) {
    e.stopPropagation()

    // 检查用户是否已登录
    if (!userStore.isLoggedIn) {
        // 显示登录模态框
        authStore.openLoginModal()
        return
    }

    try {
        // 从点赞状态管理器获取当前状态
        const currentState = likeStore.getPostLikeState(item.id)

        // willBeLiked已经表示将要变成的状态，currentLiked应该是当前状态
        const currentLiked = currentState.liked

        // 使用点赞状态管理
        const result = await likeStore.togglePostLike(item.id, currentLiked, currentState.likeCount)

        if (!result.success) {
            console.error('点赞操作失败:', result.error)
        }
    } catch (error) {
        console.error('点赞操作失败:', error)
    }
}

// 淡入动画结束处理
function onFadeInEnd(item) {
    if (newItemAnimStates.value[item.id]) {
        // 动画结束后移除新内容标记，避免重复动画
        delete newItemAnimStates.value[item.id]
    }
}

// 处理头像加载失败：交由指令层做指数退避重试
function handleAvatarError(event) {
    if (event.target) {
        retryFailedImage(event.target)
    }
}

// 处理封面图加载失败：交由指令层做指数退避重试
function handleImageError(event, item) {
    const image = event.target
    if (item.coverThumbnail && image.dataset.src === item.coverThumbnail) {
        const original = getThumbnailUrl(item.image, 480)
        image.dataset.src = original
        image.src = original
        return
    }
    retryFailedImage(image)
}


</script>
<template>

    <div ref="containerRef" class="waterfall-container"
        :class="{ 'explore-feed': explore }"
        :aria-busy="loadingFirstPage"
        :style="{ '--feed-gap': columnGap + 'px', '--feed-row-gap': rowGap + 'px' }">
        <div v-if="loading" class="waterfall-columns" aria-hidden="true">
            <div v-for="column in columnCount" :key="column" class="waterfall-column skeleton-column">
                <BaseSkeleton v-for="row in 3" :key="row" type="image-card"
                    :image-height="Math.max(80, getCoverMinHeight(column - 1, row - 1)) + 'cqi'" />
            </div>
        </div>

        <div v-else-if="contentList.length === 0 && !loadingMore" class="empty-state">
            <div class="empty-text">
                <template v-if="props.type === 'posts'">
                    还没有发布任何内容
                </template>
                <template v-else-if="props.type === 'collections'">
                    还没有收藏任何内容
                </template>
                <template v-else-if="props.type === 'likes'">
                    还没有点赞任何内容
                </template>
                <template v-else-if="props.searchKeyword">
                    没有找到相关内容
                </template>
                <template v-else>
                    暂无内容
                </template>
            </div>
        </div>

        <div v-else ref="columnsRef" class="waterfall-columns">

            <div v-for="(column, columnIndex) in columns" :key="columnIndex" class="waterfall-column">

                <div v-for="(item, rowIndex) in column" :key="item.id" :data-item-id="item.id" class="waterfall-item" :class="{
                    'new-item': newItemAnimStates[item.id]?.isNew,
                    'fade-in': newItemAnimStates[item.id]?.fadeIn
                }" @animationend="onFadeInEnd(item)">

                    <div class="item-content">
                        <a class="content-img" :href="postUrl(item)" :aria-label="item.title || '查看笔记'"
                            @click="onCardClick(item, $event)">
                            <img v-img-lazy.native="item.coverThumbnail || getThumbnailUrl(item.image, 480)" alt="" decoding="async"
                                :loading="rowIndex === 0 ? 'eager' : 'lazy'"
                                :fetchpriority="rowIndex === 0 ? 'high' : 'auto'"
                                :style="{ minHeight: getCoverMinHeight(columnIndex, rowIndex) + 'cqi' }"
                                draggable="false" @error="handleImageError($event, item)">
                            <!-- 视频笔记标志 -->
                            <div v-if="item.type === 2" class="video-indicator">
                                <SvgIcon name="play" width="12" height="12" />
                            </div>
                        </a>
                        <a class="content-title" :href="postUrl(item)"
                            @click="onCardClick(item, $event)">{{ item.title }}</a>
                        <div class="contentlist">
                            <img v-img-lazy="getThumbnailUrl(item.avatar, 120)" alt="" class="lazy-avatar clickable-avatar"
                                @error="handleAvatarError"
                                @click="onUserClick(item.author_account, $event)">
                            <div class="contentlist-name clickable-name"
                                @click="onUserClick(item.author_account, $event)">
                                {{ item.author }}</div>
                            <div class="action-wrapper">
                                <div class="like-num-wrapper">
                                    <LikeButton :is-liked="likeStore.getPostLikeState(item.id).liked"
                                        :aria-pressed="likeStore.getPostLikeState(item.id).liked" aria-label="点赞"
                                        @click="(willBeLiked, event) => onLikeClick(item, willBeLiked, event)" />
                                    <span class="like-num">{{ likeStore.getPostLikeState(item.id).likeCount }}</span>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>


        <div v-if="!loading" ref="loadMoreSentinelRef" class="load-more-indicator"
            :class="{ 'no-more-content': !canLoadMore && contentList.length > 0 }">
            <div v-if="loadingMore" class="loading-more">
                <SimpleSpinner size="24" />
                <span class="loading-text">加载中...</span>
            </div>
            <div v-else-if="!canLoadMore && contentList.length > 0" class="no-more">
                <span class="no-more-text">没有更多内容了</span>
            </div>
        </div>
    </div>


    <Teleport to="body">
        <DetailCard v-if="showDetailCard" :item="selectedItem" :click-position="clickPosition" @close="closeDetailCard"
            @follow="handleDetailCardFollow" @unfollow="handleDetailCardUnfollow" @like="handleDetailCardLike"
            @collect="handleDetailCardCollect" />
    </Teleport>


</template>
<style scoped>
/* 瀑布流容器 */
.waterfall-container {
    width: 100%;
    position: relative;
    padding: 0 var(--community-gutter, 16px);
    box-sizing: border-box;
    /* 确保容器有正确的层级和渲染上下文 */
    isolation: isolate;
}

/* 瀑布流列容器 */
.waterfall-columns {
    display: flex;
    align-items: flex-start;
    width: 100%;
    gap: var(--feed-gap);
    /* 优化大屏多列布局的渲染性能 */
    contain: layout style;
    /* 禁用硬件加速可能导致的渲染问题 */
    transform: none;
    will-change: auto;
}

/* 瀑布流列 */
.waterfall-column {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: var(--feed-row-gap);
    /* 确保列有正确的最小宽度 */
    min-width: 0;
    /* 优化列的渲染 */
    contain: layout;
}

.skeleton-column {
    container-type: inline-size;
}

/* 瀑布流项目 */
.waterfall-item {
    width: 100%;
    border-radius: 10px;
    overflow: hidden;
    background-color: var(--bg-color-primary);
    position: relative;
    box-sizing: border-box;
    transition: border-color 0.2s ease, background-color 0.2s ease;
    /* 修复大屏多列可能的显示问题 */
    visibility: visible;
    opacity: 1;
    /* 确保内容不被意外隐藏 */
    contain: layout style paint;
    /* 避免transform导致的层级问题 */
    transform: translateZ(0);
    backface-visibility: hidden;
}

/* 优化动画性能 */
.waterfall-item.new-item {
    opacity: 0;
    transform: translateY(20px) translateZ(0);
    transition: opacity 0.6s ease-out, transform 0.6s ease-out;
    /* 确保动画不影响布局 */
    will-change: opacity, transform;
}

.waterfall-item.new-item.fade-in {
    opacity: 1;
    transform: translateY(0) translateZ(0);
}

/* 动画完成后移除will-change */
.waterfall-item:not(.new-item) {
    will-change: auto;
}

/* 空状态样式 */
.empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    text-align: center;
    min-height: 200px;
}

.empty-text {
    color: var(--text-color-secondary);
    font-size: 16px;
    line-height: 1.5;
}

.content-img {
    cursor: pointer;
    display: block;
    text-decoration: none;
    color: inherit;
    /* 优化图片容器的渲染 */
    position: relative;
    overflow: hidden;
    border-radius: 10px;
    background: var(--bg-color-secondary);
    container-type: inline-size;
    /* 确保图片容器有正确的层级 */
    z-index: 1;
}

/* 视频笔记标志样式 */
.video-indicator {
    position: absolute;
    top: 8px;
    right: 8px;
    width: 20px;
    height: 20px;
    background: rgba(0, 0, 0, 0.323);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    color: white;
    z-index: 2;
    backdrop-filter: blur(4px);
    transition: all 0.2s ease;
}


.content-img img {
    width: 100%;
    height: auto;
    object-fit: cover;
    aspect-ratio: auto 5 / 4;
    max-height: 152cqi;
    display: block;
    max-width: 100%;
    opacity: 1;
    visibility: visible;
    object-position: center;
    transition: filter 0.8s ease;
}

@media (hover: hover) {
    .content-img:hover img {
        filter: brightness(0.94);
    }
}

/* 重试占位图：封面图可点击重新加载 */
.img-retryable:not(.lazy-avatar) {
    cursor: pointer;
}

.img-retryable {
    filter: none !important;
}

/* 懒加载头像样式 */
.lazy-avatar {
    transition: opacity 0.3s ease;
    opacity: 1;
    visibility: visible;
}

.lazy-avatar.fade-in {
    opacity: 1 !important;
    visibility: visible !important;
}

.content-title {
    margin: 6px 10px 0;
    font-size: 14px;
    font-weight: 500;
    line-height: 1.4;
    overflow-wrap: anywhere;
    text-decoration: none;
    color: inherit;
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    overflow: hidden;
}

.contentlist {
    display: flex;
    align-items: center;
    padding: 12px 10px 2px;
    gap: 6px;
}

.explore-feed .content-img {
    border-radius: 16px;
}

.explore-feed .content-title {
    margin: 12px 12px 0;
}

.explore-feed .contentlist {
    box-sizing: content-box;
    height: 20px;
    padding: 8px 12px 12px;
}

.contentlist img {
    width: 20px;
    height: 20px;
    border-radius: 50%;
    flex-shrink: 0;
    object-fit: cover;
}

.clickable-avatar {
    cursor: pointer;
}

.contentlist-name {
    font-size: 12px;
    color: var(--text-color-secondary);
    white-space: nowrap;
    text-overflow: ellipsis;
    overflow: hidden;
    flex: 1;
}

.clickable-name {
    cursor: pointer;
    transition: color 0.2s ease;
}

.clickable-name:hover {
    color: var(--text-color-primary);
}

.action-wrapper {
    display: flex;
    align-items: center;
    margin-left: auto;
    flex-shrink: 0;
    font-variant-numeric: tabular-nums;
}

.like-num-wrapper {
    display: flex;
    align-items: center;
    gap: 4px;
}

.like-num {
    font-size: 12px;
    color: var(--text-color-secondary);
}

/* 加载更多指示器样式 */
.load-more-indicator {
    width: 100%;
    padding: 15px 0;
    display: flex;
    justify-content: center;
    align-items: center;
}

/* 没有更多内容时减少底部空间 */
.load-more-indicator.no-more-content {
    padding: 8px 0 5px 0;
    margin: 0;
    min-height: auto;
}

.loading-more {
    display: flex;
    flex-direction: row;
    align-items: center;
    gap: 10px;
}

.loading-text {
    color: var(--text-color-secondary);
    font-size: 14px;
}

.no-more {
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 10px 0;
}

.no-more-text {
    color: var(--text-color-tertiary);
    font-size: 12px;
    position: relative;
}

.no-more-text::before,
.no-more-text::after {
    content: '';
    position: absolute;
    top: 50%;
    width: 40px;
    height: 1px;
    background: var(--border-color-secondary);
}

.no-more-text::before {
    right: 100%;
    margin-right: 10px;
}

.no-more-text::after {
    left: 100%;
    margin-left: 10px;
}



@media (max-width: 540px) {
    .waterfall-container {
        padding-inline: var(--community-gutter, 12px);
    }
}
</style>
