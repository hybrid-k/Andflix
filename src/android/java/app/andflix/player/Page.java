package app.andflix.player;

/** The kind of page that Chrome shows, as told by the extension. */
public class Page {
    public static final char NOTHING = 'f';
    public static final char MENUS = 'l';
    public static final char VIDEO = 'w';
    public static final char NETFLIX = 'n';

    private static volatile char current = NOTHING;

    public static void set(char page) {
        boolean closed = page == MENUS || page == NOTHING && current != NOTHING;
        current = page;
        if (closed) Player.leave();
    }

    public static void reset() { current = NOTHING; }

    /** Whether there is something to come back to in the player. */
    public static boolean isOpen() { return current != NOTHING; }

    static boolean isVideo() { return current == VIDEO; }

    static boolean isNetflix() { return current == NETFLIX; }
}
