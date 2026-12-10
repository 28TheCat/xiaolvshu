import request from './request.js'

/** API exposed by the current backend services. */
export const backendApi = {
  notes: {
    create: data => request.post('/notes', data),
    publish: data => request.post('/notes/publish', data),
    get: id => request.get(`/notes/${encodeURIComponent(id)}`),
    update: (id, data) => request.patch(`/notes/${encodeURIComponent(id)}`, data),
    delete: id => request.delete(`/notes/${encodeURIComponent(id)}`),
    detail: id => request.post('/note/detail', { id: Number(id) }),
    updateLegacy: data => request.post('/note/update', data),
    pin: data => request.post('/note/top', data),
    deleteLegacy: id => request.post('/note/delete', { id: Number(id) }),
    like: id => request.post('/note/like', { id: Number(id) }),
    unlike: id => request.post('/note/unlike', { id: Number(id) })
  },
  users: {
    current: () => request.get('/user/profile'),
    me: () => request.get('/user/me'),
    profile: id => request.get(`/user/profile/${encodeURIComponent(id)}`),
    updateProfile: data => request.patch('/user/profile', data),
    findById: id => request.post('/user/findById', { id: Number(id) }),
    findByIds: ids => request.post('/user/findByIds', { ids: ids.map(Number) })
  },
  relations: {
    follow: id => request.post('/relation/follow', { followUserId: Number(id) }),
    unfollow: id => request.post('/relation/unfollow', { unfollowUserId: Number(id) }),
    following: (userId, pageNo = 1) => request.post('/relation/following/list', { userId: Number(userId), pageNo }),
    fans: (userId, pageNo = 1) => request.post('/relation/fans/list', { userId: Number(userId), pageNo })
  },
  comments: {
    publish: data => request.post('/comment/publish', data)
  },
  media: {
    uploadImage(file, onUploadProgress) {
      const form = new FormData()
      form.append('file', file)
      return request.post('/upload/single', form, {
        headers: { 'Content-Type': 'multipart/form-data' }, onUploadProgress
      })
    },
    uploadVideo(file, thumbnail, onUploadProgress) {
      const form = new FormData()
      form.append('file', file)
      if (thumbnail) form.append('thumbnail', thumbnail)
      return request.post('/upload/video', form, {
        headers: { 'Content-Type': 'multipart/form-data' }, timeout: 300000, onUploadProgress
      })
    },
    url: id => `/api/media/${encodeURIComponent(id)}`
  },
  search: (params = {}) => request.get('/search', { params }),
  searchDocuments: {
    upsert: (id, data) => request.put(`/search/documents/${encodeURIComponent(id)}`, data),
    delete: id => request.delete(`/search/documents/${encodeURIComponent(id)}`)
  },
  kv: {
    get: key => request.get(`/kv/${encodeURIComponent(key)}`),
    put: (key, value) => request.put(`/kv/${encodeURIComponent(key)}`, value),
    delete: key => request.delete(`/kv/${encodeURIComponent(key)}`),
    noteContent: {
      add: data => request.post('/kv/note/content/add', data),
      find: data => request.post('/kv/note/content/find', data),
      update: data => request.post('/kv/note/content/update', data),
      delete: data => request.post('/kv/note/content/delete', data)
    },
    commentContent: {
      batchAdd: data => request.post('/kv/comment/content/batchAdd', data)
    }
  },
  auth: {
    login: data => request.post('/user/doLogin', data, { skipSessionExpiry: true }),
    logout: () => request.post('/user/logout'),
    isLogin: () => request.get('/user/isLogin', { skipSessionExpiry: true }),
    register: data => request.post('/user/register', data),
    sendVerificationCode: phone => request.post('/verification/code/send', { phone }),
    setPassword: data => request.post('/user/password/set', data),
    changePassword: data => request.post('/user/password/update', data),
    resetPassword: data => request.post('/user/password/reset', data)
  }
}

export default backendApi
