package hostel.service;

/** Thrown when a user tries something that is not allowed. */
public class HostelException extends Exception {
    private static final long serialVersionUID = 1L;

    public HostelException(String message) {
        super(message);
    }
}
