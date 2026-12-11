import request from './request.js'
export { backendApi } from './backend.js'

// 用户相关API
export const userApi = {
  // 获取用户信息
  getUserInfo(userId) {
    // Java 用户服务按小红书号提供公开主页资料，并使用 introduction 命名简介字段。
    return request.get(`/user/profile/${encodeURIComponent(userId)}`).then(response => {
      if (response?.success && response.data) {
        response.data = { ...response.data, bio: response.data.introduction || '' }
      }
      return response
    })
  },

  // 获取用户个性标签
  getUserPersonalityTags(userId) {
    return request.get(`/users/${userId}/personality-tags`)
  },

  // 更新用户信息
  updateUserInfo(userId, data) {
    // 用户服务从 Sa-Token 会话解析当前用户，不接受路径 userId。
    return request.patch('/user/profile', {
      nickname: data.nickname,
      avatar: data.avatar,
      background_img: data.background_img,
      introduction: data.introduction ?? data.bio
    }).then(response => {
      if (response?.success && response.data) {
        response.data = { ...response.data, bio: response.data.introduction || '' }
      }
      return response
    })
  },

  // 关注用户
  followUser(userId) {
    return request.post('/relation/follow', { followUserId: Number(userId) })
  },

  // 取消关注用户
  unfollowUser(userId) {
    return request.post('/relation/unfollow', { unfollowUserId: Number(userId) })
  },

  // 搜索用户
  searchUsers(keyword, params = {}) {
    return request.post('/search/users', { q: keyword, page: params.page || 1, size: params.size || params.limit || 20 })
  },

  // 获取互相关注列表
  getMutualFollows(userId, params = {}) {
    return request.get(`/users/${userId}/mutual-follows`, {
      params: { pageNo: Number(params.pageNo || params.page || 1) }
    })
  },

  // 获取关注列表
  getFollowing(userId, params = {}) {
    return request.post('/relation/following/list', {
      userId: Number(userId), pageNo: Number(params.pageNo || params.page || 1)
    })
  },

  // 获取粉丝列表
  getFollowers(userId, params = {}) {
    return request.post('/relation/fans/list', {
      userId: Number(userId), pageNo: Number(params.pageNo || params.page || 1)
    })
  },

  // 获取关注状态
  getFollowStatus(userId) {
    return request.get(`/users/${userId}/follow-status`)
  },

  // 获取用户统计信息
  getUserStats(userId) {
    return request.get(`/users/${userId}/stats`)
  },

  // 修改密码
  changePassword(userId, data) {
    return request.post('/user/password/update', {
      oldPassword: data.oldPassword,
      newPassword: data.newPassword
    })
  },

  // 删除账号
  deleteAccount(userId) {
    return request.delete(`/users/${userId}`)
  }
}

