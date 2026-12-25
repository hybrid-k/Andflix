package app.andflix.mode;

/** Freezes Chrome while the player is out of sight. */
public interface Rest {
    void setVisible(boolean visible);
    void shutDown();
}
