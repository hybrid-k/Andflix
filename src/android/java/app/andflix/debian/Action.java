package app.andflix.debian;

public enum Action {
    START("", null),
    SETUP("Setting up. Keep this screen open.", null),
    STOP("Turning off…", "Turned off"),
    REMOVE("Deleting…", "Deleted");

    public final String title;
    public final String done;

    Action(String title, String done) {
        this.title = title;
        this.done = done;
    }

    String command() { return name().toLowerCase(java.util.Locale.ROOT); }
}
