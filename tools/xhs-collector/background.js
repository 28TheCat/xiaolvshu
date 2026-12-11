const activeJobs = new Map();

function notify(title, message) {
  chrome.notifications.create({
    type: 'basic',
    iconUrl: 'icon.png',
    title,
    message
  });
}

async function runCapture(tabId, jobId) {
  try {
    const [{ result }] = await chrome.scripting.executeScript({
      target: { tabId },
      files: ['content.js']
    });
    if (!result?.notes?.length) throw new Error('当前页面没有识别到笔记，请进入笔记详情页后重试。');

    const response = await fetch('http://127.0.0.1:8765/save', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ notes: result.notes }),
      signal: AbortSignal.timeout(180000)
    });
    const saved = await response.json();
    if (!response.ok || !saved.ok) throw new Error(saved.error || '保存失败');

    const imageCount = result.notes.reduce((count, note) => count + note.images.length, 0);
    const message = `已保存 ${result.notes.length} 篇笔记和 ${saved.images_saved} 张图片。` +
      (saved.images_failed ? ` ${saved.images_failed} 张图片下载失败。` : '');
    notify('小红书采集完成', message);
    chrome.runtime.sendMessage({ type: 'CAPTURE_FINISHED', jobId, ok: true, message }).catch(() => {});
    return { ok: true, notes: result.notes.length, images: imageCount, ...saved };
  } catch (error) {
    const message = error.message || '采集失败';
    notify('小红书采集失败', message);
    chrome.runtime.sendMessage({ type: 'CAPTURE_FINISHED', jobId, ok: false, message }).catch(() => {});
    return { ok: false, error: message };
  } finally {
    activeJobs.delete(jobId);
  }
}

chrome.runtime.onMessage.addListener((message, sender, respond) => {
  if (sender.url !== chrome.runtime.getURL('popup.html')) return;
  if (message.type === 'START_CAPTURE') {
    const jobId = crypto.randomUUID();
    activeJobs.set(jobId, true);
    runCapture(message.tabId, jobId);
    respond({ ok: true, jobId });
    return;
  }
  if (message.type === 'GET_CAPTURE_STATUS') {
    respond({ running: activeJobs.size > 0 });
  }
});
