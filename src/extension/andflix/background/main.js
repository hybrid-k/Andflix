import { connect, listenToApp, listenToPages } from './app.js';
import { extensionsReady } from './extensions.js';
import { tellSession } from './session.js';
import { close, isStarting, keepOneTab, openNothing, play, prepare, useFeatures, watchPage } from './tabs.js';

async function begin() {
  extensionsReady();
  if (await isStarting()) openNothing();
}

listenToPages();
listenToApp({ features: useFeatures, nothing: close, waiting: prepare, video: play, session: tellSession });
watchPage();
keepOneTab();
chrome.runtime.onStartup.addListener(begin);
chrome.runtime.onInstalled.addListener(begin);
connect();
