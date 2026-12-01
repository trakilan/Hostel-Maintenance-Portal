package hostel.model;

/** Life cycle: OPEN -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED */
public enum Status {
    OPEN, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED;

    /** True while the work is still pending. */
    public boolean isPending() {
        return this == OPEN || this == ASSIGNED || this == IN_PROGRESS;
    }
}
