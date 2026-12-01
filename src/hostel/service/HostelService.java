package hostel.service;

import hostel.data.DataStore;
import hostel.model.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** All the rules of the project are written here (the "business logic"). */
public class HostelService {
    private final DataStore store;

    public HostelService(DataStore store) {
        this.store = store;
    }

    /** Current time, including any hours skipped for the demo. */
    public LocalDateTime now() {
        return LocalDateTime.now().plusHours(store.getDemoHours());
    }

    // ---------------- Users ----------------

    public User login(String username, String password) throws HostelException {
        User user = store.findUser(username.trim().toLowerCase());
        if (user == null
                || !user.getPasswordHash().equals(DataStore.hash(user.getUsername(), password))) {
            throw new HostelException("Wrong username or password.");
        }
        return user;
    }

    public void addUser(User actor, String username, String password, String name,
                        Role role, String room, Category skill) throws HostelException {
        require(actor, Role.CHIEF_WARDEN);
        username = username.trim().toLowerCase();
        name = name.trim();
        room = room.trim().toUpperCase();
        if (username.isEmpty() || name.isEmpty()) {
            throw new HostelException("Username and name are required.");
        }
        if (password.length() < 4) {
            throw new HostelException("Password must have at least 4 characters.");
        }
        if (store.findUser(username) != null) {
            throw new HostelException("This username already exists.");
        }
        if (role == Role.STUDENT && room.isEmpty()) {
            throw new HostelException("Room number is required for a student.");
        }
        store.addUser(new User(username, DataStore.hash(username, password), name, role,
                role == Role.STUDENT ? room : "", role == Role.WORKER ? skill : null));
        save();
    }

    public List<User> getWorkers() {
        List<User> workers = new ArrayList<>();
        for (User u : store.getUsers()) {
            if (u.getRole() == Role.WORKER) {
                workers.add(u);
            }
        }
        return workers;
    }

    public String nameOf(String username) {
        User u = username == null ? null : store.findUser(username);
        return u == null ? "-" : u.getFullName();
    }

    // ---------------- Complaints ----------------

    public Complaint raiseComplaint(User student, Category category, Priority priority,
                                    String description) throws HostelException {
        require(student, Role.STUDENT);
        description = description.trim();
        if (description.length() < 10) {
            throw new HostelException("Please describe the problem (at least 10 characters).");
        }
        for (Complaint c : store.getComplaints()) {
            if (c.getRoom().equals(student.getRoom()) && c.getCategory() == category
                    && c.getStatus().isPending()) {
                throw new HostelException("A " + category + " complaint for your room is already "
                        + "pending (ID " + c.getId() + ").");
            }
        }
        Complaint c = new Complaint(store.takeNextId(), student.getUsername(), student.getRoom(),
                category, priority, description, now());
        store.getComplaints().add(c);
        save();
        return c;
    }

    public void assign(User actor, Complaint c, User worker) throws HostelException {
        require(actor, Role.WARDEN, Role.CHIEF_WARDEN);
        if (!c.getStatus().isPending()) {
            throw new HostelException("This complaint is already " + c.getStatus() + ".");
        }
        if (worker == null || worker.getRole() != Role.WORKER) {
            throw new HostelException("Please select a worker.");
        }
        c.setWorkerUsername(worker.getUsername());
        c.setStatus(Status.ASSIGNED);
        c.addHistory(now(), "Assigned to " + worker.getFullName() + " by " + actor.getFullName());
        save();
    }

    public void startWork(User worker, Complaint c) throws HostelException {
        requireAssignedWorker(worker, c);
        if (c.getStatus() != Status.ASSIGNED) {
            throw new HostelException("Only an ASSIGNED complaint can be started.");
        }
        c.setStatus(Status.IN_PROGRESS);
        c.addHistory(now(), "Work started by " + worker.getFullName());
        save();
    }

    public void resolve(User worker, Complaint c, String note) throws HostelException {
        requireAssignedWorker(worker, c);
        if (c.getStatus() != Status.IN_PROGRESS) {
            throw new HostelException("Start the work before marking it as resolved.");
        }
        if (note.trim().isEmpty()) {
            throw new HostelException("Please write what was repaired.");
        }
        checkEscalations();      // record a missed deadline before the work is closed
        c.setStatus(Status.RESOLVED);
        c.addHistory(now(), "Resolved: " + note.trim());
        save();
    }

    /** Student confirms that the problem is really solved. */
    public void confirm(User student, Complaint c) throws HostelException {
        requireOwnerOfResolved(student, c);
        c.setStatus(Status.CLOSED);
        c.addHistory(now(), "Confirmed and closed by student");
        save();
    }

    /** Student says the problem is not solved. A new time limit starts. */
    public void reopen(User student, Complaint c, String reason) throws HostelException {
        requireOwnerOfResolved(student, c);
        if (reason.trim().isEmpty()) {
            throw new HostelException("Please give a reason for reopening.");
        }
        c.setStatus(Status.OPEN);
        c.setWorkerUsername(null);
        c.setDueAt(now().plusHours(c.getPriority().getLimitHours()));
        c.addHistory(now(), "Reopened by student: " + reason.trim());
        save();
    }

    // ---------------- Auto-escalation ----------------

