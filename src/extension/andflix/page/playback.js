// Nothing plays while the app is out of sight, not even a video that starts only then.
let visible = !isWaiting;
let paused = new Set();

function pause(video) {
  video.pause();
  paused.add(video);
}

function setVisible(now) {
  visible = now;
  if (!visible) [...document.querySelectorAll('video')].filter(video => !video.paused).forEach(pause);
  else {
    paused.forEach(video => video.play().catch(() => {}));
    paused = new Set();
  }
}

for (const type of ['play', 'timeupdate']) {
  addEventListener(type, event => {
    if (!visible && event.target instanceof HTMLVideoElement && !event.target.paused) pause(event.target);
  }, true);
}

chrome.runtime.onMessage.addListener(message => {
  if (typeof message.visible === 'boolean') setVisible(message.visible);
});
