import { send } from './app.js';
import { NETFLIX } from './start.js';

const FIRST_PAGE = /^(\/[a-z]{2}(-[a-z]{2})?)?(\/(browse|login|profiles|profilesgate)?)?\/?$/i;
const HOST = /(^|\.)netflix\.com$/;

function kindOf({ protocol, hostname, pathname, searchParams }) {
  if (HOST.test(hostname)) return FIRST_PAGE.test(pathname) && !searchParams.has('jbv') ? 'first' : 'netflix';
  return /^(https?|chrome):$/.test(protocol) ? 'other' : 'first';
}

// Back leaves the app on Netflix's first pages, and the app shows its home button on other sites.
export function watchPage() {
  chrome.tabs.onUpdated.addListener((id, change) => {
    if (change.url) send({ page: kindOf(new URL(change.url)) });
  });
}

// The app has no tab bar, so an old tab could keep playing out of reach.
export function keepOneTab() {
  chrome.tabs.onCreated.addListener(async created => {
    const tabs = await chrome.tabs.query({});
    chrome.tabs.remove(tabs.map(tab => tab.id).filter(id => id !== created.id));
  });
}

async function open(url) {
  const [tab] = await chrome.tabs.query({ active: true });
  return chrome.tabs.update(tab.id, { url });
}

export const goHome = () => open(NETFLIX);

// "Extensions" in the long-press menu of the app icon. Chrome's own page cannot tell the app that it is ready.
export async function openExtensions() {
  await open('chrome://extensions');
  send({ ready: true });
}

export const goBack = () => chrome.tabs.goBack().catch(goHome);