// 笔记相关API
export const postApi = {
  // 获取笔记列表
  getPosts(params = {}) {
    return request.get('/posts', { params })
  },

  // 获取当前登录用户的笔记（包含草稿和待审核内容）
  getMine(params = {}) {
    return request.post('/notes/mine', {
      cursor: params.cursor ? Number(params.cursor) : null,
      size: params.size || params.limit || 20
    })
  },

  // 获取笔记详情
  getPostDetail(postId) {
    return /^\d+$/.test(String(postId))
      ? request.post('/note/detail', { id: Number(postId) })
      : request.get(`/notes/${encodeURIComponent(postId)}`)
  },

  // 搜索笔记
  searchPosts(keyword, params = {}) {
    return request.post('/search/notes', { q: keyword, page: params.page || 1, size: params.size || params.limit || 20 })
  },

  // 创建笔记
  createPost(data) {
    return request.post('/notes/publish', data).then(response => {
      if (response?.success && response.data?.noteId) {
        response.data = { ...response.data, id: response.data.noteId }
      }
      return response
    })
  },

  // 更新笔记
  updatePost(postId, data) {
    return /^\d+$/.test(String(postId))
      ? request.post('/note/update', { ...data, id: Number(postId) })
      : request.patch(`/notes/${encodeURIComponent(postId)}`, { content: data.content })
  },

  // 删除笔记
  deletePost(postId) {
    return /^\d+$/.test(String(postId))
      ? request.post('/note/delete', { id: Number(postId) })
      : request.delete(`/notes/${encodeURIComponent(postId)}`)
  },

  // 点赞笔记
  likePost(postId) {
    return request.post('/note/like', { id: Number(postId) })
  },

  // 取消点赞笔记
  unlikePost(postId) {
    return request.post('/note/unlike', { id: Number(postId) })
  },

  // 收藏笔记
  collectPost(postId) {
    return request.post(`/posts/${postId}/collect`)
  },

  // 取消收藏笔记
  uncollectPost(postId) {
    return request.delete(`/posts/${postId}/collect`)
  },

  // 获取用户笔记
  getUserPosts(userId, params = {}) {
    return request.post('/notes/published', {
      userId: Number(userId),
      cursor: params.cursor ? Number(params.cursor) : null
    }).then(response => {
      if (!response?.success || !response.data) return response
      return {
        ...response,
        data: {
          posts: response.data.notes || [],
          nextCursor: response.data.nextCursor,
          pagination: { nextCursor: response.data.nextCursor }
        }
      }
    })
  },

  // 获取用户收藏
  getUserCollections(userId, params = {}) {
    return request.get(`/users/${userId}/collections`, { params })
  }
}

// 评论相关API
export const commentApi = {
  // 获取评论列表
  getComments(postId, params = {}) {
    // 确保postId是有效的
    if (!postId) {
      console.error('获取评论失败: 笔记ID无效')
      return Promise.reject(new Error('笔记ID无效'))
    }

    return request.post('/comment/list', {
      noteId: Number(postId),
      pageNo: Number(params.pageNo || params.page || 1)
    })
      .then(response => {
        if (!response?.success || !response.data) return response
        const comments = (response.data || []).map(item => ({
          id: item.commentId, user_id: item.userId, user_auto_id: item.userId,
          user_display_id: item.userId, user_avatar: item.avatar, nickname: item.nickname,
          content: item.content, image_url: item.imageUrl, created_at: item.createTime,
          like_count: item.likeTotal, reply_count: item.childCommentTotal, liked: item.liked === true,
          first_reply: item.firstReplyComment
        }))
        return { ...response, data: { comments, pagination: { total: response.totalCount, page: response.pageNo, pageSize: response.pageSize } } }
      })
      .catch(error => {
        console.error(`获取笔记[${postId}]评论失败:`, error.message)
        // 返回一个格式化的错误对象，与成功响应格式一致
        return {
          success: false,
          data: null,
          message: error.message || '获取评论失败'
        }
      })
  },

  // 获取子评论列表
  getReplies(commentId, params = {}) {
    // 确保commentId是有效的
    if (!commentId) {
      console.error('获取回复失败: 评论ID无效')
      return Promise.reject(new Error('评论ID无效'))
    }

    return request.post('/comment/child/list', {
      parentCommentId: Number(commentId),
      pageNo: Number(params.pageNo || params.page || 1)
    })
      .then(response => {
        if (!response?.success || !response.data) return response
        const comments = (response.data || []).map(item => ({
          id: item.commentId, user_id: item.userId, user_auto_id: item.userId,
          user_display_id: item.userId, user_avatar: item.avatar, nickname: item.nickname,
          content: item.content, image_url: item.imageUrl, created_at: item.createTime,
          like_count: item.likeTotal, parent_id: Number(commentId), reply_to_username: item.replyUserName
        }))
        return { ...response, data: { comments, pagination: { total: response.totalCount, page: response.pageNo, pageSize: response.pageSize } } }
      })
      .catch(error => {
        console.error(`获取评论[${commentId}]回复失败:`, error.message)
        // 返回一个格式化的错误对象，与成功响应格式一致
        return {
          success: false,
          data: null,
          message: error.message || '获取回复失败'
        }
      })
  },

  // 创建评论
  createComment(data) {
    return request.post('/comment/publish', {
      noteId: Number(data.noteId ?? data.postId),
      content: data.content,
      imageUrl: data.imageUrl || null,
      replyCommentId: data.replyCommentId ? Number(data.replyCommentId) : null
    })
  },

  // 删除评论
  deleteComment(commentId) {
    return request.post('/comment/delete', { commentId: Number(commentId) })
  },

  // 置顶/取消置顶评论
  pinComment(commentId, pinned) {
    return request.post('/comment/top', {
      commentId: Number(commentId),
      isTop: Boolean(pinned)
    })
  },

  // 点赞评论
  likeComment(commentId) {
    return request.post('/comment/like', { commentId: Number(commentId) })
  },

  // 取消点赞评论
  unlikeComment(commentId) {
    return request.post('/comment/unlike', { commentId: Number(commentId) })
  }
}

