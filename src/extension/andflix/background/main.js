import { listenToApp, listenToPages } from './app.js';
import { openNetflix } from './start.js';
import { goBack, goHome, keepOneTab, openExtensions, watchPage } from './tabs.js';

listenToPages();
listenToApp({ extensions: openExtensions, previous: goBack, netflix: goHome });
watchPage();
keepOneTab();
chrome.runtime.onStartup.addListener(openNetflix);
chrome.runtime.onInstalled.addListener(openNetflix);
