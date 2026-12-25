package app.andflix.debian;

public class Result {
    public enum Status { OK, NOT_SET_UP, ROOT_DENIED, FAILED }

    public final Status status;
    public final String text;

    Result(Status status, String text) {
        this.status = status;
        this.text = text;
    }
}