// 认证相关API
export const authApi = {
  // 用户登录
  login({ phone, password, code }) {
    if (code) {
      return request.post('/login', { phone, type: 1, code }, { skipSessionExpiry: true })
    }
    return request.post('/user/doLogin', { phone, password }, { skipSessionExpiry: true })
  },

  sendPhoneCode(phone) {
    return request.post('/verification/code/send', { phone })
  },

  // 用户注册
  register(data) {
    return request.post('/user/register', data)
  },

  // 退出登录
  logout() {
    return request.post('/user/logout')
  },

  // 刷新token
  refreshToken(data) {
    return request.post('/auth/refresh', data)
  },

  // 获取当前用户信息
  getCurrentUser(token) {
    return request.get('/user/profile', {
      headers: token ? { Authorization: `Bearer ${token}` } : undefined,
      skipSessionExpiry: true
    }).then(response => {
      if (response?.success && response.data) {
        response.data = { ...response.data, bio: response.data.introduction || '' }
      }
      return response
    })
  },

  isLogin(token) {
    return request.get('/user/isLogin', {
      headers: token ? { Authorization: `Bearer ${token}` } : undefined,
      skipSessionExpiry: true
    })
  },

  // 发送邮箱验证码
  sendEmailCode(data) {
    return request.post('/auth/send-email-code', data)
  },

  // 获取邮件功能配置
  getEmailConfig() {
    return request.get('/auth/email-config')
  },

  // 绑定邮箱
  bindEmail(data) {
    return request.post('/auth/bind-email', data)
  },

  // 解除邮箱绑定
  unbindEmail() {
    return request.delete('/auth/unbind-email')
  },

  // 发送找回密码验证码
  sendResetCode(data) {
    return request.post('/verification/code/send', { phone: data.phone })
  },

  // 验证找回密码验证码
  verifyResetCode(data) {
    return request.post('/auth/verify-reset-code', data)
  },

  // 重置密码
  resetPassword(data) {
    return request.post('/user/password/reset', data)
  }
}

// 导入新的图片上传API
import * as imageUploadApi from './upload.js'
import * as videoUploadApi from './video.js'

