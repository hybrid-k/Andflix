// Runs as part of the page. The app always fills the screen, so full screen would only bring up Chrome's "press Esc to exit" notice.
for (const name of ['requestFullscreen', 'webkitRequestFullscreen', 'webkitRequestFullScreen']) {
  if (name in Element.prototype) Element.prototype[name] = () => Promise.resolve();
}
