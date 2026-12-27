// The other extensions, which the app's settings turn on and off.
const FEATURES = {
  fullHd: ({ id }) => id === 'mdlbikciddolbenfkgggdegphnhmnfcg', // New Netflix 1080p
  adBlocker: ({ updateUrl }) => updateUrl === 'file:///opt/andflix/nfab.xml', // NFAB, whose ID changes with every release
  speed: ({ name }) => name === 'netflix-speeder',
};
const TRIES = 30;

const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
let ready = null;

async function installed() {
  const all = await chrome.management.getAll();
  return Object.entries(FEATURES).map(([feature, isIt]) => ({ feature, extension: all.find(isIt) }));
}

async function wait() {
  for (let i = 0; i < TRIES && !(await installed()).every(({ extension }) => extension); i++) await sleep(500);
}

// Extensions only work on pages opened after they were installed or turned on.
export const extensionsReady = () => ready ??= wait();

// Returns whether anything had to be changed.
export async function turnExtensions(choices) {
  const change = extensionsReady().then(async () => {
    const wrong = (await installed()).filter(({ feature, extension }) => extension && extension.enabled !== choices[feature]);
    await Promise.all(wrong.map(({ feature, extension }) => chrome.management.setEnabled(extension.id, choices[feature])));
    return wrong.length > 0;
  });
  ready = change.catch(() => {});
  return change;
}
