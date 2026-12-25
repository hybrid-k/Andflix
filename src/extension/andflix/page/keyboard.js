const NOT_TEXT = ['button', 'checkbox', 'color', 'file', 'hidden', 'image', 'radio', 'range', 'reset', 'submit'];
const TOUCH_MS = 1500;
let timer = 0;
let touchedAt = 0;

function isTextField(element) {
  if (!(element instanceof Element) || element.readOnly) return false;
  if (element.tagName === 'INPUT') return !NOT_TEXT.includes(element.type);
  return element.tagName === 'TEXTAREA' || element.isContentEditable;
}

function showKeyboard(show, delay) {
  clearTimeout(timer);
  timer = setTimeout(() => tellApp({ show }), delay);
}

function on(type, handler) {
  addEventListener(type, event => handler(event, isTextField(event.composedPath()[0])), true);
}

on('pointerdown', event => {
  if (event.isTrusted) touchedAt = Date.now();
});

on('focusin', (event, text) => {
  if (!text) showKeyboard(false, 150);
  else if (Date.now() - touchedAt < TOUCH_MS) showKeyboard(true, 30);
});

on('focusout', () => showKeyboard(false, 200));

on('click', (event, text) => {
  if (!event.isTrusted) return;
  if (text) showKeyboard(true, 30);
  else if (!isTextField(document.activeElement)) showKeyboard(false, 150);
});

on('keydown', (event, text) => {
  if (text && event.key === 'Enter' && event.target.tagName !== 'TEXTAREA') showKeyboard(false, 0);
});

on('contextmenu', (event, text) => {
  if (!text) event.preventDefault();
});

if (window === top) showKeyboard(false, 0);