    /**
     * Level 1: deadline crossed, so the Warden is alerted.
     * Level 2: one more full time limit crossed, so the Chief Warden is alerted.
     * A level never goes down. Returns how many complaints were escalated now.
     */
    public int checkEscalations() throws HostelException {
        LocalDateTime now = now();
        int count = 0;
        for (Complaint c : store.getComplaints()) {
            if (!c.getStatus().isPending()) {
                continue;
            }
            int level = 0;
            if (now.isAfter(c.getDueAt().plusHours(c.getPriority().getLimitHours()))) {
                level = 2;
            } else if (now.isAfter(c.getDueAt())) {
                level = 1;
            }
            if (level > c.getEscalationLevel()) {
                c.setEscalationLevel(level);
                c.addHistory(now, "AUTO-ESCALATED to "
                        + (level == 1 ? "Warden" : "Chief Warden") + " (time limit crossed)");
                count++;
            }
        }
        if (count > 0) {
            save();
        }
        return count;
    }

    /** Only for demonstration: moves the application clock forward. */
    public int skipHours(User actor, int hours) throws HostelException {
        require(actor, Role.WARDEN, Role.CHIEF_WARDEN);
        store.addDemoHours(hours);
        save();
        return checkEscalations();
    }

    // ---------------- Views and reports ----------------

    /** Each role sees only its own list. Most escalated and oldest come first. */
    public List<Complaint> visibleTo(User user) {
        List<Complaint> list = new ArrayList<>();
        for (Complaint c : store.getComplaints()) {
            boolean show;
            switch (user.getRole()) {
                case STUDENT:
                    show = user.getUsername().equals(c.getStudentUsername());
                    break;
                case WORKER:
                    show = user.getUsername().equals(c.getWorkerUsername());
                    break;
                default:
                    show = true;
            }
            if (show) {
                list.add(c);
            }
        }
        list.sort(Comparator
                .comparing((Complaint c) -> !c.getStatus().isPending())
                .thenComparing(c -> -c.getEscalationLevel())
                .thenComparing(Complaint::getDueAt));
        return list;
    }

    public String report() {
        int total = 0, pending = 0, resolved = 0, closed = 0, level1 = 0, level2 = 0;
        int[] byCategory = new int[Category.values().length];
        for (Complaint c : store.getComplaints()) {
            total++;
            byCategory[c.getCategory().ordinal()]++;
            if (c.getStatus().isPending()) {
                pending++;
                if (c.getEscalationLevel() == 1) level1++;
                if (c.getEscalationLevel() == 2) level2++;
            } else if (c.getStatus() == Status.RESOLVED) {
                resolved++;
            } else {
                closed++;
            }
        }
        StringBuilder r = new StringBuilder();
        r.append("Total complaints            : ").append(total).append('\n');
        r.append("Pending                     : ").append(pending).append('\n');
        r.append("Resolved (not confirmed)    : ").append(resolved).append('\n');
        r.append("Closed                      : ").append(closed).append('\n');
        r.append("Pending with Warden alert   : ").append(level1).append('\n');
        r.append("Pending with Chief alert    : ").append(level2).append("\n\n");
        r.append("Complaints by category\n");
        for (Category cat : Category.values()) {
            r.append(String.format("  %-12s : %d%n", cat, byCategory[cat.ordinal()]));
        }
        return r.toString();
    }

    /** Saves all complaints as a CSV file which opens in Excel. */
    public void exportCsv(User actor, File file) throws HostelException {
        require(actor, Role.WARDEN, Role.CHIEF_WARDEN);
        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8.name())) {
            out.println("ID,Room,Student,Category,Priority,Status,Escalation,Worker,Created,Due,Description");
            for (Complaint c : store.getComplaints()) {
                out.println(String.join(",",
                        String.valueOf(c.getId()), csv(c.getRoom()),
                        csv(nameOf(c.getStudentUsername())), c.getCategory().name(),
                        c.getPriority().name(), c.getStatus().name(),
                        String.valueOf(c.getEscalationLevel()), csv(nameOf(c.getWorkerUsername())),
                        c.getCreatedAt().format(Complaint.TIME_FORMAT),
                        c.getDueAt().format(Complaint.TIME_FORMAT), csv(c.getDescription())));
            }
            if (out.checkError()) {
                throw new HostelException("Could not write the file.");
            }
        } catch (IOException e) {
            throw new HostelException("Could not write the file: " + e.getMessage());
        }
    }

    /** Quotes a value and stops Excel from treating typed text as a formula. */
    private static String csv(String value) {
        if (!value.isEmpty() && !value.equals("-") && "=+-@".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"").replace('\n', ' ') + "\"";
    }

    // ---------------- Helper methods ----------------

    private void require(User user, Role... allowed) throws HostelException {
        for (Role role : allowed) {
            if (user.getRole() == role) {
                return;
            }
        }
        throw new HostelException("You are not allowed to do this.");
    }

    private void requireAssignedWorker(User worker, Complaint c) throws HostelException {
        require(worker, Role.WORKER);
        if (!worker.getUsername().equals(c.getWorkerUsername())) {
            throw new HostelException("This complaint is not assigned to you.");
        }
    }

    private void requireOwnerOfResolved(User student, Complaint c) throws HostelException {
        require(student, Role.STUDENT);
        if (!student.getUsername().equals(c.getStudentUsername())) {
            throw new HostelException("This is not your complaint.");
        }
        if (c.getStatus() != Status.RESOLVED) {
            throw new HostelException("This works only for a RESOLVED complaint.");
        }
    }

    private void save() throws HostelException {
        try {
            store.save();
        } catch (IOException e) {
            throw new HostelException("Could not save data: " + e.getMessage());
        }
    }
}
