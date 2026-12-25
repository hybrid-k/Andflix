function tellApp(message) {
  if (chrome.runtime?.id) chrome.runtime.sendMessage(message).catch(() => {});
}
