import { send } from './app.js';

const FIRST_PAGE = /^(\/[a-z]{2}(-[a-z]{2})?)?(\/(browse|login|profiles|profilesgate)?)?\/?$/i;

// Back leaves the app on these pages.
export function watchFirstPage() {
  chrome.tabs.onUpdated.addListener((id, change) => {
    if (!change.url) return;
    const url = new URL(change.url);
    send({ first: FIRST_PAGE.test(url.pathname) && !url.searchParams.has('jbv') });
  });
}

// The app has no tab bar, so an old tab could keep playing out of reach.
export function keepOneTab() {
  chrome.tabs.onCreated.addListener(async created => {
    const tabs = await chrome.tabs.query({});
    chrome.tabs.remove(tabs.map(tab => tab.id).filter(id => id !== created.id));
  });
}
