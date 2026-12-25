let paused = [];

function pauseVideos() {
  paused = [...document.querySelectorAll('video')].filter(video => !video.paused);
  paused.forEach(video => video.pause());
}

function resumeVideos() {
  paused.forEach(video => video.play().catch(() => {}));
  paused = [];
}

chrome.runtime.onMessage.addListener(message => {
  if (message.visible === false) pauseVideos();
  if (message.visible === true) resumeVideos();
});
