package app.andflix.browse;

import android.net.Uri;
import android.webkit.CookieManager;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The addresses of Netflix that matter to the app. */
class Netflix {
    static final String HOME = "https://www.netflix.com/browse";
    static final Uri SETTINGS = Uri.parse("andflix:settings"); // the button that menus.js adds
    private static final Pattern WATCH = Pattern.compile("(?:/[a-z]{2}(?:-[a-z]{2})?)?/watch/(\\d{1,19})/?");
    private static final Pattern PROFILE = Pattern.compile("pg(?:=|%3D)\\w");
    private static final Pattern SESSION = Pattern.compile("(?:^|; )((?:Secure)?NetflixId=[^;]*)");

    /** The number of the title that this address plays, or null. */
    static String titleOf(Uri address) {
        if (!isNetflix(address) || address.getPath() == null) return null;
        Matcher path = WATCH.matcher(address.getPath());
        return path.matches() ? path.group(1) : null;
    }

    static boolean isNetflix(Uri address) {
        String host = address.getHost();
        return "https".equals(address.getScheme()) && host != null && (host.equals("netflix.com") || host.endsWith(".netflix.com"));
    }

    /** The cookies that sign Chrome in with the same account and profile. */
    static String session(CookieManager cookies) {
        String all = cookies.getCookie(HOME);
        StringBuilder session = new StringBuilder();
        for (Matcher cookie = SESSION.matcher(all == null ? "" : all); cookie.find(); ) {
            session.append(session.length() == 0 ? "" : "; ").append(cookie.group(1));
        }
        return session.toString();
    }

    /** Without a profile, Netflix asks who is watching first. */
    static boolean hasProfile(String session) { return PROFILE.matcher(session).find(); }

    /** Netflix remembers for half an hour that someone has chosen a profile. Without this cookie it asks again. */
    static void askForProfile(CookieManager cookies) { cookies.setCookie(HOME, "profilesNewSession=; Domain=.netflix.com; Path=/; Max-Age=0"); }

    static void useSession(CookieManager cookies, String session) {
        String rest = "; Domain=.netflix.com; Path=/; Max-Age=31536000; Secure; HttpOnly";
        for (String cookie : session.split("; ")) cookies.setCookie(HOME, cookie + rest);
    }
}
