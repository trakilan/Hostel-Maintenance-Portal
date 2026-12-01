package hostel.model;

import java.io.Serializable;

/** One login account. */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String username;
    private final String passwordHash;
    private final String fullName;
    private final Role role;
    private final String room;      // used only for students
    private final Category skill;   // used only for workers

    public User(String username, String passwordHash, String fullName,
                Role role, String room, Category skill) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.room = room;
        this.skill = skill;
    }

    public String getUsername()     { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName()     { return fullName; }
    public Role getRole()           { return role; }
    public String getRoom()         { return room; }
    public Category getSkill()      { return skill; }

    /** Text shown in drop-down lists. */
    @Override
    public String toString() {
        return skill == null ? fullName : fullName + " (" + skill + ")";
    }
}
