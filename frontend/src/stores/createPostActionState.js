import { eventBus } from '@/utils/eventBus.js'

/** Builds the shared state and optimistic toggle flow for post actions. */
export const createPostActionState = ({
  states,
  stateField,
  countField,
  activate,
  deactivate,
  activeEvent,
  inactiveEvent,
  errorLabel
}) => {
  const update = (postId, active, count) => {
    states.value.set(postId, { [stateField]: active, [countField]: count })
  }

  const get = (postId) => states.value.get(postId) || { [stateField]: false, [countField]: 0 }

  const toggle = async (postId, currentActive, currentCount) => {
    const willBeActive = !currentActive
    const newCount = willBeActive ? currentCount + 1 : currentCount - 1
    update(postId, willBeActive, newCount)

    try {
      await (willBeActive ? activate(postId) : deactivate(postId))
      return { success: true, [stateField]: willBeActive, [countField]: newCount }
    } catch (error) {
      console.error(`${errorLabel}操作失败:`, error)
      update(postId, currentActive, currentCount)
      return { success: false, error: error.message }
    } finally {
      eventBus.emit(willBeActive ? activeEvent : inactiveEvent, {
        postId,
        [stateField]: willBeActive,
        [countField]: newCount
      })
    }
  }

  const initializeMany = (posts, activeSourceField, countSourceField) => {
    posts.forEach(post => {
      update(post.id, post[activeSourceField] || false, post[countSourceField] || 0)
    })
  }

  return { update, get, toggle, initializeMany }
}
