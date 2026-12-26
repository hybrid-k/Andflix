import { send } from './app.js';

const NAMES = ['NetflixId', 'SecureNetflixId'];
const YEAR = 365 * 24 * 60 * 60;

// The menus are a browser of their own. This signs Chrome in with the same account and profile.
export function useSession(cookies) {
  const expirationDate = Date.now() / 1000 + YEAR;
  return Promise.all(cookies.split('; ').filter(Boolean).map(cookie => {
    const split = cookie.indexOf('=');
    return chrome.cookies.set({
      url: 'https://www.netflix.com/', domain: '.netflix.com', name: cookie.slice(0, split), value: cookie.slice(split + 1),
      secure: true, httpOnly: true, expirationDate,
    });
  }));
}

// Whoever signed in before the app had its own menus stays signed in.
export async function tellSession() {
  const cookies = await chrome.cookies.getAll({ domain: 'netflix.com' });
  const session = cookies.filter(({ name }) => NAMES.includes(name)).map(({ name, value }) => `${name}=${value}`);
  if (session.length === NAMES.length) send({ session: session.join('; ') });
}
