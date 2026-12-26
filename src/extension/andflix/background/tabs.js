import { send } from './app.js';
import { extensionsReady, turnExtensions } from './extensions.js';
import { useSession } from './session.js';

const NETFLIX = 'https://www.netflix.com';
const NOTHING = chrome.runtime.getURL('page/nothing.html');
const WAITING = '/games'; // the lightest page that a title can start from
const HOST = /(^|\.)netflix\.com$/;
const MENUS = /^(\/[a-z]{2}(-[a-z]{2})?)?(\/(browse|title|search|latest)(\/.*)?)?\/?$/i;
const PROFILE = /pg(?:=|%3D)(\w+)/;

// Chrome may start the extension again at any time, while the page stays as it is.
// "shown" is whether the app shows the page, "profile" the one that Netflix was opened with, "titles" what may be played next.
const state = () => chrome.storage.session.get(['shown', 'profile', 'titles']);
const remember = changes => chrome.storage.session.set(changes);

function kindOf({ hostname, pathname }) {
  if (!HOST.test(hostname) || pathname === WAITING) return 'nothing';
  if (pathname.includes('/watch/')) return 'video';
  return MENUS.test(pathname) ? 'menus' : 'netflix';
}

const profileOf = session => session.match(PROFILE)?.[1];

// The app shows its own menus instead of Netflix's.
export function watchPage() {
  chrome.tabs.onUpdated.addListener(async (id, change) => {
    if (change.status === 'complete') loadTitles();
    if (!change.url) return;
    const { shown } = await state();
    const page = kindOf(new URL(change.url));
    if (shown !== false) send({ page });
    else if (page === 'netflix') openNothing(); // it wants a sign-in or something else that nobody would see
  });
}

// The app has no tab bar, so an old tab could keep playing out of reach.
export function keepOneTab() {
  chrome.tabs.onCreated.addListener(async created => {
    const tabs = await chrome.tabs.query({});
    chrome.tabs.remove(tabs.map(tab => tab.id).filter(id => id !== created.id));
  });
}

async function currentTab() {
  const [tab] = await chrome.tabs.query({ active: true });
  return tab;
}

async function open(url) {
  const tab = await currentTab();
  return chrome.tabs.update(tab.id, { url });
}

// Chrome opens with a file of its own, and Netflix may be asked for before this extension is ready.
export async function isStarting() {
  const tab = await currentTab();
  return !!tab && !/^(http|chrome)/.test(tab.pendingUrl || tab.url || '');
}

export async function openNothing() {
  await remember({ profile: null });
  return open(NOTHING);
}

// Loading Netflix takes longer than anything else, so an open page is kept and only told where to go.
async function goInside(path) {
  const { profile } = await state();
  const { id, url, status } = await currentTab();
  if (!profile || status !== 'complete' || !HOST.test(new URL(url).hostname)) return false;
  return chrome.tabs.sendMessage(id, { go: path }, { frameId: 0 }).catch(() => false);
}

// Runs in the page. Netflix's own menus let its player load the beginning of a title in the same way.
function prepareVideos(titles) {
  const player = window.netflix?.appContext?.state?.playerApp;
  if (!player) return;
  const loaded = window.andflixLoaded ??= new Set();
  const prepareItems = titles.filter(title => !loaded.has(`${title}`)).map(([movieId, startPts]) => ({
    movieId, params: { startPts, sessionParams: {} }, uiLabel: 'standard', priority: 1, isLivePostplay: false, firstTimeAdded: Date.now(),
  }));
  titles.forEach(title => loaded.add(`${title}`));
  if (prepareItems.length) player.getActionCreators().prepareVideos({ prepareItems });
}

async function loadTitles() {
  const { shown, titles } = await state();
  const { id, url, status } = await currentTab();
  if (shown || !titles?.length || status !== 'complete' || !HOST.test(new URL(url).hostname)) return;
  chrome.scripting.executeScript({ target: { tabId: id }, world: 'MAIN', func: prepareVideos, args: [titles] }).catch(() => {});
}

// Opens Netflix behind the menus, so that a title can start at once.
export async function prepare({ session, titles }) {
  const profile = profileOf(session);
  const before = await state();
  if (before.shown || !profile) return;
  await remember({ titles: JSON.parse(titles) });
  if (profile === before.profile) return loadTitles();
  await remember({ shown: false, profile });
  await Promise.all([useSession(session), extensionsReady()]);
  if (!(await state()).shown) await open(NETFLIX + WAITING);
}

export async function close() {
  await remember({ shown: false });
  if (!await goInside('/browse')) await openNothing();
}

export async function play({ title, session }) {
  await remember({ shown: true });
  await Promise.all([useSession(session), extensionsReady()]);
  const before = await state();
  if (!before.shown) return;
  const path = `/watch/${title}`;
  const profile = profileOf(session);
  if (profile === before.profile && await goInside(path)) return;
  await remember({ profile });
  await open(NETFLIX + path);
}

// Changed in the app's settings. The page behind the menus is still the one from before.
export async function useFeatures(choices) {
  if (!await turnExtensions(choices)) return;
  const { shown, profile } = await state();
  if (profile && !shown) await open(NETFLIX + WAITING);
}
