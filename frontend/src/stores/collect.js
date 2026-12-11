import { defineStore } from 'pinia'
import { ref } from 'vue'
import { postApi } from '@/api/index.js'
import { EVENT_TYPES } from '@/utils/eventBus.js'
import { createPostActionState } from './createPostActionState.js'

export const useCollectStore = defineStore('collect', () => {
  // 存储笔记的收藏状态 { postId: { collected: boolean, collectCount: number } }
  const postCollectStates = ref(new Map())
  const action = createPostActionState({
    states: postCollectStates,
    stateField: 'collected',
    countField: 'collectCount',
    activate: postId => postApi.collectPost(postId),
    deactivate: postId => postApi.uncollectPost(postId),
    activeEvent: EVENT_TYPES.USER_COLLECTED_POST,
    inactiveEvent: EVENT_TYPES.USER_UNCOLLECTED_POST,
    errorLabel: '收藏'
  })

  const updatePostCollectState = (postId, collected, collectCount) => {
    action.update(postId, collected, collectCount)
  }

  // 初始化笔记收藏状态（从API获取的数据）
  const initPostCollectState = (postId, collected, collectCount) => {
    // 总是更新状态，确保与后端数据同步
    updatePostCollectState(postId, collected, collectCount)
  }

  const getPostCollectState = (postId) => {
    return action.get(postId)
  }

  const togglePostCollect = (postId, currentCollected, currentCollectCount) => {
    return action.toggle(postId, currentCollected, currentCollectCount)
  }

  // 批量初始化笔记收藏状态
  const initPostsCollectStates = (posts) => {
    action.initializeMany(posts, 'collected', 'collect_count')
  }

  return {
    postCollectStates,
    updatePostCollectState,
    getPostCollectState,
    togglePostCollect,
    initPostCollectState,
    initPostsCollectStates
  }
})
