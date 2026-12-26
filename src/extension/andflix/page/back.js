// Netflix's own back arrow would load its menus here first, but the app has them open already.
const BACK_ARROW = '[data-uia="control-nav-back"]';

addEventListener('click', event => {
  if (!event.isTrusted || !event.target.closest(BACK_ARROW)) return;
  event.stopImmediatePropagation();
  tellApp({ page: 'menus' });
}, true);