// 图片上传API（保持向后兼容）
export const uploadApi = {
  // 上传图片（后端接口）疑似废弃
  uploadImage(file) {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/upload/single', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  // 批量上传图片（后端接口）疑似废弃
  uploadImages(files) {
    const formData = new FormData()
    files.forEach(file => {
      formData.append('files', file)
    })
    return request.post('/upload/multiple', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  // 视频上传
  uploadVideo(file, onProgress) {
    return videoUploadApi.videoApi.uploadVideo(file, onProgress)
  },

  // 上传图片到图床（新接口）
  uploadToImageHost: imageUploadApi.uploadImage,

  // 批量上传图片到图床（新接口）
  uploadMultipleToImageHost: imageUploadApi.uploadImages,

  // 上传裁剪后的图片（新接口）
  uploadCroppedImage: imageUploadApi.uploadCroppedImage,

  // 验证图片文件（新接口）
  validateImageFile: imageUploadApi.validateImageFile,

  // 格式化文件大小（新接口）
  formatFileSize: imageUploadApi.formatFileSize,

  // 生成图片预览（新接口）
  createImagePreview: imageUploadApi.createImagePreview,

  // 视频上传相关方法
  validateVideoFile: videoUploadApi.videoApi.validateVideoFile,
  createVideoPreview: videoUploadApi.videoApi.createVideoPreview,
  revokeVideoPreview: videoUploadApi.videoApi.revokeVideoPreview
}

// 导出图片上传API（推荐使用）
export { imageUploadApi, videoUploadApi }

// 通知相关API
export const notificationApi = {
  // 获取评论通知
  getCommentNotifications(params = {}) {
    return request.get('/notifications/comments', { params })
  },

  // 获取点赞通知
  getLikeNotifications(params = {}) {
    return request.get('/notifications/likes', { params })
  },

  // 获取关注通知
  getFollowNotifications(params = {}) {
    return request.get('/notifications/follows', { params })
  },

  // 获取收藏通知
  getCollectionNotifications(params = {}) {
    return request.get('/notifications/collections', { params })
  },

  // 标记通知为已读
  markAsRead(notificationId) {
    return request.put(`/notifications/${notificationId}/read`)
  },

  // 标记所有通知为已读
  markAllAsRead() {
    return request.put('/notifications/read-all')
  },

  // 获取未读通知数量
  getUnreadCount() {
    return request.get('/notifications/unread-count')
  },

  // 获取按类型分组的未读通知数量
  getUnreadCountByType() {
    return request.get('/notifications/unread-count-by-type')
  },

  // 删除通知
  deleteNotification(notificationId) {
    return request.delete(`/notifications/${notificationId}`)
  }
}

// 举报相关API
export const reportApi = {
  // 发起举报
  submitReport(data) {
    return request.post('/reports', data)
  }
}

// 搜索相关API
export const searchApi = {
  // 统一搜索接口
  search(params = {}) {
    const { keyword, limit, ...rest } = params
    return request.post('/search', { ...rest, q: params.q || keyword, size: params.size || limit })
  },

  // 搜索笔记（支持关键词和标签）
  searchPosts(keyword = '', tag = '', params = {}) {
    return request.post('/search/notes', {
        q: keyword,
        tag,
        size: params.size || params.limit,
        ...params
    })
  },

  // 搜索用户
  searchUsers(keyword = '', params = {}) {
    return request.post('/search/users', {
        q: keyword,
        size: params.size || params.limit,
        ...params
    })
  },

  // 搜索联想
  getSuggest(keyword = '', limit = 5, config = {}) {
    return request.post('/search', { q: keyword, page: 1, size: limit }, config).then(response => {
      if (!response?.success || !response.data) return response
      const items = response.data.items || []
      return {
        ...response,
        data: {
          tags: [],
          users: [],
          posts: items.map(item => ({ ...item, id: item.id, title: item.title }))
        }
      }
    })
  }
}

// 管理员相关API
export const adminApi = {
  // 管理员登录
  login(data) {
    return request.post('/auth/admin/login', data)
  },

  // 获取当前管理员信息
  getCurrentAdmin() {
    return request.get('/auth/admin/me')
  },

  // 管理员退出登录
  logout() {
    return request.post('/auth/admin/logout')
  },

  // 管理员刷新令牌
  refreshToken(data) {
    return request.post('/auth/admin/refresh', data)
  },

  // ========== 用户管理 ==========
  // 获取用户列表
  getUsers(params = {}) {
    return request.get('/admin/users', { params })
  },

  // 创建用户
  createUser(data) {
    return request.post('/admin/users', data)
  },

  // 更新用户信息
  updateUser(userId, data) {
    return request.put(`/admin/users/${userId}`, data)
  },

  // 删除用户
  deleteUser(userId) {
    return request.delete(`/admin/users/${userId}`)
  },

  // 批量删除用户
  batchDeleteUsers(ids) {
    return request.delete('/admin/users', { data: { ids } })
  },

  // 获取单个用户详情
  getUserDetail(userId) {
    return request.get(`/admin/users/${userId}`)
  },

  // ========== 笔记管理 ==========
  // 获取笔记列表
  getPosts(params = {}) {
    return request.get('/admin/posts', { params })
  },

  // 创建笔记
  createPost(data) {
    return request.post('/admin/posts', data)
  },

  // 更新笔记
  updatePost(postId, data) {
    return request.put(`/admin/posts/${postId}`, data)
  },

  // 删除笔记
  deletePost(postId) {
    return request.delete(`/admin/posts/${postId}`)
  },

  // 批量删除笔记
  batchDeletePosts(ids) {
    return request.delete('/admin/posts', { data: { ids } })
  },

  // 获取单个笔记详情
  getPostDetail(postId) {
    return request.get(`/admin/posts/${postId}`)
  },

  // ========== 评论管理 ==========
  // 获取评论列表
  getComments(params = {}) {
    return request.get('/admin/comments', { params })
  },

  // 创建评论
  createComment(data) {
    return request.post('/admin/comments', data)
  },

  // 更新评论
  updateComment(commentId, data) {
    return request.put(`/admin/comments/${commentId}`, data)
  },

  // 删除评论
  deleteComment(commentId) {
    return request.delete(`/admin/comments/${commentId}`)
  },

  // 批量删除评论
  batchDeleteComments(ids) {
    return request.delete('/admin/comments', { data: { ids } })
  },

  // 获取单个评论详情
  getCommentDetail(commentId) {
    return request.get(`/admin/comments/${commentId}`)
  },

  // ========== 标签管理 ==========
  // 获取标签列表
  getTags(params = {}) {
    return request.get('/admin/tags', { params })
  },

  // 创建标签
  createTag(data) {
    return request.post('/admin/tags', data)
  },

  // 更新标签
  updateTag(tagId, data) {
    return request.put(`/admin/tags/${tagId}`, data)
  },

  // 删除标签
  deleteTag(tagId) {
    return request.delete(`/admin/tags/${tagId}`)
  },

  // 批量删除标签
  batchDeleteTags(ids) {
    return request.delete('/admin/tags', { data: { ids } })
  },

  // 获取单个标签详情
  getTagDetail(tagId) {
    return request.get(`/admin/tags/${tagId}`)
  },

  // ========== 点赞管理 ==========
  // 获取点赞列表
  getLikes(params = {}) {
    return request.get('/admin/likes', { params })
  },

  // 创建点赞
  createLike(data) {
    return request.post('/admin/likes', data)
  },

  // 更新点赞
  updateLike(likeId, data) {
    return request.put(`/admin/likes/${likeId}`, data)
  },

  // 删除点赞
  deleteLike(likeId) {
    return request.delete(`/admin/likes/${likeId}`)
  },

  // 批量删除点赞
  batchDeleteLikes(ids) {
    return request.delete('/admin/likes', { data: { ids } })
  },

  // 获取单个点赞详情
  getLikeDetail(likeId) {
    return request.get(`/admin/likes/${likeId}`)
  },

  // ========== 收藏管理 ==========
  // 获取收藏列表
  getCollections(params = {}) {
    return request.get('/admin/collections', { params })
  },

  // 创建收藏
  createCollection(data) {
    return request.post('/admin/collections', data)
  },

  // 更新收藏
  updateCollection(collectionId, data) {
    return request.put(`/admin/collections/${collectionId}`, data)
  },

  // 删除收藏
  deleteCollection(collectionId) {
    return request.delete(`/admin/collections/${collectionId}`)
  },

  // 批量删除收藏
  batchDeleteCollections(ids) {
    return request.delete('/admin/collections', { data: { ids } })
  },

  // 获取单个收藏详情
  getCollectionDetail(collectionId) {
    return request.get(`/admin/collections/${collectionId}`)
  },

  // ========== 关注管理 ==========
  // 获取关注列表
  getFollows(params = {}) {
    return request.get('/admin/follows', { params })
  },

  // 创建关注
  createFollow(data) {
    return request.post('/admin/follows', data)
  },

  // 更新关注
  updateFollow(followId, data) {
    return request.put(`/admin/follows/${followId}`, data)
  },

  // 删除关注
  deleteFollow(followId) {
    return request.delete(`/admin/follows/${followId}`)
  },

  // 批量删除关注
  batchDeleteFollows(ids) {
    return request.delete('/admin/follows', { data: { ids } })
  },

  // 获取单个关注详情
  getFollowDetail(followId) {
    return request.get(`/admin/follows/${followId}`)
  },

  // ========== 通知管理 ==========
  // 获取通知列表
  getNotifications(params = {}) {
    return request.get('/admin/notifications', { params })
  },

  // 创建通知
  createNotification(data) {
    return request.post('/admin/notifications', data)
  },

  // 更新通知
  updateNotification(notificationId, data) {
    return request.put(`/admin/notifications/${notificationId}`, data)
  },

  // 删除通知
  deleteNotification(notificationId) {
    return request.delete(`/admin/notifications/${notificationId}`)
  },

  // 批量删除通知
  batchDeleteNotifications(ids) {
    return request.delete('/admin/notifications', { data: { ids } })
  },

  // 获取单个通知详情
  getNotificationDetail(notificationId) {
    return request.get(`/admin/notifications/${notificationId}`)
  },

  // ========== 会话管理 ==========
  // 获取会话列表
  getSessions(params = {}) {
    return request.get('/admin/sessions', { params })
  },

  // 创建会话
  createSession(data) {
    return request.post('/admin/sessions', data)
  },

  // 更新会话
  updateSession(sessionId, data) {
    return request.put(`/admin/sessions/${sessionId}`, data)
  },

  // 删除会话
  deleteSession(sessionId) {
    return request.delete(`/admin/sessions/${sessionId}`)
  },

  // 批量删除会话
  batchDeleteSessions(ids) {
    return request.delete('/admin/sessions', { data: { ids } })
  },

  // 获取单个会话详情
  getSessionDetail(sessionId) {
    return request.get(`/admin/sessions/${sessionId}`)
  },

  // ========== 管理员会话管理 ==========
  // 获取管理员会话列表
  getAdminSessions(params = {}) {
    return request.get('/admin/admin-sessions', { params })
  },

  // 创建管理员会话
  createAdminSession(data) {
    return request.post('/admin/admin-sessions', data)
  },

  // 更新管理员会话
  updateAdminSession(sessionId, data) {
    return request.put(`/admin/admin-sessions/${sessionId}`, data)
  },

  // 删除管理员会话
  deleteAdminSession(sessionId) {
    return request.delete(`/admin/admin-sessions/${sessionId}`)
  },

  // 批量删除管理员会话
  batchDeleteAdminSessions(ids) {
    return request.delete('/admin/admin-sessions', { data: { ids } })
  },

  // 获取单个管理员会话详情
  getAdminSessionDetail(sessionId) {
    return request.get(`/admin/admin-sessions/${sessionId}`)
  },

  // ========== 管理员管理 ==========
  // 获取管理员列表（两个路由都支持）
  getAdmins(params = {}) {
    return request.get('/admin/admins', { params })
  },

  createAdmin(data) {
    return request.post('/admin/admins', data)
  },

  updateAdmin(adminId, data) {
    return request.put(`/admin/admins/${adminId}`, data)
  },

  deleteAdmin(adminId) {
    return request.delete(`/admin/admins/${adminId}`)
  },

  batchDeleteAdmins(ids) {
    return request.delete('/admin/admins', { data: { ids } })
  },

  getAdminDetail(adminId) {
    return request.get(`/admin/admins/${adminId}`)
  },

  getMonitorActivities() {
    return request.get('/admin/monitor/activities')
  },

  // 举报工单列表
  getReports(params = {}) {
    return request.get('/admin/reports', { params })
  },

  // 举报工单统计
  getReportStats() {
    return request.get('/admin/reports/stats')
  },

  // 处理举报工单
  processReport(reportId, data) {
    return request.put(`/admin/reports/${reportId}/process`, data)
  }
}
