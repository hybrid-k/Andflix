const NETFLIX = 'https://www.netflix.com/browse';
const NEW_NETFLIX_1080P = 'mdlbikciddolbenfkgggdegphnhmnfcg';
const TRIES = 30;

const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
const installed = id => chrome.management.get(id).then(() => true, () => false);
let started = false;

// Extensions only work on pages opened after they were installed.
export async function openNetflix() {
  if (started) return;
  started = true;
  for (let i = 0; i < TRIES && !(await installed(NEW_NETFLIX_1080P)); i++) await sleep(500);

  const [tab] = await chrome.tabs.query({ active: true });
  const url = tab?.url || tab?.pendingUrl || '';
  if (tab && !url.startsWith('http')) chrome.tabs.update(tab.id, { url: NETFLIX });
}
