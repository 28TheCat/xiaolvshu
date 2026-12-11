const button = document.getElementById('download');
const message = document.getElementById('message');

button.addEventListener('click', async () => {
  button.disabled = true;
  message.textContent = '正在启动后台采集…';
  try {
    const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
    if (!tab?.id || !tab.url?.startsWith('https://www.xiaohongshu.com/')) {
      throw new Error('请先打开小红书列表或笔记页。');
    }
    const service = await fetch('http://127.0.0.1:8765/health').then(response => response.json()).catch(() => null);
    if (!service?.ok) throw new Error('本机保存程序没启动。请先双击插件目录里的“启动本机保存.cmd”。');
    const job = await chrome.runtime.sendMessage({ type: 'START_CAPTURE', tabId: tab.id });
    if (!job?.ok) throw new Error(job?.error || '后台任务启动失败');
    message.textContent = '已开始后台采集。完成后会发送桌面通知，你可以关闭此窗口。';
  } catch (error) {
    message.textContent = error.message || '无法启动采集，请重试。';
  } finally {
    button.disabled = false;
  }
});
