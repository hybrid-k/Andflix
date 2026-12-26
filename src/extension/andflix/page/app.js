const isWaiting = location.pathname === '/games'; // opened behind the menus, see background/tabs.js

function tellApp(message) {
  if (chrome.runtime?.id) chrome.runtime.sendMessage(message).catch(() => {});
}

// Chrome stops an extension that has nothing to do. This keeps it listening to the app.
if (window === top) setInterval(() => tellApp({ awake: true }), 2000);
