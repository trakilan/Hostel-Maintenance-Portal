package hostel.model;

/** Each priority has its own time limit (in hours) to solve the complaint. */
public enum Priority {
    HIGH(24), MEDIUM(48), LOW(72);

    private final int limitHours;

    Priority(int limitHours) {
        this.limitHours = limitHours;
    }

    public int getLimitHours() {
        return limitHours;
    }
}
