// Goes to another page of Netflix the way Netflix itself does, without loading everything again.
const PLAYER = '[data-uia="watch-video"], [data-uia="watch-video-loading-view"], video';
const PLAYER_MS = 5000;

// Netflix's moving pictures would keep the processor busy even behind the menus.
function draw(on) {
  document.documentElement.toggleAttribute('andflix-behind', !on);
}

async function showPlayer() {
  const start = Date.now();
  while (!document.querySelector(PLAYER)) {
    if (Date.now() - start > PLAYER_MS) return location.reload();
    await new Promise(requestAnimationFrame);
  }
  tellApp({ ready: true });
}

chrome.runtime.onMessage.addListener(({ go }, sender, answer) => {
  if (!go || window !== top) return;
  const isVideo = go.startsWith('/watch/');
  draw(isVideo);
  answer(true);
  history.pushState({}, '', go);
  dispatchEvent(new PopStateEvent('popstate', { state: {} }));
  if (isVideo) showPlayer();
});

if (isWaiting) draw(false);
