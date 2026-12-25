import { listenToPages } from './app.js';
import { openNetflix } from './start.js';
import { keepOneTab, watchFirstPage } from './tabs.js';

listenToPages();
watchFirstPage();
keepOneTab();
chrome.runtime.onStartup.addListener(openNetflix);
chrome.runtime.onInstalled.addListener(openNetflix);
