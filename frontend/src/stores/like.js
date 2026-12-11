import { defineStore } from 'pinia'
import { ref } from 'vue'
import { postApi } from '@/api/index.js'
import { EVENT_TYPES } from '@/utils/eventBus.js'
import { createPostActionState } from './createPostActionState.js'

export const useLikeStore = defineStore('like', () => {
  // 存储笔记的点赞状态 { postId: { liked: boolean, likeCount: number } }
  const postLikeStates = ref(new Map())
  const action = createPostActionState({
    states: postLikeStates,
    stateField: 'liked',
    countField: 'likeCount',
    activate: postId => postApi.likePost(postId),
    deactivate: postId => postApi.unlikePost(postId),
    activeEvent: EVENT_TYPES.USER_LIKED_POST,
    inactiveEvent: EVENT_TYPES.USER_UNLIKED_POST,
    errorLabel: '点赞'
  })

  const updatePostLikeState = (postId, liked, likeCount) => {
    action.update(postId, liked, likeCount)
  }

  // 初始化笔记点赞状态（从API获取的数据）
  const initPostLikeState = (postId, liked, likeCount) => {
    // 总是更新状态，确保与后端数据同步
    updatePostLikeState(postId, liked, likeCount)
  }

  const getPostLikeState = (postId) => {
    return action.get(postId)
  }

  const togglePostLike = (postId, currentLiked, currentLikeCount) => {
    return action.toggle(postId, currentLiked, currentLikeCount)
  }

  // 批量初始化笔记点赞状态
  const initPostsLikeStates = (posts) => {
    action.initializeMany(posts, 'liked', 'like_count')
  }

  return {
    postLikeStates,
    updatePostLikeState,
    getPostLikeState,
    togglePostLike,
    initPostLikeState,
    initPostsLikeStates
  }
})
