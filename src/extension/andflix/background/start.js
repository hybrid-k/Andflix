export const NETFLIX = 'https://www.netflix.com/browse';
const NEW_NETFLIX_1080P = 'mdlbikciddolbenfkgggdegphnhmnfcg';
const AD_BLOCKER = 'Netflix AD Blocker';
const TRIES = 30;

const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
let started = false;

async function allInstalled() {
  const extensions = await chrome.management.getAll();
  return extensions.some(({ id }) => id === NEW_NETFLIX_1080P) && extensions.some(({ name }) => name === AD_BLOCKER);
}

// Extensions only work on pages opened after they were installed.
export async function openNetflix() {
  if (started) return;
  started = true;
  for (let i = 0; i < TRIES && !(await allInstalled()); i++) await sleep(500);

  const [tab] = await chrome.tabs.query({ active: true });
  const url = tab?.url || tab?.pendingUrl || '';
  if (tab && !url.startsWith('http')) chrome.tabs.update(tab.id, { url: NETFLIX });
}
