// A double tap on the left or right third of the video skips 10 seconds with Netflix's own buttons.
const SKIP_BACK = '[data-uia="control-back10"]';
const SKIP_FORWARD = '[data-uia="control-forward10"]';

function skipButton(x) {
  if (x < innerWidth / 3) return SKIP_BACK;
  if (x > innerWidth * 2 / 3) return SKIP_FORWARD;
  return null;
}

addEventListener('dblclick', event => {
  if (!event.isTrusted || !location.pathname.startsWith('/watch') || event.target.closest('button, [role="slider"]')) return;
  event.stopImmediatePropagation();
  const button = skipButton(event.clientX);
  if (button) document.querySelector(button)?.click();
}, true);
