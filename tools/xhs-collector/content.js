(() => {
  const clean = value => (value || '').replace(/\s+/g, ' ').trim();
  const detailPage = /^\/(?:explore|discovery\/item)\/[^/]+\/?$/.test(location.pathname);
  const detailRoot = document.querySelector('#noteContainer') || document.querySelector('.note-detail') || document;
  const cards = detailPage ? [detailRoot] : [...document.querySelectorAll('.note-item')];

  function imageUrls(root) {
    const urls = new Set();
    const add = raw => {
      try {
        const url = new URL(raw, location.href);
        if (url.protocol === 'https:' && !url.username && !url.password) {
          url.hash = '';
          urls.add(url.href);
        }
      } catch { /* Skip placeholders and malformed image URLs. */ }
    };
    for (const image of root.querySelectorAll('img')) {
      if (image.complete && image.naturalWidth > 0) add(image.currentSrc || image.src);
    }
    for (const node of root.querySelectorAll('[style*="background"]')) {
      for (const match of getComputedStyle(node).backgroundImage.matchAll(/url\(["']?([^"')]+)["']?\)/g)) add(match[1]);
    }
    return [...urls];
  }

  function readNote(card) {
    const link = detailPage ? null : card.querySelector('a[href*="/explore/"], a[href*="/discovery/item/"]');
    const url = link?.href || location.href;
    const noteId = url.match(/\/(?:explore|discovery\/item)\/([^/?#]+)/)?.[1] || 'note';
    const title = clean((detailPage
      ? detailRoot.querySelector('#detail-title, .title, [class*="title"]')?.innerText || document.querySelector('h1')?.innerText
      : card.querySelector('.title, [class*="title"]')?.innerText) || link?.innerText);
    const textRoot = detailPage ? detailRoot : card;
    const bodyNode = detailPage && (textRoot.querySelector(
      '#detail-desc, .note-text, .desc, [class*="noteContent"], [class*="desc"]'
    ) || [...textRoot.querySelectorAll('div, span')].find(node => {
      const text = clean(node.innerText);
      return text.length > 20 && text.length < 10000 && !node.querySelector('img, button, [class*="comment"]');
    }));
    const body = clean(bodyNode?.innerText || '');
    const tags = [...new Set([
      ...[...(detailPage ? textRoot : card).querySelectorAll('a[href*="/search_result/"]')].map(node => clean(node.innerText)),
      ...(body.match(/#[^\s#＃]+/g) || [])
    ].filter(tag => tag.startsWith('#') || tag.length > 1))];
    const commentRoot = document.querySelector('#commentContainer, [class*="comment-list"], [class*="commentList"]') || textRoot;
    const comments = detailPage
      ? [...commentRoot.querySelectorAll('[class*="comment-item"], [class*="commentItem"], .parent-comment')]
          .map(node => ({
            author: clean(node.querySelector('[class*="author"], [class*="user-name"], [class*="userName"]')?.innerText),
            text: clean(node.querySelector('[class*="content"], [class*="text"]')?.innerText || node.innerText)
          })).filter(comment => comment.text)
      : [];
    return { note_id: noteId, url, title, content: body, tags, comments, images: imageUrls(textRoot) };
  }

  return { notes: cards.filter(card => detailPage || card.getClientRects().length).map(readNote) };
})();
