const HOST = 'app.andflix.keyboard';
let port = null;
let openers = {};

async function tellPages(message) {
  const tabs = await chrome.tabs.query({});
  for (const tab of tabs) chrome.tabs.sendMessage(tab.id, message).catch(() => {});
}

function receive(message) {
  if (message.open) openers[message.open]();
  else tellPages(message);
}

function connect() {
  port = chrome.runtime.connectNative(HOST);
  port.onMessage.addListener(receive);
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

export function listenToApp(functions) {
  openers = functions;
}
