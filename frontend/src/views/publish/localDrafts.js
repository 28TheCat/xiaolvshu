// 分开存储正文和文件，输入文字时无需重新写入大视频。
let connection
function openDatabase() {
  if (!connection) {
    connection = new Promise((resolve, reject) => {
      const request = indexedDB.open('xhs-publish', 1)
      request.onupgradeneeded = () => {
        request.result.createObjectStore('drafts')
        request.result.createObjectStore('media')
      }
      request.onsuccess = () => resolve(request.result)
      request.onerror = () => reject(request.error)
    }).catch(error => {
      connection = null
      throw error
    })
  }
  return connection
}

async function transaction(mode, operation) {
  const db = await openDatabase()
  return new Promise((resolve, reject) => {
    const tx = db.transaction(['drafts', 'media'], mode)
    tx.onabort = () => reject(tx.error)
    try {
      const result = operation(tx.objectStore('drafts'), tx.objectStore('media'))
      tx.oncomplete = () => resolve(result?.())
    } catch (error) {
      tx.abort()
      reject(error)
    }
  })
}

export function listDrafts(owner) {
  const range = IDBKeyRange.bound([owner], [owner, []])
  return transaction('readonly', drafts => {
    const request = drafts.getAll(range)
    return () => request.result.sort((a, b) => b.updated - a.updated)
  })
}

export function readDraft(key) {
  return transaction('readonly', (drafts, media) => {
    const data = drafts.get(key)
    const files = media.get(key)
    return () => data.result && { ...data.result, ...files.result }
  })
}

export function saveDraft(key, fields, files, slot = key[1]) {
  return transaction('readwrite', (drafts, media) => {
    const target = [key[0], slot]
    drafts.put({ ...fields, slot, updated: Date.now() }, target)
    if (files) media.put(files, target)
    if (slot !== key[1]) {
      drafts.delete(key)
      media.delete(key)
    }
  })
}

export function deleteDraft(key) {
  return transaction('readwrite', (drafts, media) => {
    drafts.delete(key)
    media.delete(key)
  })
}
