// Runs in Netflix's menus. BrowseActivity takes over titles and the settings button from here, and asks what is on the screen.
if (!window.andflix) {
  const PLAY_LINK = 'a[href*="/watch/"]';
  const DETAILS = '[data-uia^=modal-motion-container]';
  const MENUS = '[data-uia=browse-page-sections], [data-uia=play-video-button], [data-uia=profile-selector], input:not([type=hidden])';
  const SEARCH = '[data-uia="tutorial+target-search"]';
  const ICON = 'M11.42 15.17 17.25 21A2.652 2.652 0 0 0 21 17.25l-5.877-5.877M11.42 15.17l2.496-3.03c.317-.384.74-.626 1.208-.766M11.42 15.17l-4.655 5.653a2.548 2.548 0 1 1-3.586-3.586l6.837-5.63m5.108-.233c.55-.164 1.163-.188 1.743-.14a4.5 4.5 0 0 0 4.486-6.336l-3.276 3.277a3.004 3.004 0 0 1-2.25-2.25l3.276-3.276a4.5 4.5 0 0 0-6.336 4.486c.091 1.076-.071 2.264-.904 2.95l-.102.085m-1.745 1.437L5.909 7.5H4.5L2.25 3.75l1.5-1.5L7.5 4.5v1.409l4.26 4.26m-1.745 1.437 1.745-1.437m6.615 8.206L15.75 15.75M4.867 19.125h.008v.008h-.008v-.008Z'; // Heroicons, MIT License, Copyright (c) Tailwind Labs, Inc.
  const pushState = history.pushState;

  // Loads the address of a title instead of letting the page change to its own player, so that the app can take it over.
  addEventListener('click', event => {
    const link = event.target.closest?.(PLAY_LINK);
    if (!link) return;
    event.preventDefault();
    event.stopImmediatePropagation();
    location.href = link.href;
  }, true);

  const show = part => { for (; part; part = part.parentElement) part.style.opacity = ''; };

  // The same for everything that is not a link. The error keeps the page as it is, except that Netflix has faded it out by then.
  history.pushState = function (state, title, url) {
    if (!String(url).includes('/watch/')) return pushState.apply(this, arguments);
    setTimeout(() => show(document.getElementById('main-view')), 500);
    location.href = url;
    throw new Error('Andflix plays this');
  };

  // Whether the menus, the choice of profiles or a sign-in form react to touch. They are drawn long before.
  const isUsable = () => performance.getEntriesByType('navigation')[0].domContentLoadedEventEnd > 0 && !!document.querySelector(MENUS);

  // Netflix's own data about a part of its page.
  const fiberOf = element => element[Object.keys(element).find(key => key.startsWith('__reactFiber'))];

  // Where to go on in a title.
  function bookmarkOf(link) {
    let part = fiberOf(link);
    while (part && !part.memoizedProps?.video) part = part.return;
    const video = part?.memoizedProps.video;
    return Math.max(0, (video?.currentEpisode ?? video)?.bookmark?.position ?? 0) * 1000;
  }

  // What is likely to be played next, as a list of [title, milliseconds]: the title whose details are open,
  // or else those that Netflix's home page wants to have ready. Null while the details are still loading.
  function nextTitles() {
    if (new URLSearchParams(location.search).has('jbv')) {
      const link = document.querySelector(`${DETAILS} ${PLAY_LINK}`);
      return link && [[Number(link.pathname.split('/').pop()), bookmarkOf(link)]];
    }
    const items = window.netflix?.appContext?.state?.playerApp?.getState()?.videoPlayer?.prepareItems ?? [];
    return items.map(({ movieId, params }) => [movieId, params?.startPts ?? 0]);
  }

  // Opens the app's settings, see BrowseActivity.
  function createButton() {
    const icon = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    const outline = document.createElementNS(icon.namespaceURI, 'path');
    for (const [name, value] of Object.entries({ viewBox: '0 0 24 24', width: 24, height: 24, fill: 'none' })) icon.setAttribute(name, value);
    for (const [name, value] of Object.entries({ d: ICON, stroke: '#fff', 'stroke-width': 1.5, 'stroke-linecap': 'round', 'stroke-linejoin': 'round' })) outline.setAttribute(name, value);
    icon.append(outline);
    const button = document.createElement('a');
    button.href = 'andflix:settings';
    button.ariaLabel = 'Andflix settings';
    button.append(icon);
    return button;
  }

  // The button belongs next to Netflix's search and bell, and into the corner of pages without them. Netflix may draw its bar again at any time.
  function placeButton() {
    if (!isUsable()) return;
    const search = document.querySelector(SEARCH);
    if (search && !fiberOf(search)) return; // Netflix is not done with it yet
    const place = search?.parentElement ?? document.body;
    if (button.parentElement === place) return;
    button.style.cssText = 'display:flex;align-items:center;justify-content:center;width:40px;height:40px;-webkit-tap-highlight-color:transparent;' + (search ? '' : 'position:fixed;left:24px;bottom:24px;z-index:9');
    place.append(button);
  }

  const button = createButton();
  setInterval(placeButton, 300);

  // While Netflix asks who is watching, it blocks touches on everything else.
  for (const type of ['touchstart', 'mousedown', 'click']) {
    addEventListener(type, event => { if (button.contains(event.target)) event.stopImmediatePropagation(); }, true);
  }

  window.andflix = { isUsable, nextTitles };
}
