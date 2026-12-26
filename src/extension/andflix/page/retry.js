// Now and then Netflix's player gives up while starting, but keeps showing its spinner. Loading the page again helps.
(() => {
  const SPINNER = '[data-uia="watch-video-loading-view"]';
  const RETRIES = 'andflix-retries';
  const LOOK_MS = 500;
  const STUCK_MS = 30000; // a slow connection may need a while
  const MAX_RETRIES = 2;

  const gaveUp = () => window.netflix?.appContext?.state?.playerApp?.getState?.()?.videoPlayer?.videoSessionError;

  function watchStart() {
    let waited = 0;
    const timer = setInterval(() => {
      waited += LOOK_MS;
      if (document.querySelector('video')) {
        sessionStorage.removeItem(RETRIES);
        clearInterval(timer);
      } else if (document.querySelector(SPINNER) && (gaveUp() || waited >= STUCK_MS)) {
        clearInterval(timer);
        reload();
      }
    }, LOOK_MS);
  }

  function reload() {
    const retries = Number(sessionStorage.getItem(RETRIES));
    if (retries < MAX_RETRIES) {
      sessionStorage.setItem(RETRIES, retries + 1);
      location.reload();
    } else sessionStorage.removeItem(RETRIES);
  }

  const startIfVideo = () => { if (location.pathname.includes('/watch/')) watchStart(); };
  if (window !== top) return;
  startIfVideo();
  addEventListener('popstate', startIfVideo); // see go.js
})();
