package hostel.data;

import hostel.model.Category;
import hostel.model.Complaint;
import hostel.model.Role;
import hostel.model.User;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Keeps all data in memory and saves it to a file (Java serialization). */
public class DataStore implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, User> users = new LinkedHashMap<>();
    private final List<Complaint> complaints = new ArrayList<>();
    private int nextId = 1001;
    private long demoHours = 0;          // extra hours added by "Demo: Skip 24h"
    private transient File file;

    /** Reads saved data. On the first run it creates the sample accounts. */
    public static DataStore load(File file) throws IOException, ClassNotFoundException {
        DataStore store;
        if (file.exists()) {
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
                store = (DataStore) in.readObject();
            }
            store.file = file;
        } else {
            store = new DataStore();
            store.file = file;
            store.addSampleUsers();
            store.save();
        }
        return store;
    }

    /** Writes to a temporary file first, so old data is not damaged if saving fails. */
    public void save() throws IOException {
        File folder = file.getAbsoluteFile().getParentFile();
        Files.createDirectories(folder.toPath());
        File temp = new File(folder, file.getName() + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(temp))) {
            out.writeObject(this);
        }
        Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /** SHA-256 hash, so that plain passwords are not stored. */
    public static String hash(String username, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((username + ":" + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder text = new StringBuilder();
            for (byte b : bytes) {
                text.append(String.format("%02x", b));
            }
            return text.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private void addSampleUsers() {
        add("student1", "Asha Kumari", Role.STUDENT, "A-101", null);
        add("student2", "Rahul Verma", Role.STUDENT, "B-205", null);
        add("electrician", "Ramesh", Role.WORKER, "", Category.ELECTRICAL);
        add("plumber", "Suresh", Role.WORKER, "", Category.PLUMBING);
        add("warden", "Mr. Sharma", Role.WARDEN, "", null);
        add("chief", "Dr. Rao", Role.CHIEF_WARDEN, "", null);
    }

    /** Sample accounts all use the password 1234. */
    private void add(String username, String name, Role role, String room, Category skill) {
        addUser(new User(username, hash(username, "1234"), name, role, room, skill));
    }

    public void addUser(User user)            { users.put(user.getUsername(), user); }
    public User findUser(String username)     { return users.get(username); }
    public List<User> getUsers()              { return new ArrayList<>(users.values()); }
    public List<Complaint> getComplaints()    { return complaints; }
    public int takeNextId()                   { return nextId++; }
    public long getDemoHours()                { return demoHours; }
    public void addDemoHours(long hours)      { demoHours += hours; }
}
