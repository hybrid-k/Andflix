const HOST = 'app.andflix.keyboard';
let port = null;

async function tellPages(message) {
  const tabs = await chrome.tabs.query({});
  for (const tab of tabs) chrome.tabs.sendMessage(tab.id, message).catch(() => {});
}

function connect() {
  port = chrome.runtime.connectNative(HOST);
  port.onMessage.addListener(tellPages);
  port.onDisconnect.addListener(() => {
    void chrome.runtime.lastError;
    port = null;
  });
}

export function send(message) {
  if (!port) connect();
  port.postMessage(message);
}

export function listenToPages() {
  chrome.runtime.onMessage.addListener(message => send(message));
}
