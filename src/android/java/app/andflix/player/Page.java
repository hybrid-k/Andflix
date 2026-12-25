package app.andflix.player;

/** The kind of page that Chrome shows, as told by the extension. */
public class Page {
    public static final char FIRST = 'f';
    public static final char NETFLIX = 'n';
    public static final char OTHER = 'o';

    private static volatile char current = FIRST;

    public static void set(char page) {
        current = page;
        HomeButton.update();
    }

    static boolean isFirst() { return current == FIRST; }

    static boolean isOther() { return current == OTHER; }
}
